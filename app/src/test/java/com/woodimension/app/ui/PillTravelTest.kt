package com.woodimension.app.ui

import com.woodimension.app.data.model.PillAnimation
import org.junit.Assert.assertEquals
import org.junit.Test

class PillTravelTest {
    @Test fun `a spring settles on its target`() {
        var x = 0f
        var v = 0f
        repeat(400) { springStep(x, v, 100f, 700f, 0.72f, 0.008f).let { (nx, nv) -> x = nx; v = nv } }
        assertEquals(100f, x, 0.01f)
    }

    @Test fun `hop waits for the ball, longer for farther tabs`() {
        val t = PillTravel(5)
        t.noteSelection(0, PillAnimation.Hop)
        assertEquals(0L, t.arriveMs) // first selection: nothing travels
        t.noteSelection(1, PillAnimation.Hop)
        val near = t.arriveMs
        t.noteSelection(4, PillAnimation.Hop)
        assertEquals(true, t.arriveMs > near)
    }

    @Test fun `a swipe that already arrived doesn't wait`() {
        val t = PillTravel(3)
        t.noteSelection(0, PillAnimation.Magnet)
        t.arrivedBySwipe = true
        t.noteSelection(2, PillAnimation.Magnet)
        assertEquals(0L, t.arriveMs)
    }
}
