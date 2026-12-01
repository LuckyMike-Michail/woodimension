package com.woodimension.app

import com.woodimension.app.ui.common.IrishDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class IrishDatesTest {
    @Test
    fun datesAreDayFirstWhateverThePhoneLanguageIs() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US) // a phone set to American English must still show Irish dates
            assertEquals("1 Dec 2026", IrishDates.date.format(LocalDate.of(2026, 12, 1)))
            assertEquals("1 December 2026", IrishDates.longDate.format(LocalDate.of(2026, 12, 1)))
            assertTrue(IrishDates.dateTime.format(LocalDate.of(2026, 12, 1).atTime(21, 49)).startsWith("1 Dec 2026"))
            assertEquals("1 Dec 2026", IrishDates.dateInstance().format(java.util.GregorianCalendar(2026, 11, 1).time))
        } finally {
            Locale.setDefault(saved)
        }
    }
}
