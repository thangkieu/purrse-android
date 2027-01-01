package com.thangkieu.purrse.data

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import uk.purrspective.covers.AppCoverFiles
import uk.purrspective.covers.CoverController
import uk.purrspective.covers.CoverStore

private val Context.coverPrefs by preferencesDataStore("covers")

/** The cover photos at the top of the app, from the shared Purr covers library. Kept on the phone only. */
class Covers private constructor(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val files = AppCoverFiles(context)
    val store = CoverStore(context.coverPrefs)
    var onMessage: (String) -> Unit = {}
    val controller = CoverController(context, scope, store, files, onMessage = { onMessage(it) })

    companion object {
        @Volatile private var instance: Covers? = null
        fun get(context: Context): Covers = instance ?: synchronized(this) {
            instance ?: Covers(context.applicationContext).also { instance = it }
        }
    }
}
