package com.thangkieu.purrse.data

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.thangkieu.purrse.MainActivity
import com.thangkieu.purrse.R
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.Tx
import java.util.concurrent.TimeUnit

class PurrseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(Repeats.CHANNEL, "Recurring payments", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "When Purrse adds a monthly or yearly recurring payment"
        })
        Notifier.channels(this)
        Repeats.schedule(this)
        Rates.schedule(this)
        com.thangkieu.purrse.widgets.Widgets.follow(this)
        com.thangkieu.purrse.data.DriveBackup.get(this).follow()
    }
}

object Repeats {
    const val CHANNEL = "repeats"

    /** Checks for due repeats a few times a day. Android decides the exact time. */
    fun schedule(context: Context) {
        val req = PeriodicWorkRequestBuilder<RepeatWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("repeats", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    /** Adds what is due and posts a notification for each. Also runs when the app opens. */
    suspend fun run(context: Context) {
        val repo = Repo.get(context)
        var added: List<Tx> = emptyList()
        repo.update { s ->
            val (next, a) = repo.ledger.runRepeats(s, System.currentTimeMillis(), Repo::newId)
            added = a
            if (a.isEmpty()) s else next
        }
        added.forEach { notify(context, it) }
    }

    private fun notify(context: Context, tx: Tx) {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(
            context, tx.id.hashCode(),
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TX, tx.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("${tx.merchant} ${Money.format(tx.amount)} added for today")
            .setContentText(if (tx.checkAmount) "Recurring payment. Tap to check the amount." else "Recurring payment. Tap to see it.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(tx.id.hashCode(), n) }
    }
}

class RepeatWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Repeats.run(applicationContext)
        return Result.success()
    }
}
