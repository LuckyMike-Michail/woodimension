package com.woodimension.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Room the floating side pill takes at the start or end of a phone turned sideways. Tab screens
 * run the full width of the screen and slide *under* the pill, like they slide under the bottom
 * pill: their first items start clear of it ([sideBarContentPadding]), and rows that scroll
 * sideways reach the screen edge ([sideBarBleed]) so their cards pass behind the pill and
 * come out the other side instead of being cut off in a straight line beside it.
 */
@Immutable
data class SideBarInset(val start: Dp = 0.dp, val end: Dp = 0.dp) {
    val isNone: Boolean get() = start == 0.dp && end == 0.dp
}

val LocalSideBarInset = compositionLocalOf { SideBarInset() }

/** Padding for a scrolling container (or row): [horizontal] each side, plus the room the side pill takes. */
@Composable
fun sideBarContentPadding(top: Dp = 0.dp, bottom: Dp = 0.dp, horizontal: Dp = 0.dp): PaddingValues {
    val inset = LocalSideBarInset.current
    return PaddingValues(start = horizontal + inset.start, end = horizontal + inset.end, top = top, bottom = bottom)
}

/** Pads a non-scrolling screen (or a floating button) so it stays clear of the side pill. */
@Composable
fun Modifier.sideBarPadding(): Modifier {
    val inset = LocalSideBarInset.current
    return if (inset.isNone) this else padding(start = inset.start, end = inset.end)
}

/**
 * Lets a sideways-scrolling row, inside a list padded with [sideBarContentPadding], reach the
 * screen edge (under the pill). Give the row [sideBarContentPadding] with its own horizontal
 * padding, so its first card lines up with the rest of the content.
 */
@Composable
fun Modifier.sideBarBleed(): Modifier {
    val inset = LocalSideBarInset.current
    if (inset.isNone) return this
    return layout { measurable, constraints ->
        val start = inset.start.roundToPx()
        val end = inset.end.roundToPx()
        val width = constraints.maxWidth + start + end
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(-start, 0) }
    }
}
