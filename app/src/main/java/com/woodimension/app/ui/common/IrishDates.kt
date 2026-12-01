package com.woodimension.app.ui.common

import java.text.DateFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * How dates look everywhere in the app: the Irish way, day first ("1 Dec 2026", "1 Dec 2026, 21:49"), whatever
 * language the phone is set to. One place, so every screen agrees.
 */
object IrishDates {
    val locale: Locale = Locale.Builder().setLanguage("en").setRegion("IE").build()

    /** "1 Dec 2026" */
    val date: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)

    /** "1 December 2026" */
    val longDate: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)

    /** "1 Dec 2026, 21:49" */
    val dateTime: DateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)

    /** The same for the older java.text style used with epoch milliseconds. */
    fun dateInstance(): DateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
    fun dateTimeInstance(): DateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
}
