package com.woodimension.studio

import com.woodimension.studio.data.GiftState
import com.woodimension.studio.data.PieceOwner
import com.woodimension.studio.data.SerialSearch
import com.woodimension.studio.data.StudioGift
import com.woodimension.studio.data.StudioPiece
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class PiecesTest {
    private val now = Instant.parse("2026-12-04T12:00:00Z")

    @Test
    fun serialsAreTypedForgivingly() {
        assertEquals("WDS-2026-BK-00001", SerialSearch.normalise("wds 2026 bk 1"))
        assertEquals("WDS-2026-BK-00142", SerialSearch.normalise("2026-bk-142"))
        assertEquals("WDS-2026-BK-00001", SerialSearch.normalise("WDS-2026-BK-00001"))
        assertNull(SerialSearch.normalise("WD-BK-RBAF"))
    }

    @Test
    fun aPiecesOwnerIsReadWithoutAnyName() {
        val toInstant = { v: Any? -> v as? Instant }
        assertEquals(PieceOwner.NotRegistered, StudioPiece.from("h", mapOf("serial" to "S", "redeemedBy" to null), toInstant).owner)
        val registered = StudioPiece.from("h", mapOf("serial" to "S", "redeemedBy" to "abcdefWXYZ"), toInstant).owner
        assertEquals("WXYZ", (registered as PieceOwner.Registered).guestTag)
        assertTrue(StudioPiece.from("h", mapOf("serial" to "S", "redeemedBy" to "gifted"), toInstant).owner is PieceOwner.Gifted)
    }

    @Test
    fun aWaitingGiftPastItsEndHasExpired() {
        assertEquals(GiftState.Waiting, StudioGift.stateOf("waiting", now.plusSeconds(60), now))
        assertEquals(GiftState.Expired, StudioGift.stateOf("waiting", now.minusSeconds(60), now))
        assertEquals(GiftState.Received, StudioGift.stateOf("accepted", now.minusSeconds(60), now))
        assertEquals(GiftState.Cancelled, StudioGift.stateOf("cancelled", null, now))
    }
}
