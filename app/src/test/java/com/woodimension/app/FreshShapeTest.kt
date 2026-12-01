package com.woodimension.app

import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import com.woodimension.app.designsystem.shapes.FreshShape
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FreshShapeTest {
    private val shapes = List(6) { RoundedPolygon.circle(numVertices = 3 + it) }

    @Test fun neverShowsTheSameShapeTwiceRunning() {
        var previous = FreshShape.pick("test-a", shapes)
        repeat(300) {
            val next = FreshShape.pick("test-a", shapes)
            assertNotSame(previous, next)
            assertTrue(next in shapes)
            previous = next
        }
    }

    @Test fun eachScreenRemembersItsOwnLastShape() {
        var home = FreshShape.pick("t-home", shapes)
        var profile = FreshShape.pick("t-profile", shapes)
        repeat(100) {
            val h = FreshShape.pick("t-home", shapes)
            val p = FreshShape.pick("t-profile", shapes)
            assertNotSame(home, h)
            assertNotSame(profile, p)
            home = h; profile = p
        }
    }

    @Test fun aSingleChoiceIsJustUsed() {
        val only = listOf(shapes.first())
        assertSame(only.first(), FreshShape.pick("solo", only))
        assertSame(only.first(), FreshShape.pick("solo", only))
    }
}
