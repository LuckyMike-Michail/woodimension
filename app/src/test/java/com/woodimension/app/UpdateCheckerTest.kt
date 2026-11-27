package com.woodimension.app

import com.woodimension.app.data.update.AppVersion
import com.woodimension.app.data.update.UpdateCheckResult
import com.woodimension.app.data.update.UpdateChecker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UpdateCheckerTest {

    /** Trimmed copy of what GitHub's "latest release" endpoint returns. */
    private fun release(tag: String) = """
        {
          "tag_name": "$tag",
          "html_url": "https://github.com/LuckyMike-Michail/woodimension/releases/tag/$tag",
          "assets": [
            { "name": "Woodimension-${tag.removePrefix("v")}-demo.apk",
              "browser_download_url": "https://github.com/LuckyMike-Michail/woodimension/releases/download/$tag/Woodimension-${tag.removePrefix("v")}-demo.apk" },
            { "name": "Woodimension-${tag.removePrefix("v")}.apk",
              "browser_download_url": "https://github.com/LuckyMike-Michail/woodimension/releases/download/$tag/Woodimension-${tag.removePrefix("v")}.apk" }
          ]
        }
    """.trimIndent()

    @Test
    fun versions_compareAsNumbers() {
        assertTrue(AppVersion.compare("0.1.10", "0.1.9") > 0)
        assertTrue(AppVersion.compare("0.2", "0.1.9") > 0)
        assertEquals(0, AppVersion.compare("v0.1.5", "0.1.5-demo"))
        assertEquals(0, AppVersion.compare("0.1.5", "0.1.5.0"))
        assertTrue(AppVersion.compare("0.1.4", "0.1.5") < 0)
    }

    @Test
    fun newerRelease_isAvailable_withTheMatchingApk() = runBlocking {
        val release = UpdateChecker { release("v0.1.6") }.check("0.1.5", isDemo = false)
        assertTrue(release is UpdateCheckResult.Available)
        val latest = (release as UpdateCheckResult.Available).latest
        assertEquals("0.1.6", latest.version)
        assertTrue(latest.apkUrl!!.endsWith("/Woodimension-0.1.6.apk"))

        val demo = UpdateChecker { release("v0.1.6") }.check("0.1.5-demo", isDemo = true) as UpdateCheckResult.Available
        assertTrue(demo.latest.apkUrl!!.endsWith("/Woodimension-0.1.6-demo.apk"))
    }

    @Test
    fun sameOrOlderRelease_isUpToDate() = runBlocking {
        assertTrue(UpdateChecker { release("v0.1.5") }.check("0.1.5", isDemo = false) is UpdateCheckResult.UpToDate)
        assertTrue(UpdateChecker { release("v0.1.5") }.check("0.1.5-demo", isDemo = true) is UpdateCheckResult.UpToDate)
        assertTrue(UpdateChecker { release("v0.1.4") }.check("0.1.5", isDemo = false) is UpdateCheckResult.UpToDate)
    }

    @Test
    fun problems_becomeFriendlyMessages() = runBlocking {
        val offline = UpdateChecker { throw IOException("no network") }.check("0.1.5", isDemo = false)
        assertTrue(offline is UpdateCheckResult.Failed)
        val garbled = UpdateChecker { "not json" }.check("0.1.5", isDemo = false)
        assertTrue(garbled is UpdateCheckResult.Failed)
    }
}
