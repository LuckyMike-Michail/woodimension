package com.woodimension.app.ui.ar

import com.woodimension.app.ui.ar.SpotPicker.Pick
import org.junit.Assert.assertEquals
import org.junit.Test

// Distances and heights are from the phone's own log over a desk (about 0.75 m high) and the floor (0 m).
class SpotPickerTest {
    private fun depth(d: Float, up: Float, h: Float = 0.75f) = SurfaceHit(SurfaceKind.Depth, d, up, h)
    private fun table(d: Float, h: Float = 0.75f) = SurfaceHit(SurfaceKind.Tabletop, d, 1f, h)
    private fun floor(d: Float) = SurfaceHit(SurfaceKind.Tabletop, d, 1f, 0f)
    private fun beyond(d: Float, h: Float = 0.75f) = SurfaceHit(SurfaceKind.TabletopBeyond, d, 1f, h)

    @Test fun `the floor behind the desk is never chosen`() {
        assertEquals(Pick.Nothing, SpotPicker.pick(listOf(depth(0.52f, 0.14f), floor(0.86f))))
    }

    @Test fun `a level depth reading in front of the floor is the desk`() {
        assertEquals(Pick.At(0), SpotPicker.pick(listOf(depth(0.49f, 0.9f), floor(1.2f))))
    }

    @Test fun `a rough reading at the height of the mapped desk lies on the desk`() {
        assertEquals(Pick.At(0), SpotPicker.pick(listOf(depth(0.30f, 0.2f), beyond(0.71f), floor(1.4f))))
    }

    @Test fun `the desk beyond its mapped part doesn't block and isn't chosen on its own`() {
        assertEquals(Pick.Nothing, SpotPicker.pick(listOf(beyond(0.70f), beyond(0.94f))))
        assertEquals(Pick.At(2), SpotPicker.pick(listOf(beyond(0.70f), beyond(0.94f), depth(1.13f, 1f))))
    }

    @Test fun `a depth reading on a mapped tabletop uses the tabletop`() {
        assertEquals(Pick.At(1), SpotPicker.pick(listOf(depth(0.82f, -0.01f), table(0.85f))))
    }

    @Test fun `a mapped tabletop nearest first is used`() {
        assertEquals(Pick.At(0), SpotPicker.pick(listOf(table(0.81f), depth(0.89f, 0.97f))))
    }

    @Test fun `a measured level slope makes a rough reading a surface`() {
        assertEquals(Pick.At(0), SpotPicker.pick(listOf(depth(0.47f, 0.35f), floor(0.95f)), fittedUp = 0.95f))
    }

    @Test fun `a wall in front`() {
        assertEquals(Pick.Wall, SpotPicker.pick(listOf(SurfaceHit(SurfaceKind.Wall, 0.6f, 0f), table(1.1f))))
    }

    @Test fun `nothing under the circle`() {
        assertEquals(Pick.Nothing, SpotPicker.pick(emptyList()))
        assertEquals(Pick.Nothing, SpotPicker.pick(listOf(depth(0.05f, 1f))))
    }

    @Test fun `levelness of a level and an upright square`() {
        val level = levelness(floatArrayOf(-1f, 0f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, -1f), floatArrayOf(0f, 0f, 1f))!!
        assertEquals(1f, level, 1e-4f)
        val wall = levelness(floatArrayOf(-1f, 0f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 1f, 0f), floatArrayOf(0f, -1f, 0f))!!
        assertEquals(0f, wall, 1e-4f)
    }
}
