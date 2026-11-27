package com.woodimension.app

import com.woodimension.app.data.diagnostics.DeviceSnapshot
import com.woodimension.app.data.diagnostics.DiagnosticsConfig
import com.woodimension.app.data.diagnostics.DiagnosticsOptions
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
        assertEquals(DiagnosticsConfig.MAX_NOTE_LENGTH, DiagnosticsReport.cleanNote("ab ".repeat(1_000)).length)
    }

    @Test
    fun cleanNote_removesCodesAndEmails() {
        val cleaned = DiagnosticsReport.cleanNote("Code WD-BK-7X92 failed, write to me at someone@example.com")
        assertFalse(cleaned.contains("WD-BK-7X92"))
        assertFalse(cleaned.contains("someone@example.com"))
    }

    @Test
    fun body_includesOnlyChosenSections() {
        val text = DiagnosticsReport.body(
            reportId = "ABCD-2345",
            createdAt = Instant.parse("2026-11-27T10:15:30Z"),
            device = device,
            prefs = UserPreferences(),
            usage = UsageCounts(1, 1, 1, 1),
            note = "",
            options = DiagnosticsOptions(appVersion = false, androidVersion = false, device = false, settings = false, usage = false),
        )
        assertFalse(text.contains("[App]"))
        assertFalse(text.contains("Pixel 8"))
        assertFalse(text.contains("[App settings]"))
        assertFalse(text.contains("[Recent errors"))
        assertTrue(text.contains("Report ID: ABCD-2345"))
    }

    @Test
    fun body_sanitisesErrorLogsAndCrash() {
        val text = DiagnosticsReport.body(
            reportId = "ABCD-2345",
            createdAt = Instant.parse("2026-11-27T10:15:30Z"),
            device = device,
            prefs = UserPreferences(),
            usage = UsageCounts(1, 1, 1, 1),
            note = "",
            options = DiagnosticsOptions(errorLogs = true, crash = true),
            errors = listOf("IllegalStateException: code WD-KC-AB12 token=abc123secret"),
            crash = "NullPointerException at /data/user/0/com.woodimension.app/files/x.json",
        )
        assertTrue(text.contains("[Recent errors"))
        assertFalse(text.contains("WD-KC-AB12"))
        assertFalse(text.contains("abc123secret"))
        assertFalse(text.contains("/data/user/0"))
    }

    @Test
    fun subject_canLeaveOutTheVersion() {
        val subject = DiagnosticsReport.subject(device, "ABCD-2345", DiagnosticsOptions(appVersion = false))
        assertFalse(subject.contains(device.appVersionName))
    }

    @Test
    fun emailIsNotConfiguredYet() {
        // Sending stays off until the official address is added to DiagnosticsConfig.
        assertEquals(DiagnosticsConfig.EMAIL_ADDRESS.isNotBlank(), DiagnosticsConfig.isEmailConfigured)
    }

    @Test
    fun reportId_hasReadableFormat() {
        val id = DiagnosticsReport.newReportId(Random(1))
        assertTrue(id, Regex("^[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$").matches(id))
    }
}
