package com.woodimension.app

import com.woodimension.app.ui.studio.UndoHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoHistoryTest {
    private var now = 0L
    private fun history(max: Int = 50) = UndoHistory<Int>(maxSteps = max, groupWindowMillis = 1_000, clock = { now })

    @Test
    fun aDragIsOneUndoStep() {
        val h = history()
        var value = 0
        // 120 drag frames, 16 ms apart, like one two-second drag.
        repeat(120) {
            h.record(value, UndoHistory.Group.Move)
            value++
            now += 16
        }
        assertEquals(1, h.size)
        assertEquals(0, h.undo(value)) // one Undo goes back to before the drag
        assertFalse(h.canUndo)
    }

    @Test
    fun aPauseStartsANewStep() {
        val h = history()
        h.record(0, UndoHistory.Group.Text); now += 100
        h.record(1, UndoHistory.Group.Text); now += 2_000
        h.record(2, UndoHistory.Group.Text)
        assertEquals(2, h.size)
    }

    @Test
    fun differentKindsOfEditAreSeparateSteps() {
        val h = history()
        h.record(0, UndoHistory.Group.Text)
        h.record(1, UndoHistory.Group.Move)
        h.record(2) // a tap, e.g. picking a font
        h.record(3)
        assertEquals(4, h.size)
    }

    @Test
    fun historyIsCapped() {
        val h = history(max = 5)
        repeat(20) { h.record(it) }
        assertEquals(5, h.size)
        assertEquals(19, h.undo(20))
    }

    @Test
    fun redoWorksAndANewEditClearsIt() {
        val h = history()
        h.record(0)
        assertEquals(0, h.undo(1))
        assertTrue(h.canRedo)
        assertEquals(1, h.redo(0))
        h.undo(1)
        h.record(0)
        assertFalse(h.canRedo)
        assertNull(UndoHistory<Int>().undo(5))
    }

    @Test
    fun undoEndsAGroup() {
        val h = history()
        h.record(0, UndoHistory.Group.Move)
        h.record(1, UndoHistory.Group.Move)
        h.undo(2)
        h.record(0, UndoHistory.Group.Move) // dragging again right after Undo is a new step
        assertEquals(1, h.size)
        assertTrue(h.canUndo)
    }
}
