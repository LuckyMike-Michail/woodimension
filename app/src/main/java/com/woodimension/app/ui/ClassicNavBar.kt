package com.woodimension.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.NavMotion
import com.woodimension.app.designsystem.theme.isPerformanceMode
import com.woodimension.app.designsystem.theme.WoodMotion
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.ui.navigation.isTopLevel

// Sizes follow the Material 3 navigation bar the app shipped with in 0.1.1.
private val LabelledBarHeight = 80.dp
private val IconOnlyBarHeight = 64.dp
private val BubbleMaxWidth = 64.dp
private val BubbleHeight = 32.dp
private val IconSize = 24.dp
private val LabelledBubbleTop = 12.dp
/** Icons only: the bubble (and icon) centred in the shorter bar. */
private val IconOnlyBubbleTop = (IconOnlyBarHeight - BubbleHeight) / 2
private val LabelGap = 4.dp

/** Remembers the last selected tab and which way the bubble is travelling. */
private class ClassicTracker(var lastIndex: Int) {
    var movingForward = true
}

/**
 * The classic full-width bottom bar: icons along the bottom with their names underneath.
 *
 * Tapping a tab slides the bubble behind the selected icon over to the new one: its leading
 * edge springs ahead while the trailing edge follows, so it stretches across, then lands on
 * the new icon with a slight overshoot. Icon and label colours change smoothly.
 *
 * With [showLabels] off it's icons only: the names fade and collapse, the bar gets shorter and
 * the icons (and bubble) centre vertically. Every tab keeps its name for screen readers.
 */
@Composable
internal fun ClassicNavigationBar(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
    showLabels: Boolean = true,
) {
    val destinations = TopLevelDestination.entries
    val tracker = remember { ClassicTracker(0) }
    val currentIndex = destinations.indexOfFirst { currentDestination.isTopLevel(it) }
    // While the bar slides away on a deeper screen, keep the bubble on the last tab.
    if (currentIndex >= 0 && currentIndex != tracker.lastIndex) {
        tracker.movingForward = currentIndex > tracker.lastIndex
        tracker.lastIndex = currentIndex
    }
    val selectedIndex = tracker.lastIndex

    val reduced = LocalReducedMotion.current
    val colors = MaterialTheme.colorScheme
    // 1 = labels showing, 0 = icons only. Read only in layout and drawing, so toggling the
    // setting resizes the bar smoothly without recomposing it every frame.
    val labels by animateFloatAsState(
        if (showLabels) 1f else 0f,
        if (reduced) snap() else NavMotion.labelToggle,
        label = "classicLabels",
    )

    Surface(color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .layout { measurable, constraints ->
                    val height = lerp(IconOnlyBarHeight, LabelledBarHeight, labels).roundToPx()
                    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                    layout(placeable.width, height) { placeable.place(0, 0) }
                },
        ) {
            val itemWidth = maxWidth / destinations.size
            val bubbleWidth = (itemWidth - 8.dp).coerceIn(BubbleHeight, BubbleMaxWidth)
            val targetLeft = itemWidth * selectedIndex + (itemWidth - bubbleWidth) / 2

            // Moving forward, the right edge leads and the left edge trails; backward, the reverse.
            // Performance mode: both edges move together, quickly and without overshoot.
            val snappy = isPerformanceMode
            val left by animateDpAsState(
                targetLeft,
                when {
                    reduced -> snap()
                    snappy -> NavMotion.snappyBubble
                    tracker.movingForward -> NavMotion.bubbleTrailing
                    else -> NavMotion.bubbleLeading
                },
                label = "classicBubbleLeft",
            )
            val right by animateDpAsState(
                targetLeft + bubbleWidth,
                when {
                    reduced -> snap()
                    snappy -> NavMotion.snappyBubble
                    tracker.movingForward -> NavMotion.bubbleLeading
                    else -> NavMotion.bubbleTrailing
                },
                label = "classicBubbleRight",
            )
            val bubbleColor = colors.secondaryContainer

            Row(
                Modifier
                    .fillMaxSize()
                    // The bubble is drawn behind the icons; only redraws while it moves.
                    .drawBehind {
                        val top = lerp(IconOnlyBubbleTop, LabelledBubbleTop, labels).toPx()
                        val height = BubbleHeight.toPx()
                        val l = left.toPx()
                        val r = maxOf(right.toPx(), l + height)
                        val start = if (layoutDirection == LayoutDirection.Rtl) size.width - r else l
                        drawRoundRect(
                            color = bubbleColor,
                            topLeft = Offset(start, top),
                            size = Size(r - l, height),
                            cornerRadius = CornerRadius(height / 2),
                        )
                    },
            ) {
                destinations.forEachIndexed { index, destination ->
                    ClassicNavItem(
                        destination = destination,
                        selected = index == selectedIndex,
                        showLabel = showLabels,
                        labels = { labels },
                        onClick = { if (index != currentIndex) onNavigate(destination) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(com.woodimension.app.ui.guide.tourTargetModifier(destination.label)),
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassicNavItem(
    destination: TopLevelDestination,
    selected: Boolean,
    showLabel: Boolean,
    labels: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    val colorSpec = if (reduced) snap() else NavMotion.pillColor
    val iconColor by animateColorAsState(
        if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant, colorSpec, label = "classicIcon",
    )
    val labelColor by animateColorAsState(
        if (selected) colors.onSurface else colors.onSurfaceVariant, colorSpec, label = "classicLabel",
    )
    // The same gentle icon lift the 0.1.1 bar had.
    val iconScale by animateFloatAsState(if (selected) 1.12f else 1f, WoodMotion.spatial(), label = "classicIconScale")
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed && !reduced) NavMotion.PressScale else 1f,
        if (pressed) NavMotion.pressDown else NavMotion.pressRelease,
        label = "classicPress",
    )
    val labelStyle = MaterialTheme.typography.labelMedium

    Box(
        modifier
            .clickable(
                interactionSource = interaction,
                indication = null, // the sliding bubble is the feedback
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                this.selected = selected
                // Labels hidden: the tab still announces its name.
                if (!showLabel) contentDescription = destination.label
            }
            .graphicsLayer {
                scaleX = press
                scaleY = press
            },
    ) {
        Icon(
            if (selected) destination.selectedIcon else destination.unselectedIcon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, (bubbleTop(labels()) + (BubbleHeight - IconSize) / 2).roundToPx()) }
                .size(IconSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
        // Kept composed while hidden so it can fade and slide out smoothly; hidden from
        // screen readers then (the tab's content description says the name instead).
        BasicText(
            text = destination.label,
            // The selected tab's name is bolder as well as darker, so the selection doesn't
            // depend on colour alone.
            style = labelStyle.copy(
                textAlign = TextAlign.Center,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = { labelColor },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // Long names like "Collection" shrink slightly rather than being cut off.
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = labelStyle.fontSize),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .offset { IntOffset(0, (bubbleTop(labels()) + BubbleHeight + LabelGap).roundToPx()) }
                .graphicsLayer { alpha = labels() }
                .then(if (showLabel) Modifier else Modifier.clearAndSetSemantics { }),
        )
    }
}

/** Bubble top for the current label progress (0 = icons only, 1 = labels). */
private fun bubbleTop(labels: Float): Dp = lerp(IconOnlyBubbleTop, LabelledBubbleTop, labels)
