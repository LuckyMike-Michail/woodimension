package com.woodimension.app.ui.studio

/**
 * Undo and redo for Creative Studio.
 *
 * Continuous edits are grouped into one step: every frame of dragging the text, or every letter
 * typed in a row, would otherwise be its own step (a one-second drag was dozens of Undo taps).
 * Edits of the same [group] that follow each other within [groupWindowMillis] join the step
 * that's already there; anything else starts a new one. At most [maxSteps] are kept.
 */
class UndoHistory<T>(
    private val maxSteps: Int = 50,
    private val groupWindowMillis: Long = 1_200,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
) {
    /** Kinds of edit that arrive many times in a row and count as one step. */
    enum class Group { Text, Name, Move }

    private val undo = ArrayDeque<T>()
    private val redo = ArrayDeque<T>()
    private var lastGroup: Group? = null
    private var lastAt = 0L

    val canUndo: Boolean get() = undo.isNotEmpty()
    val canRedo: Boolean get() = redo.isNotEmpty()
    val size: Int get() = undo.size

    /** Call before applying an edit, with the state as it was before the edit. */
    fun record(before: T, group: Group? = null) {
        val now = clock()
        val continues = group != null && group == lastGroup && now - lastAt <= groupWindowMillis
        if (!continues) {
            undo.addLast(before)
            while (undo.size > maxSteps) undo.removeFirst()
        }
        lastGroup = group
        lastAt = now
        redo.clear()
    }

    /** Returns the state to go back to, or null if there's nothing to undo. */
    fun undo(current: T): T? {
        val previous = undo.removeLastOrNull() ?: return null
        redo.addLast(current)
        lastGroup = null
        return previous
    }

    fun redo(current: T): T? {
        val next = redo.removeLastOrNull() ?: return null
        undo.addLast(current)
        lastGroup = null
        return next
    }

    fun clear() {
        undo.clear()
        redo.clear()
        lastGroup = null
    }
}
