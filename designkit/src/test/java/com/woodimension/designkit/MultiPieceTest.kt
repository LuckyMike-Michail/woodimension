package com.woodimension.designkit

import com.woodimension.app.data.model.MultiPiece
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MultiPieceTest {
    @Test fun `the discount steps up with the number of pieces`() {
        assertEquals(0, MultiPiece.percentOff(1))
        assertEquals(0, MultiPiece.percentOff(2))
        assertEquals(10, MultiPiece.percentOff(3))
        assertEquals(10, MultiPiece.percentOff(4))
        assertEquals(15, MultiPiece.percentOff(5))
        assertEquals(20, MultiPiece.percentOff(12))
        assertEquals(3 to 10, MultiPiece.nextStep(2))
        assertNull(MultiPiece.nextStep(10))
    }

    @Test fun `discounted totals round to 10 cents`() {
        assertEquals(2100, MultiPiece.discounted(2100, 2))
        assertEquals(1890, MultiPiece.discounted(2100, 3)) // €21 less 10%
        assertEquals(2550, MultiPiece.discounted(3000, 5)) // €30 less 15%
    }

    @Test fun `ready times follow the number of pieces`() {
        assertEquals("Usually ready in 1–2 days", MultiPiece.readyLabel(3))
        assertEquals("Usually ready in 2–4 days", MultiPiece.readyLabel(4))
        assertEquals("Usually ready in 5–7 days", MultiPiece.readyLabel(9))
    }
}
