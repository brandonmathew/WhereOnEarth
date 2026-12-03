package com.makoallc.whereonearth

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.google.android.gms.common.GoogleApiAvailability
import com.makoallc.whereonearth.crash.CrashHandler
import com.makoallc.whereonearth.log.AppLogger

/**
 * Application entry point.
 *
 * Order matters: the logger starts first (everything after it may need to
 * log), then the crash handler is installed so a crash anywhere in the app
 * leaves a report the player can review and send on the next launch.
 * The startup log block records the environment facts that decide most
 * "it doesn't work on my phone" reports: app version, device, Android
 * version, Play services state, and whether a Maps API key is present
 * (its length only — never the key itself).
 */
class WhereOnEarthApp : Application() {

    override fun onCreate() {
        super.onCreate()
        AppLogger.init(this)
        AppLogger.i(TAG, "=== app start ===")
        AppLogger.i(TAG, "app: ${versionString()} package=$packageName")
        AppLogger.i(
            TAG,
            "device: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        )
        val playServices = GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(this)
        AppLogger.i(TAG, "google play services availability code: $playServices (0 = SUCCESS)")
        AppLogger.i(TAG, "maps api key present: ${mapsKeyPresent()}")
        CrashHandler.install(this)
        AppLogger.i(TAG, "crash handler installed")
    }

    private fun versionString(): String = try {
        val info = packageManager.getPackageInfo(packageName, 0)
        "${info.versionName} (${info.longVersionCode})"
    } catch (_: Exception) {
        "unknown"
    }

    /** True when the manifest carries a non-empty Maps API key. */
    private fun mapsKeyPresent(): Boolean = try {
        val appInfo: ApplicationInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getApplicationInfo(
                packageName,
                PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
        }
        val key = appInfo.metaData?.getString("com.google.android.geo.API_KEY")
        val present = !key.isNullOrBlank()
        AppLogger.i(TAG, "maps api key length: ${key?.length ?: 0}")
        present
    } catch (e: Exception) {
        AppLogger.e(TAG, "could not read manifest meta-data", e)
        false
    }

    private companion object {
        const val TAG = "App"
    }
}
