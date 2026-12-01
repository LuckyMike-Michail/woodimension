package com.woodimension.studio

import com.woodimension.studio.data.ReleasesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleasesParseTest {
    private fun release(tag: String, draft: Boolean = false, vararg files: String) =
        """{"tag_name":"$tag","name":"Release $tag","draft":$draft,"published_at":"2026-12-01T10:00:00Z","assets":[${files.joinToString(",") { """{"name":"$it"}""" }}]}"""

    @Test fun listsBothAppsNewestAsGivenAndTellsThemApart() {
        val json = "[" + listOf(release("studio-v0.1.6", false, "Woodimension-Studio-0.1.6.apk"), release("v0.3.5", false, "Woodimension-0.3.5.apk", "Woodimension-0.3.5-demo.apk")).joinToString(",") + "]"
        val list = ReleasesRepository.parse(json)
        assertEquals(listOf("studio-v0.1.6", "v0.3.5"), list.map { it.tag })
        assertTrue(list[0].isStudio); assertFalse(list[1].isStudio)
        assertEquals(2, list[1].files.size)
        assertEquals("2026-12-01", list[0].date)
    }

    @Test fun draftsAreLeftOut() {
        val list = ReleasesRepository.parse("[" + release("v9.9.9", true) + "," + release("v0.3.5") + "]")
        assertEquals(listOf("v0.3.5"), list.map { it.tag })
    }
}
