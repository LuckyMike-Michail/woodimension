package com.woodimension.app

import com.woodimension.app.designsystem.component.ExpressiveShapeCount
import com.woodimension.app.designsystem.component.ShapePlaylist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class ShapePlaylistTest {

    @Test
    fun usesAll35ExpressiveShapes() {
        assertEquals(35, ExpressiveShapeCount)
    }

    @Test
    fun eachPlaylistPlaysEveryShapeOnce() {
        val playlist = ShapePlaylist(35, Random(3))
        repeat(4) {
            val round = List(35) { playlist.next() }
            assertEquals((0 until 35).toSet(), round.toSet())
        }
    }

    @Test
    fun aShapeNeverMorphsIntoItself() {
        val playlist = ShapePlaylist(35, Random(11))
        var previous = playlist.next()
        repeat(35 * 50) {
            val next = playlist.next()
            assertNotEquals(previous, next)
            previous = next
        }
    }

    @Test
    fun playlistsAreReshuffled() {
        val playlist = ShapePlaylist(35, Random(5))
        val first = List(35) { playlist.next() }
        val second = List(35) { playlist.next() }
        assertNotEquals(first, second)
    }
}
