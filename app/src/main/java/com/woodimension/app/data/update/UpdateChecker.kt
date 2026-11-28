package com.woodimension.app.data.update

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/** Where Woodimension's releases are published. */
object UpdateConfig {
    const val OWNER = "LuckyMike-Michail"
    const val REPO = "woodimension"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"
    const val RELEASES_PAGE = "https://github.com/$OWNER/$REPO/releases"
}

/** The newest published release. */
data class ReleaseInfo(
    /** Version number without a leading "v", e.g. "0.1.5". */
    val version: String,
    /** Release page with its notes. */
    val pageUrl: String,
    /** Direct download of the APK matching this build (release or demo), if attached. */
    val apkUrl: String?,
)

sealed interface UpdateCheckResult {
    data class UpToDate(val latest: ReleaseInfo) : UpdateCheckResult
    data class Available(val latest: ReleaseInfo) : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

/** Version numbers as people read them: "0.1.10" is newer than "0.1.9". */
object AppVersion {
    /** "0.1.5-demo" → "0.1.5", "v0.1.5" → "0.1.5". */
    fun clean(versionName: String): String = versionName.trim().removePrefix("v").removePrefix("V").substringBefore('-')

    /** Negative if [a] is older than [b], 0 if the same, positive if newer. */
    fun compare(a: String, b: String): Int {
        val x = clean(a).split('.').map { it.toIntOrNull() ?: 0 }
        val y = clean(b).split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val diff = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
            if (diff != 0) return diff
        }
        return 0
    }
}

/**
 * Asks GitHub for the newest Woodimension release. It runs only when the user opens Updates or
 * taps Check for updates, and sends nothing about them: a plain request for the public release
 * list, like any browser would make.
 */
class UpdateChecker(
    private val fetchLatest: suspend () -> String = { httpGet(UpdateConfig.LATEST_RELEASE_API) },
) {
    suspend fun check(installedVersionName: String, isDemo: Boolean): UpdateCheckResult = try {
        val latest = parseRelease(fetchLatest(), isDemo)
        if (AppVersion.compare(latest.version, installedVersionName) > 0) {
            UpdateCheckResult.Available(latest)
        } else {
            UpdateCheckResult.UpToDate(latest)
        }
    } catch (e: CancellationException) {
        throw e // leaving the screen mid-check: just stop
    } catch (e: NoReleasesException) {
        UpdateCheckResult.Failed("No releases have been published yet.")
    } catch (e: RateLimitedException) {
        UpdateCheckResult.Failed("GitHub has had too many checks from your network. Please try again in a little while.")
    } catch (e: IOException) {
        UpdateCheckResult.Failed("Couldn't reach GitHub. Check your internet connection and try again.")
    } catch (e: Exception) {
        // Unexpected (not just being offline): note it for an optional diagnostics report.
        com.woodimension.app.data.diagnostics.AppErrorLog.record("Update check", e)
        UpdateCheckResult.Failed("Couldn't read the latest release. Please try again later.")
    }

    companion object {
        /** Reads GitHub's "latest release" answer. Picks the demo APK for the demo build. */
        fun parseRelease(json: String, isDemo: Boolean): ReleaseInfo {
            val o = JSONObject(json)
            val tag = o.getString("tag_name")
            val assets = o.optJSONArray("assets")
            var apk: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name")
                    if (!name.endsWith(".apk")) continue
                    val demoApk = name.endsWith("-demo.apk")
                    if (demoApk == isDemo) {
                        apk = asset.optString("browser_download_url").takeIf(::isTrustedGitHubUrl)
                        break
                    }
                }
            }
            return ReleaseInfo(
                version = AppVersion.clean(tag),
                pageUrl = o.optString("html_url").takeIf(::isTrustedGitHubUrl) ?: UpdateConfig.RELEASES_PAGE,
                apkUrl = apk,
            )
        }
    }
}

/** Only follow release links that stay on GitHub; the API response is external input. */
private fun isTrustedGitHubUrl(value: String): Boolean = runCatching {
    val uri = URI(value)
    uri.scheme == "https" && uri.host == "github.com" && uri.userInfo == null && uri.query == null && uri.fragment == null
}.getOrDefault(false)

private class NoReleasesException : IOException()
private class RateLimitedException : IOException()

private suspend fun httpGet(url: String): String = withContext(Dispatchers.IO) {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 10_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        // GitHub requires a User-Agent; this one names only the app.
        setRequestProperty("User-Agent", "Woodimension-Android-app")
    }
    try {
        when (val code = connection.responseCode) {
            in 200..299 -> connection.inputStream.bufferedReader().use { it.readText() }
            404 -> throw NoReleasesException()
            403, 429 -> throw RateLimitedException()
            else -> throw IOException("GitHub answered $code")
        }
    } finally {
        connection.disconnect()
    }
}
