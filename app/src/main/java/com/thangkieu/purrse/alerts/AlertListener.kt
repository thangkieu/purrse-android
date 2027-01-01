package com.thangkieu.purrse.alerts

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.thangkieu.purrse.core.AlertReader
import com.thangkieu.purrse.core.PendingAlert
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.data.Repo
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

/**
 * Reads the notifications of the bank apps the user picked in Settings. Alerts are read on the phone and only
 * the transaction is kept: Purrse has no internet access except the user's own backup.
 */
class AlertListener : NotificationListenerService() {

    private val recent = ArrayDeque<String>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg == packageName) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        val text = textOf(n) ?: return
        // Apps often post the same notification again when they update it.
        val key = pkg + "|" + text
        if (key in recent) return
        recent.addLast(key)
        if (recent.size > 50) recent.removeFirst()
        handle(applicationContext, pkg, labelOf(applicationContext, pkg), text, sbn.postTime)
    }

    companion object {
        fun textOf(n: Notification): String? {
            val e = n.extras ?: return null
            val title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val big = e.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            val body = big ?: e.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val lines = e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString(" ").orEmpty()
            val all = listOf(title, body, lines).filter { it.isNotBlank() }.joinToString(" ")
            return all.takeIf { it.isNotBlank() }
        }

        @Suppress("DEPRECATION")
        fun labelOf(context: Context, pkg: String): String = runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })

        /** "Paste an alert": reads it like a notification, and puts it in the inbox to teach when it can't. */
        fun paste(context: Context, text: String) {
            val repo = Repo.get(context)
            repo.launchUpdate { s -> ingest(s, repo, "", "pasted", text, System.currentTimeMillis(), AlertReader.guess(text)) }
        }

        /** Handles one alert. Also used by "Paste an alert" in Settings, with app "". */
        fun handle(context: Context, pkg: String, label: String, text: String, time: Long) {
            val repo = Repo.get(context)
            val guess = AlertReader.guess(text) ?: return
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                var before: Store? = null
                val after = repo.update { s -> before = s; read(s, repo, pkg, label, text, time, guess) }
                before?.let { com.thangkieu.purrse.data.Notifier.afterAlert(context, it, after) }
            }
        }

        private fun read(s: Store, repo: Repo, pkg: String, label: String, text: String, time: Long, guess: com.thangkieu.purrse.core.Guess): Store = run {
                var st = s
                // Remember apps that post amounts, so Settings can offer them.
                if (pkg.isNotEmpty() && pkg !in st.settings.seenApps) {
                    st = st.copy(settings = st.settings.copy(seenApps = st.settings.seenApps + (pkg to label)))
                }
                if (pkg in st.settings.ignoredApps) return@run st
                if (pkg.isNotEmpty() && pkg !in st.settings.alertApps) {
                    // An app not picked yet: ask once in the inbox whether it's a bank.
                    if (st.inbox.any { it.app == pkg && it.newApp }) return@run st
                    return@run st.copy(inbox = st.inbox + PendingAlert(Repo.newId(), pkg, label, text, time, guess, newApp = true))
                }
                ingest(st, repo, pkg, label, text, time, guess)
            }

        fun ingest(s: Store, repo: Repo, pkg: String, label: String, text: String, time: Long, guess: com.thangkieu.purrse.core.Guess?): Store {
            val reading = AlertReader.read(text, pkg, s.patterns)
            if (reading != null) {
                val at = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(time))
                return repo.ledger.ingest(s, reading, time, "From a $label alert at $at", AlertReader.normalize(text), Repo::newId).store
            }
            if (s.inbox.any { it.text == text && it.app == pkg }) return s
            return s.copy(inbox = s.inbox + PendingAlert(Repo.newId(), pkg, label, text, time, guess))
        }

        fun hasAccess(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
            val me = ComponentName(context, AlertListener::class.java)
            return flat.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
