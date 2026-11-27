package com.woodimension.app

import com.woodimension.app.data.content.DemoCodes
import com.woodimension.app.data.repository.RegistrationCodeFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistrationCodeFormatTest {

    @Test
    fun normalise_addsDashesAndUppercases() {
        assertEquals("WD-BK-7X92", RegistrationCodeFormat.normalise("wdbk7x92"))
        assertEquals("WD-BK-7X92", RegistrationCodeFormat.normalise(" wd-bk-7x92 "))
    }

    @Test
    fun isValid_acceptsOnlyTheCertificateFormat() {
        assertTrue(RegistrationCodeFormat.isValid("WD-BK-7X92"))
        assertFalse(RegistrationCodeFormat.isValid("WD-B1-7X92"))
        assertFalse(RegistrationCodeFormat.isValid("XX-BK-7X92"))
        assertFalse(RegistrationCodeFormat.isValid("WD-BK-7X9"))
    }

    @Test
    fun formatWhileTyping_insertsDashes() {
        assertEquals("WD", RegistrationCodeFormat.formatWhileTyping("wd"))
        assertEquals("WD-BK-7", RegistrationCodeFormat.formatWhileTyping("wdbk7"))
        assertEquals("WD-BK-7X92", RegistrationCodeFormat.formatWhileTyping("WD-BK-7X92-EXTRA"))
    }

    @Test
    fun demoCodes_matchFormatAndCategoryPrefix() {
        DemoCodes.records.values.forEach { record ->
            assertTrue(record.code, RegistrationCodeFormat.isValid(record.code))
            assertEquals(record.code, record.category.codePrefix, record.code.substring(3, 5))
        }
    }
}
