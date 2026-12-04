package com.woodimension.studio

import com.woodimension.studio.data.NewCode
import org.junit.Assert.assertEquals
import org.junit.Test

class NewCodeTest {
    @Test
    fun aCodeIsPrintedWithItsSerial_orAloneWithoutOne() {
        assertEquals("WD-KC-ABCD   serial WDS-2026-KC-00001", NewCode("WD-KC-ABCD", "WDS-2026-KC-00001").line)
        assertEquals("WD-KC-ABCD", NewCode("WD-KC-ABCD", null).line)
    }
}
