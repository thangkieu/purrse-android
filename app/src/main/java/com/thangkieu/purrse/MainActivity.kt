package com.thangkieu.purrse

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.thangkieu.purrse.data.Demo
import com.thangkieu.purrse.data.Repeats
import com.thangkieu.purrse.ui.PurrseApp
import com.thangkieu.purrse.ui.PurrseTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** A transaction to open, from a repeat's notification. */
    private val openTx = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The 3-button bar at the bottom is see-through, so the app's own colour shows behind it instead of a grey strip.
        enableEdgeToEdge(
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        openTx.value = target(intent)
        // Sample data for the test phone in the GitHub build. It only fills a fresh install with nothing saved.
        if (intent.getBooleanExtra(DEMO, false)) {
            lifecycleScope.launch { com.thangkieu.purrse.data.Repo.get(this@MainActivity).update { if (Demo.canFill(it)) Demo.fill(it) else it } }
        }
        setContent {
            val s by com.thangkieu.purrse.data.Repo.get(this).store.collectAsStateWithLifecycle()
            PurrseTheme(s.settings.theme, s.settings.accent) {
                PurrseApp(openTx = openTx.value, onOpened = { openTx.value = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        target(intent)?.let { openTx.value = it }
    }

    override fun onStart() {
        super.onStart()
        com.thangkieu.purrse.data.Covers.get(this).controller.onAppShown()
    }

    override fun onStop() {
        com.thangkieu.purrse.data.Covers.get(this).controller.onAppHidden()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        // Repeats due while the phone slept are added when the app opens, even if Android delayed the check.
        lifecycleScope.launch { Repeats.run(applicationContext) }
        // Today's MAS rates, if the last ones are from yesterday or older.
        lifecycleScope.launch { com.thangkieu.purrse.data.Rates.update(applicationContext) }
        // The weekly Google Drive backup, if one is due and Drive is connected. It never shows Google's screen.
        lifecycleScope.launch { runCatching { com.thangkieu.purrse.data.DriveBackup.get(applicationContext).drive.weeklyIfDue() } }
    }

    private fun target(i: Intent): String? =
        i.getStringExtra(EXTRA_TX) ?: i.getStringExtra(OPEN_INBOX)?.let { INBOX } ?: i.getStringExtra(OPEN_ADD)?.let { ADD }

    companion object {
        const val EXTRA_TX = "tx"
        const val OPEN_INBOX = "inbox"
        /** Stands for "open Alerts to check" in place of a transaction id. */
        const val INBOX = "\u0000inbox"
        /** From a widget's Add button: open the Add sheet. */
        const val OPEN_ADD = "add"
        const val ADD = "\u0000add"
        const val DEMO = "purrse.demo"
    }
}
