package com.woodimension.studio

import com.woodimension.studio.data.StudioUpdateChecker
import com.woodimension.studio.data.StudioUpdateResult
import com.woodimension.studio.data.StudioVersion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioUpdateCheckerTest {
    private fun release(tag: String, draft: Boolean = false, apkHost: String = "github.com", withApk: Boolean = true) =
        """{"tag_name":"$tag","name":"Studio $tag","draft":$draft,"published_at":"2026-12-01T10:00:00Z","html_url":"https://github.com/o/r/releases/tag/$tag",
            "body":${org.json.JSONObject.quote("## What's new\n\n- **Settings** page")},
            "assets":[${if (withApk) """{"name":"Woodimension-Studio-1.apk","browser_download_url":"https://$apkHost/o/r/releases/download/$tag/Woodimension-Studio-1.apk"}""" else ""}]}"""

    private fun list(vararg items: String) = items.joinToString(",", "[", "]")

    @Test fun versionsCompareAsNumbers() {
        assertTrue(StudioVersion.compare("0.1.10", "0.1.9") > 0)
        assertEquals(0, StudioVersion.compare("studio-v0.1.1", "0.1.1-debug"))
        assertTrue(StudioVersion.compare("0.1.0", "0.1.1") < 0)
    }

    @Test fun onlyStudioReleasesCount_customerAppReleasesAreIgnored() {
        val json = list(release("v0.3.4"), release("studio-v0.1.1"), release("v9.9.9"))
        assertEquals(listOf("0.1.1"), StudioUpdateChecker.parse(json).map { it.version })
    }

    @Test fun draftsAreIgnored_newestFirst() {
        val json = list(release("studio-v0.1.2"), release("studio-v0.1.10"), release("studio-v0.2.0", draft = true), release("studio-v0.1.9"))
        assertEquals(listOf("0.1.10", "0.1.9", "0.1.2"), StudioUpdateChecker.parse(json).map { it.version })
    }

    @Test fun aNewerReleaseIsOffered_withTidyNotesAndTheApkLink() = runBlocking {
        val result = StudioUpdateChecker { list(release("studio-v0.1.2")) }.check("0.1.1")
        val available = result as StudioUpdateResult.Available
        assertEquals("0.1.2", available.release.version)
        assertTrue(available.release.apkUrl!!.startsWith("https://github.com/"))
        assertFalse(available.release.notes.contains("**"))
        assertTrue(available.release.notes.contains("Settings page"))
    }

    @Test fun sameOrOlder_isUpToDate() = runBlocking {
        assertTrue(StudioUpdateChecker { list(release("studio-v0.1.1")) }.check("0.1.1-debug") is StudioUpdateResult.UpToDate)
        assertTrue(StudioUpdateChecker { list(release("studio-v0.1.0")) }.check("0.1.1") is StudioUpdateResult.UpToDate)
    }

    @Test fun noStudioReleaseYet_andUnreachable_areFailuresNotCrashes() = runBlocking {
        assertTrue(StudioUpdateChecker { list(release("v0.3.4")) }.check("0.1.1") is StudioUpdateResult.Failed)
        assertTrue(StudioUpdateChecker { error("offline") }.check("0.1.1") is StudioUpdateResult.Failed)
    }

    @Test fun anApkLinkOffGitHubIsNotFollowed() {
        assertNull(StudioUpdateChecker.parse(list(release("studio-v0.1.2", apkHost = "evil.example"))).single().apkUrl)
        assertNull(StudioUpdateChecker.parse(list(release("studio-v0.1.2", withApk = false))).single().apkUrl)
    }
}
