package com.woodimension.app

import com.woodimension.app.data.update.NoteBlock
import com.woodimension.app.data.update.ReleaseNotesText
import com.woodimension.app.data.update.UpdateChecker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** "What's new in the update": which releases are shown, in what order, and how their notes read. */
class UpdateChangesTest {
    private fun release(tag: String, body: String = "## What's new\n\n- Something in $tag", draft: Boolean = false, apk: Boolean = true, apkHost: String = "github.com") =
        """{"tag_name":"$tag","name":"Woodimension $tag","draft":$draft,"published_at":"2026-11-30T00:12:04Z","html_url":"https://github.com/LuckyMike-Michail/woodimension/releases/tag/$tag",
            "body":${org.json.JSONObject.quote(body)},
            "assets":[${if (apk) """{"name":"Woodimension-${tag.removePrefix("v")}.apk","browser_download_url":"https://$apkHost/x/$tag.apk"},{"name":"Woodimension-${tag.removePrefix("v")}-demo.apk","browser_download_url":"https://$apkHost/x/$tag-demo.apk"}""" else ""}]}"""

    private fun list(vararg items: String) = items.joinToString(",", "[", "]")

    @Test
    fun onlyNewerReleasesAreShown_newestFirst_skippingDrafts() {
        val json = list(release("v0.2.9"), release("v0.3.1"), release("v0.2.5"), release("v0.3.0"), release("v0.4.0", draft = true))
        val changes = UpdateChecker.parseChanges(json, "0.2.9", isDemo = false)
        assertEquals(listOf("0.3.1", "0.3.0"), changes.releases.map { it.version })
    }

    @Test
    fun aStudioReleaseInTheSameRepoIsNeverShownAsAnUpdate() {
        val json = list(release("studio-v0.1.1"), release("studio-v9.9.9"), release("v0.3.1"))
        val changes = UpdateChecker.parseChanges(json, "0.3.0", isDemo = false)
        assertEquals(listOf("0.3.1"), changes.releases.map { it.version })
    }

    @Test
    fun skippedVersionsAreAllListed_andVersionNumbersCompareAsNumbers() {
        val json = list(release("v0.1.10"), release("v0.1.9"), release("v0.1.2"), release("v0.2.0"))
        // "0.1.10" is newer than "0.1.9", not older.
        val changes = UpdateChecker.parseChanges(json, "0.1.5-demo", isDemo = true)
        assertEquals(listOf("0.2.0", "0.1.10", "0.1.9"), changes.releases.map { it.version })
    }

    @Test
    fun theUpdateLinkMatchesTheBuildAndStaysOnGithub() {
        val json = list(release("v0.3.0"))
        assertEquals("https://github.com/x/v0.3.0.apk", UpdateChecker.parseChanges(json, "0.2.9", isDemo = false).apkUrl)
        assertEquals("https://github.com/x/v0.3.0-demo.apk", UpdateChecker.parseChanges(json, "0.2.9", isDemo = true).apkUrl)
        // A link that leaves GitHub is never used; the release page is the fallback.
        val outside = UpdateChecker.parseChanges(list(release("v0.3.0", apkHost = "evil.example")), "0.2.9", isDemo = false)
        assertNull(outside.apkUrl)
        assertTrue(outside.pageUrl.startsWith("https://github.com/"))
        assertNull(UpdateChecker.parseChanges(list(release("v0.3.0", apk = false)), "0.2.9", isDemo = false).apkUrl)
    }

    @Test
    fun nothingNewMeansAnEmptyList() {
        assertTrue(UpdateChecker.parseChanges(list(release("v0.2.9"), release("v0.2.5")), "0.2.9", isDemo = false).releases.isEmpty())
    }

    @Test
    fun releaseNotesReadAsPlainText_andStopBeforeTheInstallTable() {
        val body = """
            # Woodimension 0.3.0 — Open Beta

            > **This is an Open Beta.** It's public, but still being worked on.

            ## ✨ What's new

            - **Your data** (Profile › Your data): export everything, see [the changelog](https://github.com/x/y).
            - `Care reminders` for each piece

            The full list is in [CHANGELOG.md](CHANGELOG.md#030) and in the app.

            ---

            ## Which APK should I install?

            | File | For |
            | --- | --- |
            | `a.apk` | everyday |

            ## Known issues in this beta

            - Placeholder text.
        """.trimIndent()
        val blocks = ReleaseNotesText.blocks(body)
        assertEquals(
            listOf(
                NoteBlock.Paragraph("This is an Open Beta. It's public, but still being worked on."),
                NoteBlock.Heading("✨ What's new"),
                NoteBlock.Bullet("Your data (Profile › Your data): export everything, see the changelog."),
                NoteBlock.Bullet("Care reminders for each piece"),
            ),
            blocks,
        )
    }

    @Test
    fun aFailedFetchGivesNoChangesInsteadOfCrashing() = runBlocking {
        val broken = UpdateChecker(fetchReleases = { "not json" })
        assertNull(broken.changesSince("0.2.9", isDemo = false))
        val offline = UpdateChecker(fetchReleases = { throw java.io.IOException("offline") })
        assertNull(offline.changesSince("0.2.9", isDemo = false))
        val ok = UpdateChecker(fetchReleases = { list(release("v0.3.0")) })
        assertEquals(1, ok.changesSince("0.2.9", isDemo = false)?.releases?.size)
    }
}
