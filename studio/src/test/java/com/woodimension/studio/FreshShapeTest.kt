package com.woodimension.studio

import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import com.woodimension.studio.ui.components.FreshShape
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FreshShapeTest {
    private val shapes = List(6) { RoundedPolygon.circle(numVertices = 3 + it) }

    @Test fun neverShowsTheSameShapeTwiceRunning() {
        var previous = FreshShape.pick("studio-a", shapes)
        repeat(300) {
            val next = FreshShape.pick("studio-a", shapes)
            assertNotSame(previous, next)
            assertTrue(next in shapes)
            previous = next
        }
    }

    @Test fun eachScreenRemembersItsOwnLastShape() {
        var banner = FreshShape.pick("studio-banner", shapes)
        var update = FreshShape.pick("studio-update", shapes)
        repeat(100) {
            val b = FreshShape.pick("studio-banner", shapes)
            val u = FreshShape.pick("studio-update", shapes)
            assertNotSame(banner, b)
            assertNotSame(update, u)
            banner = b; update = u
        }
    }
}
