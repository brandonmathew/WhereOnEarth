package com.makoallc.whereonearth.crash

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Our own crash handler (written from scratch for WhereOnEarth).
 *
 * Behaviour, modelled on the feature set of common crash-handler libraries:
 *  - Installs a default uncaught-exception handler at app start.
 *  - On a fatal crash it appends a formatted report (timestamp, app and
 *    device info, full stack trace) to a persistent log file in the app's
 *    private storage, records the time of the last crash, then chains to
 *    the previous handler so the process still terminates normally.
 *  - On the next launch, [hasPendingCrash] tells the UI to show the crash
 *    screen ([CrashActivity]) with options to restart, view/copy, or send
 *    the report. Nothing is uploaded silently: sending is the user's tap,
 *    or an opt-in auto-send setting (off by default, wired up later).
 *
 * Reports the user chooses to send go to our own backend (`POST /crashes`),
 * never to a third-party crash service.
 */
object CrashHandler {

    private const val PREFS = "crash_handler"
    private const val KEY_LAST_CRASH_TIME = "last_crash_time"
    private const val KEY_PENDING = "crash_pending"
    private const val LOG_FILE = "crash_log.txt"
    private const val SEPARATOR = "\n===== CRASH =====\n"

    @Volatile
    private var installed = false

    /** Installs the handler once. Safe to call from Application.onCreate. */
    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                // The diagnostic log gets the crash too, so a sent log file
                // shows the run-up and the crash in one timeline.
                com.makoallc.whereonearth.log.AppLogger.e(
                    "CrashHandler", "uncaught exception on thread ${thread.name}", throwable,
                )
                writeReport(appContext, thread, throwable)
            } catch (_: Exception) {
                // The crash handler must never throw; if writing the report
                // fails we still hand over to the previous handler.
            } finally {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }

    /** Formats one crash report exactly as it is appended to the log file. */
    internal fun formatReport(
        threadName: String,
        throwable: Throwable,
        appVersion: String,
        deviceInfo: String,
        timeMillis: Long,
    ): String {
        val trace = StringWriter().also { sw ->
            PrintWriter(sw).use { pw -> throwable.printStackTrace(pw) }
        }
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(timeMillis))
        return buildString {
            append(SEPARATOR)
            append("Time: ").append(time).append('\n')
            append("App: ").append(appVersion).append('\n')
            append("Device: ").append(deviceInfo).append('\n')
            append("Thread: ").append(threadName).append('\n')
            append(trace)
        }
    }

    private fun writeReport(context: Context, thread: Thread, throwable: Throwable) {
        val file = crashFile(context)
        file.parentFile?.mkdirs()
        file.appendText(
            formatReport(
                threadName = thread.name,
                throwable = throwable,
                appVersion = appVersion(context),
                deviceInfo = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                timeMillis = System.currentTimeMillis(),
            )
        )
        // commit() (not apply()): the process is about to die, so the flags
        // must hit disk synchronously or the next launch would not know.
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_PENDING, true)
            .putLong(KEY_LAST_CRASH_TIME, System.currentTimeMillis())
            .commit()
    }

    /** True when a crash report from a previous run is waiting to be shown. */
    fun hasPendingCrash(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_PENDING, false)

    /** The full accumulated crash log, oldest first. Read off the main thread. */
    fun loadLog(context: Context): String {
        val file = crashFile(context)
        return if (file.exists()) file.readText() else ""
    }

    /** Deletes the saved log and clears the pending flag (user's choice). */
    fun clear(context: Context) {
        crashFile(context).delete()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_PENDING, false)
            .remove(KEY_LAST_CRASH_TIME)
            .apply()
    }

    /** Intent for the crash screen; used by the launcher activity. */
    fun crashActivityIntent(context: Context): Intent =
        Intent(context, CrashActivity::class.java)

    private fun crashFile(context: Context): File = File(context.filesDir, LOG_FILE)

    private fun appVersion(context: Context): String = try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        "${info.versionName} (${info.longVersionCode})"
    } catch (_: Exception) {
        "unknown"
    }
}
