package com.thangkieu.purrse.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.thangkieu.purrse.MainActivity
import com.thangkieu.purrse.R
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.PendingAlert
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.core.Tx
import com.thangkieu.purrse.core.TxKind

/** Purrse's own notifications for alerts it read: one for an alert to check, one for a transaction it wrote. */
object Notifier {
    const val ALERTS = "alerts_to_check"
    const val TXS = "new_transactions"

    fun channels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(ALERTS, "Alerts to check", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "When a bank alert arrives that Purrse can't read by itself yet"
        })
        nm.createNotificationChannel(NotificationChannel(TXS, "New transactions", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "When Purrse writes a transaction from a bank alert"
        })
    }

    /** Compares the store before and after reading an alert, and posts what's new. */
    fun afterAlert(context: Context, before: Store, after: Store) {
        val set = after.settings
        if (set.notifyAlerts) {
            val oldIds = before.inbox.map { it.id }.toSet()
            after.inbox.filter { it.id !in oldIds }.forEach { alert(context, it) }
        }
        if (set.notifyTxs) {
            val oldIds = before.txs.map { it.id }.toSet()
            after.txs.filter { it.id !in oldIds }.forEach { tx(context, after, it) }
        }
    }

    private fun allowed(context: Context) = android.os.Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun alert(context: Context, a: PendingAlert) {
        if (!allowed(context)) return
        val open = open(context, MainActivity.OPEN_INBOX, a.id)
        val title = if (a.newApp) "Is ${a.appLabel} one of your banks?" else "A ${a.appLabel} alert to check"
        val text = if (a.newApp) "Tap to say whether Purrse should read it." else "Purrse couldn't read it by itself. Tap to teach it once."
        post(context, a.id, NotificationCompat.Builder(context, ALERTS).setContentTitle(title).setContentText(text).setContentIntent(open)
            .setPublicVersion(NotificationCompat.Builder(context, ALERTS).setSmallIcon(R.drawable.ic_notify).setContentTitle("An alert to check").build()))
    }

    private fun tx(context: Context, s: Store, t: Tx) {
        if (!allowed(context)) return
        val acc = s.accounts.firstOrNull { it.id == t.accountId }?.name
        val to = s.accounts.firstOrNull { it.id == t.toAccountId }?.name
        val title = when (t.kind) {
            TxKind.SPEND -> "${Money.format(t.amount)} at ${t.merchant.ifEmpty { "a shop" }}"
            TxKind.INCOME -> "${Money.format(t.amount)} came in"
            TxKind.TRANSFER -> "${Money.format(t.amount)} moved"
            else -> Money.format(t.amount)
        }
        val cat = s.categories.firstOrNull { it.id == t.categoryId }?.name
        val text = listOfNotNull(
            when (t.kind) {
                TxKind.TRANSFER -> "${acc ?: "?"} → ${to ?: "?"}"
                else -> acc
            },
            cat.takeIf { t.kind == TxKind.SPEND },
            if (t.planId != null) "ticked your plan" else null,
        ).joinToString(" · ").ifEmpty { "Tap to check it." }
        post(context, t.id, NotificationCompat.Builder(context, TXS).setContentTitle(title).setContentText(text)
            .setContentIntent(open(context, MainActivity.EXTRA_TX, t.id))
            .setPublicVersion(NotificationCompat.Builder(context, TXS).setSmallIcon(R.drawable.ic_notify).setContentTitle("New transaction").build()))
    }

    private fun open(context: Context, extra: String, value: String) = PendingIntent.getActivity(
        context, (extra + value).hashCode(),
        Intent(context, MainActivity::class.java).putExtra(extra, value).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun post(context: Context, id: String, b: NotificationCompat.Builder) {
        val n = b.setSmallIcon(R.drawable.ic_notify).setAutoCancel(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()
        runCatching { NotificationManagerCompat.from(context).notify(id.hashCode(), n) }
    }
}
