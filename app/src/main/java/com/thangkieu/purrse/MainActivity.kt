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
import com.thangkieu.purrse.data.Repeats
import com.thangkieu.purrse.ui.PurrseApp
import com.thangkieu.purrse.ui.PurrseTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** A transaction to open, from a repeat's notification. */
    private val openTx = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openTx.value = intent.getStringExtra(EXTRA_TX)
        setContent {
            val s by com.thangkieu.purrse.data.Repo.get(this).store.collectAsStateWithLifecycle()
            PurrseTheme(s.settings.theme) {
                PurrseApp(openTx = openTx.value, onOpened = { openTx.value = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_TX)?.let { openTx.value = it }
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
    }

    companion object {
        const val EXTRA_TX = "tx"
    }
}
