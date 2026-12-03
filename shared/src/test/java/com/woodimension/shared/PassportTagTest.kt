package com.woodimension.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassportTagTest {
    @Test
    fun link_holdsOnlyThePublicSerial() {
        assertEquals("woodimension://passport/WDS-2026-BK-00142", PassportTag.uri("wds-2026-bk-00142 "))
    }

    @Test
    fun serial_isReadBackFromTheLink() {
        assertEquals("WDS-2026-BK-00142", PassportTag.serialFrom("woodimension://passport/WDS-2026-BK-00142"))
        assertEquals("WDS-2026-BK-00142", PassportTag.serialFrom("WOODIMENSION://passport/wds-2026-bk-00142/"))
    }

    @Test
    fun otherLinks_andPrivateCodes_areRefused() {
        assertNull(PassportTag.serialFrom("https://example.com/WDS-2026-BK-00142"))
        assertNull(PassportTag.serialFrom("woodimension://passport/WD-BK-7X92")) // a private registration code
        assertNull(PassportTag.serialFrom("woodimension://passport/"))
        assertNull(PassportTag.serialFrom(null))
        assertFalse(PassportTag.isSerial("WD-BK-7X92"))
        assertTrue(PassportTag.isSerial("WDS-2026-KC-00388"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun writingSomethingThatIsntASerial_fails() {
        PassportTag.uri("WD-BK-7X92")
    }
}
