package com.thangkieu.purrse.data

import android.content.Context
import com.thangkieu.purrse.core.Ledger
import com.thangkieu.purrse.core.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * Keeps all of Purrse's data in one file on the phone (files/purrse.json). Every change is written at once, through
 * a temporary file, so a crash never leaves half a file. Nothing is sent anywhere.
 */
class Repo private constructor(private val dir: File) {
    private val file = File(dir, "purrse.json")
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _store = MutableStateFlow(load())
    val store: StateFlow<Store> = _store
    val ledger = Ledger()

    private fun load(): Store = runCatching {
        if (file.exists()) json.decodeFromString(Store.serializer(), file.readText()) else Store()
    }.getOrElse {
        // Keep the file that couldn't be read, so nothing is lost, and start fresh.
        file.copyTo(File(dir, "purrse-unreadable-${System.currentTimeMillis()}.json"), overwrite = true)
        Store()
    }

    /** Changes the data and saves it. Safe to call from any thread. */
    suspend fun update(change: (Store) -> Store): Store = mutex.withLock {
        val next = change(_store.value)
        if (next !== _store.value) {
            _store.value = next
            write(next)
        }
        next
    }

    fun launchUpdate(change: (Store) -> Store) {
        scope.launch { update(change) }
    }

    private fun write(s: Store) {
        val tmp = File(dir, "purrse.json.tmp")
        tmp.writeText(json.encodeToString(Store.serializer(), s))
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    fun encode(s: Store): String = json.encodeToString(Store.serializer(), s)
    fun decode(text: String): Store = json.decodeFromString(Store.serializer(), text)

    /** Go-back copies kept before a restore, newest first, at most five. */
    fun goBackCopies(): List<File> = File(dir, "goback").listFiles()?.sortedByDescending { it.name }?.toList() ?: emptyList()

    suspend fun restore(s: Store) = mutex.withLock {
        val gb = File(dir, "goback").apply { mkdirs() }
        File(gb, "before-restore-${System.currentTimeMillis()}.json").writeText(encode(_store.value))
        goBackCopies().drop(5).forEach { it.delete() }
        _store.value = s
        write(s)
    }

    companion object {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }

        @Volatile private var instance: Repo? = null
        fun get(context: Context): Repo = instance ?: synchronized(this) {
            instance ?: Repo(context.applicationContext.filesDir).also { instance = it }
        }

        fun newId(): String = UUID.randomUUID().toString().take(12)
    }
}
