package com.makoallc.whereonearth.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.security.MessageDigest
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * The in-app auto-updater.
 *
 * Design (locked, see docs/PLAN.md): the game downloads new APKs itself, in
 * the background — Android's DownloadManager is never used.
 *
 *  1. [fetchLatestRelease] asks the GitHub Releases API for the newest
 *     release on the player's channel (stable = latest full release, beta =
 *     latest prerelease; channel selection UI comes with Settings).
 *  2. If the release's versionCode beats the installed one, [downloadApk]
 *     downloads the APK with OkHttp into the app's private `updates/`
 *     directory, resuming with an HTTP Range request when a partial file
 *     already exists, and reports progress to the caller.
 *  3. The download is only trusted after [verifySha256] matches the
 *     checksum published with the release.
 *  4. [installIntent] hands the verified APK to the system installer via
 *     FileProvider. Android requires the player's tap to install; there is
 *     no silent install for sideloaded apps.
 *
 * This class holds the network/file core. Scheduling the checks
 * (WorkManager), notifications, and the update UI are separate issues.
 */
class AppUpdater(
    private val client: OkHttpClient = OkHttpClient(),
) {

    /** One downloadable release, parsed from the GitHub Releases API. */
    data class Release(
        val versionName: String,
        val versionCode: Long,
        val apkUrl: String,
        val apkFileName: String,
        val sha256Url: String?,
        val notes: String,
    )

    companion object {
        const val REPO = "brandonmathew/WhereOnEarth"
        const val RELEASES_API = "https://api.github.com/repos/$REPO/releases"

        /** Directory (inside app-private storage) that holds update APKs. */
        fun updatesDir(context: Context): File =
            File(context.filesDir, "updates").apply { mkdirs() }

        /** SHA-256 of a file, lowercase hex — the format release checksums use. */
        fun sha256Hex(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        /** True when [file]'s SHA-256 equals [expectedHex] (case-insensitive). */
        fun verifySha256(file: File, expectedHex: String): Boolean {
            val ok = sha256Hex(file).equals(expectedHex.trim(), ignoreCase = true)
            com.makoallc.whereonearth.log.AppLogger.i(
                "Updater", "sha256 verify for ${file.name}: ${if (ok) "OK" else "MISMATCH"}",
            )
            return ok
        }
    }

    /**
     * Fetches the newest release for [channel] from the GitHub Releases API.
     *
     * Release conventions (see CONTRIBUTING.md): the tag is `v<versionName>`,
     * the release body carries a `versionCode: <n>` line, and the assets are
     * the APK plus a `<apk>.sha256` checksum file. Returns null when no
     * suitable release exists.
     */
    fun fetchLatestRelease(channel: Channel): Release? {
        com.makoallc.whereonearth.log.AppLogger.i("Updater", "checking latest release (channel=$channel)")
        val request = Request.Builder()
            .url(RELEASES_API)
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Release check failed: HTTP ${response.code}" }
            val body = response.body?.string() ?: return null
            val releases = org.json.JSONArray(body)
            for (i in 0 until releases.length()) {
                val item = releases.getJSONObject(i)
                if (item.optBoolean("draft")) continue
                if (channel == Channel.STABLE && item.optBoolean("prerelease")) continue
                // The API returns releases newest-first, so the first entry
                // that passes the channel filter is the latest for both
                // channels (beta simply also accepts prereleases).
                return parseRelease(item)
            }
            return null
        }
    }

    /** Update channel: stable releases only, or the newest release at all. */
    enum class Channel { STABLE, BETA }

    private fun parseRelease(item: org.json.JSONObject): Release? {
        val tag = item.optString("tag_name")
        val versionName = tag.removePrefix("v")
        val notes = item.optString("body")
        val versionCode = Regex("""versionCode[:=]\s*(\d+)""")
            .find(notes)?.groupValues?.get(1)?.toLongOrNull() ?: return null

        var apkUrl: String? = null
        var apkName: String? = null
        var shaUrl: String? = null
        val assets = item.optJSONArray("assets") ?: return null
        for (j in 0 until assets.length()) {
            val asset = assets.getJSONObject(j)
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            when {
                name.endsWith(".apk") -> { apkUrl = url; apkName = name }
                name.endsWith(".sha256") -> shaUrl = url
            }
        }
        val finalApkUrl = apkUrl ?: return null
        val finalApkName = apkName ?: return null
        return Release(versionName, versionCode, finalApkUrl, finalApkName, shaUrl, notes)
    }

    /**
     * Downloads [release]'s APK into the updates directory.
     *
     * Resumable: if a partial file from an earlier attempt exists, the
     * request continues from its length via a Range header; if the server
     * ignores the range and sends the whole file, the partial is discarded
     * and the download restarts cleanly. [onProgress] receives
     * (bytesDownloaded, totalBytes) with totalBytes = -1 when unknown.
     *
     * @return the completed APK file; verify its checksum before installing.
     */
    fun downloadApk(
        context: Context,
        release: Release,
        onProgress: (downloaded: Long, total: Long) -> Unit = { _, _ -> },
    ): File {
        val target = File(updatesDir(context), release.apkFileName)
        val existing = if (target.exists()) target.length() else 0L
        com.makoallc.whereonearth.log.AppLogger.i(
            "Updater", "downloading ${release.apkFileName} (resuming at $existing bytes)",
        )

        val request = Request.Builder()
            .url(release.apkUrl)
            .header("Accept", "application/octet-stream")
            .apply { if (existing > 0) header("Range", "bytes=$existing-") }
            .build()

        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "APK download failed: HTTP ${response.code}" }
            val body = response.body ?: error("APK download failed: empty body")

            // 206 = server honoured our Range, append. 200 = full file,
            // restart from zero. Anything else was handled by isSuccessful.
            val append = existing > 0 && response.code == 206
            val total = when {
                body.contentLength() >= 0 && append -> existing + body.contentLength()
                body.contentLength() >= 0 -> body.contentLength()
                else -> -1L
            }
            var downloaded = if (append) existing else 0L

            body.byteStream().use { input ->
                // FileOutputStream(append = true) keeps the partial bytes;
                // append = false truncates and restarts, matching the
                // server's response above.
                java.io.FileOutputStream(target, append).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress(downloaded, total)
                    }
                }
            }
        }
        return target
    }

    /**
     * Intent that asks the system installer to install [apk].
     * The APK must already be checksum-verified by the caller.
     */
    fun installIntent(context: Context, apk: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
