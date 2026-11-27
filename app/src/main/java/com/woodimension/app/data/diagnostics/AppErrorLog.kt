package com.woodimension.app.data.diagnostics

import android.content.Context
import java.io.File
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * A small error log and the last crash, kept on this device only, for diagnostics reports.
 *
 * - Nothing here is ever sent automatically. It only appears in a report the user opens,
 *   reviews and chooses to share (Profile › Send diagnostics), and only if they tick it.
 * - Every message is passed through [LogSanitizer] before it is written, so registration codes,
 *   emails, links, paths, tokens and long numbers never reach the file.
 * - Only the newest [MAX_ENTRIES] errors are kept, and the user can clear them.
 * - Stored in no-backup storage, so it's never copied off the device by backups.
 */
object AppErrorLog {
    private const val MAX_ENTRIES = 20
    private const val MAX_FRAMES = 12
    private const val ENTRY_SEPARATOR = "\n----\n"

    @Volatile private var directory: File? = null
    private val lock = Any()

    private val errorsFile: File? get() = directory?.let { File(it, "errors.log") }
    private val crashFile: File? get() = directory?.let { File(it, "last_crash.txt") }

    /** Call once from Application.onCreate. Also starts recording crashes. */
    fun init(context: Context) {
        directory = File(context.noBackupFilesDir, "diagnostics").apply { mkdirs() }
        installCrashRecorder()
    }

    /** Notes a handled error (e.g. an update check that failed). Never throws. */
    fun record(area: String, error: Throwable) {
        runCatching {
            val entry = format(area, error, frames = 4)
            synchronized(lock) {
                val file = errorsFile ?: return
                val entries = readEntries(file) + entry
                file.writeText(entries.takeLast(MAX_ENTRIES).joinToString(ENTRY_SEPARATOR))
            }
        }
    }

    /** The saved errors, oldest first. */
    fun errors(): List<String> = synchronized(lock) { errorsFile?.let(::readEntries).orEmpty() }

    /** The last crash, if the app has crashed since the log was cleared. */
    fun lastCrash(): String? = synchronized(lock) {
        crashFile?.takeIf { it.exists() }?.let { runCatching { it.readText() }.getOrNull() }?.takeIf { it.isNotBlank() }
    }

    /** Deletes the saved errors and crash. */
    fun clear() {
        synchronized(lock) {
            errorsFile?.delete()
            crashFile?.delete()
        }
    }

    private fun readEntries(file: File): List<String> =
        if (!file.exists()) emptyList() else runCatching { file.readText() }.getOrDefault("")
            .split(ENTRY_SEPARATOR).filter { it.isNotBlank() }

    /**
     * One entry: time, area, exception type, sanitised message and the first few stack frames.
     * Stack frames are class and method names from the app and libraries, never user data.
     */
    internal fun format(area: String, error: Throwable, frames: Int, now: Instant = Instant.now()): String = buildString {
        append(now.truncatedTo(ChronoUnit.SECONDS)).append("  ").append(LogSanitizer.clean(area)).append('\n')
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 3) {
            if (depth > 0) append("Caused by: ")
            append(current.javaClass.name)
            current.message?.let { append(": ").append(LogSanitizer.clean(it).take(300)) }
            append('\n')
            current.stackTrace.take(frames).forEach { frame ->
                append("  at ").append(frame.className).append('.').append(frame.methodName)
                if (frame.lineNumber > 0) append(':').append(frame.lineNumber)
                append('\n')
            }
            current = current.cause?.takeIf { it !== current }
            depth++
        }
    }.trimEnd()

    private fun installCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        if (previous is CrashRecorder) return
        Thread.setDefaultUncaughtExceptionHandler(CrashRecorder(previous))
    }

    /** Writes a sanitised summary of a crash, then lets Android handle the crash as usual. */
    private class CrashRecorder(private val previous: Thread.UncaughtExceptionHandler?) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, error: Throwable) {
            runCatching {
                synchronized(lock) {
                    crashFile?.writeText("Thread: ${thread.name}\n" + format("Crash", error, frames = MAX_FRAMES))
                }
            }
            previous?.uncaughtException(thread, error)
        }
    }
}
