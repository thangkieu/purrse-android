package com.thangkieu.purrse.data

import android.content.Context
import android.os.Build
import androidx.work.WorkerParameters
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.ui.IconFiles
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import uk.purrspective.covers.CoverChange
import uk.purrspective.covers.HomeCover
import uk.purrspective.drive.AndroidDriveAccess
import uk.purrspective.drive.BackupNote
import uk.purrspective.drive.BackupSource
import uk.purrspective.drive.DriveApp
import uk.purrspective.drive.DriveSyncWorker
import uk.purrspective.drive.FileDriveStore
import uk.purrspective.drive.PurrDrive
import uk.purrspective.drive.WorkSchedule
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backup and restore through the person's own Google Drive, with the shared Purr Drive library. Purrse only backs up:
 * its data comes from one phone's notifications, so there is no sync between phones.
 *
 * A backup is one zip: data.json (everything in Purrse), covers.txt and the cover pictures, and the account and
 * category pictures the person picked. Drive keeps five per phone, in a "Purrse backups" folder only Purrse can see.
 */
class DriveBackup private constructor(private val context: Context) {
    val app = DriveApp(name = "Purrse", id = "purrse")
    val store = FileDriveStore(File(context.noBackupFilesDir, "drive.json"))
    val access = AndroidDriveAccess(context, app, store)
    private val repo = Repo.get(context)

    val drive = PurrDrive(
        app, access, store,
        memory = File(context.noBackupFilesDir, "drive-memory.json"),
        temp = File(context.cacheDir, "drive"),
        deviceName = { Build.MODEL ?: "Android phone" },
        backups = Pack(),
        schedule = WorkSchedule(context, PurrseDriveWorker::class.java),
        weeklyWhileClosed = true,
    )

    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    private val running = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** True while a backup is being saved to Drive, so Settings' icon can show a loading ring. */
    val backingUp: kotlinx.coroutines.flow.StateFlow<Boolean> = running

    /** Saves a backup now, marking it as running for as long as it takes. Null when it went through, or what went wrong. */
    suspend fun backUp(token: String, automatic: Boolean): String? {
        running.value = true
        return try { drive.backUp(token, automatic) } finally { running.value = false }
    }

    /**
     * Backs up after every change: once Purrse has been still for 30 seconds, so a burst of alerts makes one backup.
     * Only while Drive is connected and automatic backup is on. It never shows Google's screen: if Google wants to ask
     * again, it waits for the next change or the weekly backup.
     */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun follow() {
        scope.launch {
            repo.store.drop(1).debounce(30_000).collect {
                runCatching {
                    val st = store.read()
                    if (!st.connected || !st.weekly) return@runCatching
                    if (repo.store.value.let { s -> s.accounts.isEmpty() && s.txs.isEmpty() }) return@runCatching
                    val a = access.authorize()
                    if (a is uk.purrspective.drive.DriveAuth.Token) backUp(a.token, automatic = true)
                }
            }
        }
    }

    /** What a backup holds once it is unpacked, ready to be put in place. */
    class Unpacked(val store: Store, val covers: List<HomeCover>, val showing: String?, val change: CoverChange?, val dir: File)

