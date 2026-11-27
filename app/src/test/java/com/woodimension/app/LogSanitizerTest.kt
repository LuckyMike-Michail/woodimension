package com.woodimension.app

import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.data.diagnostics.LogSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class LogSanitizerTest {

    @Test
    fun removesRegistrationCodesAndDesignReferences() {
        val cleaned = LogSanitizer.clean("Failed for WD-BK-7X92 and wdbk7x92 in design WDD-7F3K-92QD")
        assertFalse(cleaned, cleaned.contains("7X92", ignoreCase = true))
        assertFalse(cleaned, cleaned.contains("WDD-7F3K"))
        assertTrue(cleaned.contains("[registration code]"))
        assertTrue(cleaned.contains("[design reference]"))
    }

    @Test
    fun removesEmailsSecretsAndTokens() {
        val cleaned = LogSanitizer.clean(
            "user a.b@example.org password=hunter2 api_key: 12345 Authorization: Bearer abc.def.ghi " +
                "hash 9f86d081884c7d659a2feaa0c55ad015",
        )
        assertFalse(cleaned, cleaned.contains("a.b@example.org"))
        assertFalse(cleaned, cleaned.contains("hunter2"))
        assertFalse(cleaned, cleaned.contains("abc.def.ghi"))
        assertFalse(cleaned, cleaned.contains("9f86d081884c7d659a2feaa0c55ad015"))
    }

    @Test
    fun keepsTheSiteOfALinkButNotItsPathOrQuery() {
        val cleaned = LogSanitizer.clean("GET https://api.github.com/repos/x/y?token=zzz failed")
        assertTrue(cleaned, cleaned.contains("https://api.github.com/"))
        assertFalse(cleaned, cleaned.contains("zzz"))
        assertFalse(cleaned, cleaned.contains("repos/x/y"))
    }

    @Test
    fun removesFilePathsAndLongNumbers() {
        val cleaned = LogSanitizer.clean("open /data/user/0/com.woodimension.app/files/Aoife.json and /storage/emulated/0/DCIM/me.jpg call 0871234567")
        assertFalse(cleaned, cleaned.contains("Aoife"))
        assertFalse(cleaned, cleaned.contains("me.jpg"))
        assertFalse(cleaned, cleaned.contains("0871234567"))
    }

    @Test
    fun leavesOrdinaryErrorTextAlone() {
        val text = "IllegalStateException: Preview has no size"
        assertEquals(text, LogSanitizer.clean(text))
    }

    @Test
    fun errorEntriesKeepTypeAndFramesButSanitiseTheMessage() {
        val error = IllegalStateException("bad code WD-KC-AB12", RuntimeException("for someone@example.com"))
        val entry = AppErrorLog.format("Test", error, frames = 2, now = Instant.parse("2026-11-27T10:00:00Z"))
        assertTrue(entry, entry.contains("java.lang.IllegalStateException"))
        assertTrue(entry, entry.contains("Caused by: java.lang.RuntimeException"))
        assertTrue(entry, entry.contains("  at "))
        assertFalse(entry, entry.contains("WD-KC-AB12"))
        assertFalse(entry, entry.contains("someone@example.com"))
    }

    @Test
    fun recordingWithoutStorageNeverThrows() {
        // Before init (as in unit tests) recording is a silent no-op.
        AppErrorLog.record("Test", RuntimeException("x"))
        assertTrue(AppErrorLog.errors().isEmpty())
    }
}
