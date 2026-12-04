package com.woodimension.app.ui.ar

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SteadinessTest {
    @Test fun `small corrections are ignored`() {
        val s = PieceSteadier()
        val start = floatArrayOf(0f, 0.75f, -0.5f)
        assertArrayEquals(start, s.update(start), 0f)
        assertArrayEquals(start, s.update(floatArrayOf(0.003f, 0.752f, -0.5f)), 0f)
    }

    @Test fun `a real move is followed smoothly, then settles exactly`() {
        val s = PieceSteadier()
        s.update(floatArrayOf(0f, 0f, 0f))
        val first = s.update(floatArrayOf(0.05f, 0f, 0f))
        assertTrue(first[0] > 0f && first[0] < 0.05f)
        var p = first
        repeat(200) { p = s.update(floatArrayOf(0.05f, 0f, 0f)) }
        assertEquals(0.05f, p[0], 1e-6f)
    }

    @Test fun `light levels`() {
        assertEquals(LightLevel.TooDark, LightMeter.level(20f))
        assertEquals(LightLevel.Low, LightMeter.level(50f))
        assertEquals(LightLevel.Good, LightMeter.level(120f))
    }

    @Test fun `mean brightness of a plane`() {
        val buf = java.nio.ByteBuffer.wrap(ByteArray(16 * 16) { 200.toByte() })
        assertEquals(200f, LightMeter.mean(buf, 16, 16, 16, 1, step = 4), 0.01f)
    }
}
