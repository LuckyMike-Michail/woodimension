package com.woodimension.wear

import com.woodimension.shared.watch.WatchAppearance
import com.woodimension.shared.watch.WatchOrder
import com.woodimension.shared.watch.WatchOrderGroup
import com.woodimension.shared.watch.WatchSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchLookTest {
    private val phone = WatchAppearance("Ocean", textScale = 1.3f, bold = true, reduceMotion = true, haptics = false)

    @Test
    fun matchMyPhoneFollowsThePhoneUntilSwitchedOff() {
        val following = EffectiveAppearance.of(WatchSettings(matchPhone = true, theme = WatchTheme.Rose), phone)
        assertEquals(WatchTheme.Ocean, following.theme)
        assertTrue(following.fromPhone && following.bold && following.reduceMotion && !following.haptics)
        assertEquals(1.3f, following.textSize)
        val own = EffectiveAppearance.of(WatchSettings(matchPhone = false, theme = WatchTheme.Rose), phone)
        assertEquals(WatchTheme.Rose, own.theme)
        assertFalse(own.fromPhone)
        // A phone that hasn't sent its appearance yet: the watch's own choices.
        assertEquals(WatchTheme.Rose, EffectiveAppearance.of(WatchSettings(matchPhone = true, theme = WatchTheme.Rose), null).theme)
    }

    @Test
    fun unknownOrPhoneOnlyThemesFallBackSafely() {
        assertEquals(WatchTheme.Woodimension, WatchTheme.from("Rainbow"))
        assertEquals(WatchTheme.WatchFace, WatchTheme.from("WatchFace"))
        assertFalse(WatchTheme.Custom in WatchTheme.choosable)
        assertEquals(WatchTextSize.Large, WatchTextSize.closest(1.16f))
    }

    @Test
    fun theRingRunsLeftToRightAlongTheBottom() {
        val angles = RingDestination.entries.indices.map { RingGeometry.angleOf(it) }
        assertTrue("left to right means falling angles", angles.zipWithNext().all { (a, b) -> a > b })
        assertEquals(90f, angles[2], 0.01f) // the middle one sits at 6 o'clock
        assertTrue(angles.first() <= 90f + RingGeometry.SWEEP / 2 && angles.last() >= 90f - RingGeometry.SWEEP / 2)
        assertEquals(RingDestination.Collection, RingDestination.of("pieces"))
    }

    @Test
    fun theComplicationShowsTheLatestOrder() {
        val order = WatchOrder("WDO-1", "Keychain", "Laser engraving or cutting", 5, 9, WatchOrderGroup.Active)
        val w = ComplicationWords.from(WatchState(pairedPhone = "p", snapshot = WatchSnapshot(1, orders = listOf(order))))
        assertEquals("5/9", w.short)
        assertEquals("Laser", w.title)
        assertEquals("Ready", ComplicationWords.of(order.copy(group = WatchOrderGroup.Ready)).title)
        assertEquals("Pair", ComplicationWords.from(WatchState()).short)
        assertEquals("–", ComplicationWords.from(WatchState(pairedPhone = "p", snapshot = WatchSnapshot(1))).short)
    }
}
