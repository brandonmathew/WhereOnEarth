package com.makoallc.whereonearth.log

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * App-wide diagnostic logger that writes to a file in the app's external
 * files directory:
 *
 *   /storage/emulated/0/Android/data/com.makoallc.whereonearth/files/whereonearth.log
 *
 * Why this location: it needs no permission on modern Android, it survives
 * the process being killed, and the player can read/send the file over USB
 * or a file manager without root — which is exactly how device problems
 * get diagnosed for this project (see issue #10: no fix attempts without
 * the log first).
 *
 * Every line is also mirrored to logcat. Writes are synchronous and
 * flushed per call: event volume is low, and a crash must never lose the
 * lines that led up to it. The file rotates at [MAX_BYTES] into a single
 * `.old` file so it cannot grow forever.
 *
 * Never log secrets (API keys, passwords, tokens) — presence/length only.
 */
object AppLogger {

    const val LOG_FILE_NAME = "whereonearth.log"
    private const val OLD_FILE_NAME = "whereonearth.old.log"
    private const val MAX_BYTES = 2L * 1024 * 1024

    private val lock = Any()

    @Volatile
    private var logFile: File? = null

    /** The file lines are written to, or null before [init]. */
    val file: File? get() = logFile

    /** Absolute path for display to the player; null before [init]. */
    val filePath: String? get() = logFile?.absolutePath

    /**
     * Points the logger at the app's external files dir. Call once, first
     * thing in Application.onCreate. Falls back to internal storage if the
     * external dir is unavailable, and says so in the log header.
     */
    fun init(context: Context) {
        synchronized(lock) {
            if (logFile != null) return
            val external = context.getExternalFilesDir(null)
            val dir = external ?: context.filesDir
            logFile = File(dir, LOG_FILE_NAME)
            writeLine(
                "AppLogger",
                "=== logger init: dir=${dir.absolutePath}" +
                    (if (external == null) " (EXTERNAL DIR UNAVAILABLE, fell back to internal)" else "") +
                    " ===",
                null,
            )
        }
    }

    /** Info line. */
    fun i(tag: String, message: String) = writeLine(tag, message, null)

    /** Error line, optionally with a throwable's stack trace. */
    fun e(tag: String, message: String, throwable: Throwable? = null) =
        writeLine(tag, "ERROR: $message", throwable)

    /** One formatted log line; pure, so the format is unit-testable. */
    internal fun formatLine(timeMillis: Long, threadName: String, tag: String, message: String): String {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(timeMillis))
        return "$time [$threadName] $tag: $message"
    }

    private fun writeLine(tag: String, message: String, throwable: Throwable?) {
        val line = formatLine(
            timeMillis = System.currentTimeMillis(),
            threadName = Thread.currentThread().name,
            tag = tag,
            message = message,
        )
        Log.i(tag, message)
        synchronized(lock) {
            val target = logFile ?: return
            try {
                rotateIfNeeded(target)
                target.appendText(line + "\n")
                if (throwable != null) {
                    target.appendText(Log.getStackTraceString(throwable) + "\n")
                }
            } catch (_: Exception) {
                // Logging must never crash the app it is diagnosing.
            }
        }
    }

    private fun rotateIfNeeded(target: File) {
        if (target.exists() && target.length() >= MAX_BYTES) {
            val old = File(target.parentFile, OLD_FILE_NAME)
            old.delete()
            target.renameTo(old)
        }
    }
}