    private inner class Pack : BackupSource {
        // Never back up an empty Purrse by itself, or it could push out the backups that matter.
        override suspend fun isEmpty(): Boolean = repo.store.value.let { it.accounts.isEmpty() && it.txs.isEmpty() }

        override suspend fun write(file: File, automatic: Boolean): BackupNote {
            val s = repo.store.value
            val now = System.currentTimeMillis()
            val covers = Covers.get(context)
            val cs = covers.store.state.first()
            ZipOutputStream(file.outputStream().buffered()).use { zip ->
                fun put(name: String, bytes: ByteArray) { zip.putNextEntry(ZipEntry(name)); zip.write(bytes); zip.closeEntry() }
                fun putFile(name: String, f: File) { if (f.isFile) { zip.putNextEntry(ZipEntry(name)); f.inputStream().use { it.copyTo(zip) }; zip.closeEntry() } }
                put("data.json", repo.encode(s).toByteArray())
                put("covers.txt", buildString {
                    appendLine(uk.purrspective.covers.HomeCovers.encode(cs.covers))
                    appendLine(cs.showing?.id ?: "")
                    appendLine(cs.change.name)
                }.toByteArray())
                cs.covers.forEach { c ->
                    putFile("covers/${c.id}.jpg", covers.files.still(c.id))
                    covers.files.video(c.id).let { v -> putFile("covers/${v.name}", v) }
                }
                IconFiles.dir(context).listFiles().orEmpty().forEach { putFile("icons/${it.name}", it) }
            }
            return BackupNote(
                savedAt = now,
                name = "purrse-backup-$now.zip",
                labels = mapOf("kind" to "backup", "accounts" to s.accounts.size.toString(), "transactions" to s.txs.size.toString()),
            )
        }
    }

    /** Reads a backup zip from Drive into a folder. Null if it isn't a Purrse backup. */
    fun unpack(zipFile: File): Unpacked? = runCatching {
        val dir = File(context.cacheDir, "drive-restore").apply { deleteRecursively(); mkdirs() }
        ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                // Only the names Purrse itself writes, and never a path that leaves the folder.
                val name = e.name
                val ok = !e.isDirectory && !name.contains("..") &&
                    (name == "data.json" || name == "covers.txt" || name.matches(Regex("(covers|icons)/[A-Za-z0-9._-]+")))
                if (ok) File(dir, name).apply { parentFile?.mkdirs() }.outputStream().use { zip.copyTo(it) }
            }
        }
        val store = repo.decode(File(dir, "data.json").readText())
        val lines = File(dir, "covers.txt").takeIf { it.exists() }?.readLines().orEmpty()
        Unpacked(
            store = store,
            covers = lines.getOrNull(0)?.takeIf { it.isNotBlank() }?.let { uk.purrspective.covers.HomeCovers.decode(it) }.orEmpty(),
            showing = lines.getOrNull(1)?.takeIf { it.isNotBlank() },
            change = lines.getOrNull(2)?.let { raw -> CoverChange.entries.firstOrNull { it.name == raw } },
            dir = dir,
        )
    }.getOrNull()

    /** Puts an unpacked backup in place. Purrse keeps what is here first, so "Go back" works. */
    suspend fun restore(u: Unpacked) {
        val covers = Covers.get(context)
        File(u.dir, "covers").listFiles().orEmpty().forEach { f ->
            val target = if (f.name.endsWith(uk.purrspective.covers.AppCoverFiles.VIDEO_SUFFIX)) covers.files.videoNamed(f.name)
            else covers.files.still(f.name.removeSuffix(".jpg"))
            f.copyTo(target, overwrite = true)
        }
        File(u.dir, "icons").listFiles().orEmpty().forEach { it.copyTo(File(IconFiles.dir(context), it.name), overwrite = true) }
        if (u.covers.isNotEmpty()) covers.store.restore(u.covers, replace = false, showingId = u.showing, mode = u.change, style = null, nowMs = System.currentTimeMillis())
        drive.betweenSyncs { repo.restore(u.store.copy(settings = u.store.settings.copy(setupDone = true))) }
        u.dir.deleteRecursively()
    }

    companion object {
        @Volatile private var instance: DriveBackup? = null
        fun get(context: Context): DriveBackup = instance ?: synchronized(this) {
            instance ?: DriveBackup(context.applicationContext).also { instance = it }
        }
    }
}

/** Saves the weekly Drive backup while Purrse is closed. Android starts it by name, so don't rename or move it. */
class PurrseDriveWorker(context: Context, params: WorkerParameters) : DriveSyncWorker(context, params) {
    override fun drive(): PurrDrive = DriveBackup.get(applicationContext).drive
}
