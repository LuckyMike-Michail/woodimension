package com.woodimension.wear

import com.woodimension.shared.watch.WatchOrder
import com.woodimension.shared.watch.WatchOrderGroup
import com.woodimension.shared.watch.WatchPiece
import com.woodimension.shared.watch.WatchSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class TileTextTest {
    @Test
    fun saysWhatToDoBeforePairingAndBeforeTheFirstCopy() {
        assertEquals("Not paired", TileText.from(WatchState()).title)
        assertEquals("Waiting for your phone", TileText.from(WatchState(pairedPhone = "p")).title)
    }

    @Test
    fun showsTheLatestOrderOrTheCollection() {
        val order = WatchOrder("WDO-1", "Bookmark", "Laser engraving or cutting", 5, 9, WatchOrderGroup.Active)
        val withOrder = TileText.from(WatchState(pairedPhone = "p", snapshot = WatchSnapshot(1, orders = listOf(order))))
        assertEquals(TileText("In the workshop", "Bookmark", "Laser engraving or cutting · step 5 of 9"), withOrder)
        val none = TileText.from(WatchState(pairedPhone = "p", snapshot = WatchSnapshot(1, pieces = listOf(WatchPiece("A", "Bookmark", "Birch")))))
        assertEquals("1 piece in your collection", none.detail)
    }
}
