package com.woodimension.app

import com.woodimension.app.data.diagnostics.DeviceSnapshot
import com.woodimension.app.data.diagnostics.DiagnosticsConfig
import com.woodimension.app.data.diagnostics.DiagnosticsReport
import com.woodimension.app.data.diagnostics.UsageCounts
import com.woodimension.app.data.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.random.Random

class DiagnosticsReportTest {

    private val device = DeviceSnapshot(
        appVersionName = "0.1.0-prototype", appVersionCode = 1, buildType = "release",
        manufacturer = "Google", model = "Pixel 8", androidVersion = "16", sdkInt = 36,
        screenWidthDp = 412, screenHeightDp = 915, density = 2.625f, fontScale = 1f,
        language = "en", systemDarkMode = true, materialYouSupported = true,
    )

    private fun body(prefs: UserPreferences = UserPreferences(), note: String = "") = DiagnosticsReport.body(
        reportId = "ABCD-2345",
        createdAt = Instant.parse("2026-11-27T10:15:30.123Z"),
        device = device,
        prefs = prefs,
        usage = UsageCounts(products = 3, designs = 2, badgesUnlocked = 1, badgesTotal = 6),
        note = note,
    )

    @Test
    fun body_startsAndEndsWithMarkers() {
        val text = body()
        assertTrue(text.startsWith(DiagnosticsConfig.BODY_START))
        assertTrue(text.endsWith(DiagnosticsConfig.BODY_END))
    }

    @Test
    fun body_neverIncludesTheDisplayName() {
        val text = body(prefs = UserPreferences(displayName = "Aoife Murphy"))
        assertFalse(text.contains("Aoife"))
    }

    @Test
    fun subject_startsWithFilterTag() {
        assertTrue(DiagnosticsReport.subject(device, "ABCD-2345").startsWith(DiagnosticsConfig.SUBJECT_TAG))
    }

    @Test
    fun cleanNote_defangsLinksAndLimitsLength() {
        val cleaned = DiagnosticsReport.cleanNote("see https://evil.example and www.spam.example")
        assertFalse(cleaned.contains("https://"))
        assertFalse(cleaned.contains("www."))
        assertTrue(cleaned.contains("hxxps://"))
        assertEquals(DiagnosticsConfig.MAX_NOTE_LENGTH, DiagnosticsReport.cleanNote("x".repeat(2_000)).length)
    }

    @Test
    fun reportId_hasReadableFormat() {
        val id = DiagnosticsReport.newReportId(Random(1))
        assertTrue(id, Regex("^[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$").matches(id))
    }
}
