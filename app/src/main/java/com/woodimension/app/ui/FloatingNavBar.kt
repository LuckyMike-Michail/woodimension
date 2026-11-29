package com.woodimension.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import com.woodimension.app.designsystem.theme.LocalButtonBorder
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.NavMotion
import com.woodimension.app.designsystem.theme.isPerformanceMode
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.ui.navigation.isTopLevel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// ---- Bottom pill ---------------------------------------------------------------------------

/** Height of the bottom floating pill. */
private val BottomPillHeight = 64.dp

/**
 * Selected capsule height. Unselected tabs are a circle of this size around their icon.
 * 48dp, so every tab meets the minimum touch target size for accessibility.
 */
private val CapsuleSize = 48.dp

/** Space after the label inside the selected capsule. */
private val CapsuleEndPadding = 16.dp

/** With labels off, the selected capsule is this much wider than the circle. */
private val IconOnlyCapsuleExtra = 16.dp

// No gap: the 48dp circles already leave clear space around each 24dp icon.
private val PillItemGap = 0.dp
private val PillInnerPadding = 8.dp
private val PillMaxWidth = 560.dp

/** Height of the bottom floating pill (the same with or without labels). */
@Suppress("UNUSED_PARAMETER")
internal fun floatingPillHeight(showLabels: Boolean): Dp = BottomPillHeight

/** Bottom margin between the pill and the system navigation area. */
internal val FloatingPillMargin: Dp = 12.dp

/** Remembers which tab was selected last and which way the selection is travelling. */
private class SelectionTracker(var lastIndex: Int) {
    var movingForward = true
}

/**
 * The bottom navigation as a rounded pill floating above the screen edge.
 *
 * Unselected tabs are just an icon. The selected tab is a lighter capsule holding the icon and
 * its name. On a tab change nothing slides across: the old capsule squashes into a thin sliver
 * and fades where it is, while the new one grows out of a circle around the tapped icon,
 * overshooting its width a little before it settles. Its name is revealed by the widening
 * capsule ("Stu" → "Stud" → "Studio"). The pill itself springs to the new width, carrying the
 * other icons smoothly along. With labels off, the capsule just widens a little around the icon.
 */
@Composable
internal fun FloatingNavigationBar(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
    showLabels: Boolean = true,
) {
    val destinations = TopLevelDestination.entries
    val tracker = remember { SelectionTracker(0) }
    val currentIndex = destinations.indexOfFirst { currentDestination.isTopLevel(it) }
    // While the pill slides away on a deeper screen, keep the last tab selected.
    if (currentIndex >= 0 && currentIndex != tracker.lastIndex) tracker.lastIndex = currentIndex
    val selectedIndex = tracker.lastIndex

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            // In landscape the camera cutout sits at a side edge; keep the pill clear of it.
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(start = 12.dp, end = 12.dp, bottom = FloatingPillMargin),
        contentAlignment = Alignment.Center,
    ) {
        // Bold, so the selected tab's name reads clearly in the capsule.
        val labelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        // Room left for the selected name once every circle, gap and padding fits on screen.
        val fixed = CapsuleSize * destinations.size + PillItemGap * (destinations.size - 1) +
            PillInnerPadding * 2 + CapsuleEndPadding
        val labelRoom = (minOf(maxWidth, PillMaxWidth) - fixed).coerceAtLeast(0.dp)
        // Width of each tab's name in the capsule (measured even with labels off, so turning
        // them back on can grow the capsule smoothly).
        val labelWidths: List<Dp> = remember(labelStyle, density, labelRoom, measurer) {
            destinations.map { destination ->
                val measured = measurer.measure(destination.label, labelStyle, maxLines = 1, softWrap = false)
                with(density) { measured.size.width.toDp() }.coerceAtMost(labelRoom)
            }
        }
        // 1 = names showing in the capsule, 0 = icons only; animates when the setting changes.
        val reduced = LocalReducedMotion.current
        val labels by animateFloatAsState(
            if (showLabels) 1f else 0f,
            if (reduced) snap() else NavMotion.labelToggle,
            label = "pillLabels",
        )

        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
            border = LocalButtonBorder.current,
            modifier = Modifier.height(BottomPillHeight),
        ) {
            Row(
                Modifier
                    .fillMaxHeight()
                    .padding(horizontal = PillInnerPadding),
                horizontalArrangement = Arrangement.spacedBy(PillItemGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEachIndexed { index, destination ->
                    PillTab(
                        destination = destination,
                        selected = index == selectedIndex,
                        showLabel = showLabels,
                        labels = { labels },
                        labelWidth = labelWidths[index],
                        labelStyle = labelStyle,
                        onClick = { if (index != currentIndex) onNavigate(destination) },
                    )
                }
            }
        }
    }
}

/**
 * One tab of the bottom pill. All the per-frame values are read in layout (width) or in
 * graphics layers (squash, fade, press), so the animation never recomposes the tab.
 */
@Composable
private fun PillTab(
    destination: TopLevelDestination,
    selected: Boolean,
    showLabel: Boolean,
    /** 1 = names showing, 0 = icons only (animated). */
    labels: () -> Float,
    labelWidth: Dp,
    labelStyle: TextStyle,
    onClick: () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val colors = MaterialTheme.colorScheme
    val target = if (selected) 1f else 0f
    // Performance mode: quicker, without the springy overshoot.
    val barSpring = if (isPerformanceMode) NavMotion.snappyBar else NavMotion.pill

    // 0 = a circle around the icon, 1 = the full capsule. Springs past 1 as it opens.
    val expand = remember { Animatable(target) }
    val capsuleAlpha = remember { Animatable(target) }
    val capsuleSquash = remember { Animatable(1f) }
    LaunchedEffect(selected, reduced) {
        if (reduced) {
            // Plain crossfade: the capsule fades in or out at its final size.
            expand.snapTo(target)
            capsuleSquash.snapTo(1f)
            capsuleAlpha.animateTo(target, NavMotion.reducedFade)
            return@LaunchedEffect
        }
        // Each animateTo continues from the current value and speed, so quick taps redirect
        // the motion smoothly instead of snapping or queueing.
        if (selected) {
            launch { expand.animateTo(1f, barSpring) }
            launch { capsuleSquash.animateTo(1f, barSpring) }
            launch { capsuleAlpha.animateTo(1f, NavMotion.pillFade) }
        } else {
            launch { expand.animateTo(0f, barSpring) }
            coroutineScope {
                launch { capsuleSquash.animateTo(NavMotion.PillSquashScale, NavMotion.pillSquash) }
                launch { capsuleAlpha.animateTo(0f, NavMotion.pillFade) }
            }
            // Invisible now: reset so it grows from a full circle next time.
            capsuleSquash.snapTo(1f)
        }
    }

    val colorSpec = if (reduced) snap() else NavMotion.pillColor
    val iconColor by animateColorAsState(
        if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant, colorSpec, label = "pillIcon",
    )
    val labelColor by animateColorAsState(
        if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant, colorSpec, label = "pillLabel",
    )

    // A small press-down, released with a bounce.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed && !reduced) NavMotion.PressScale else 1f,
        if (pressed) NavMotion.pressDown else NavMotion.pressRelease,
        label = "pillPress",
    )
    val capsuleColor = colors.secondaryContainer

    Layout(
        content = {
            // The capsule behind the icon (and name).
            Box(
                Modifier
                    .graphicsLayer {
                        scaleX = capsuleSquash.value
                        alpha = capsuleAlpha.value
                    }
                    .background(capsuleColor, CircleShape),
            )
            // Icon and name at full width; the tab's width clips the name as the capsule grows.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(CapsuleSize), contentAlignment = Alignment.Center) {
                    Icon(
                        if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                // Kept composed with labels off so it can fade and collapse smoothly; hidden
                // from screen readers then (the tab's content description has the name).
                BasicText(
                    text = destination.label,
                    style = labelStyle,
                    color = { labelColor },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // Long names like "Collection" shrink a little on narrow phones or big text.
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = labelStyle.fontSize),
                    modifier = Modifier
                        .width(labelWidth)
                        .graphicsLayer { alpha = labels() }
                        .then(if (showLabel) Modifier else Modifier.clearAndSetSemantics { }),
                )
            }
        },
        modifier = Modifier
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null, // the capsule is the feedback
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                this.selected = selected
                // With labels hidden, screen readers still announce the tab's name.
                if (!showLabel) contentDescription = destination.label
            },
    ) { measurables, _ ->
        val height = CapsuleSize.roundToPx()
        // Capsule extra width blends between icons-only and with-name as the setting animates.
        val extraWidth = lerp(IconOnlyCapsuleExtra, labelWidth + CapsuleEndPadding, labels())
        // Never narrower than the circle, even while the closing spring undershoots.
        val width = (CapsuleSize + extraWidth * expand.value.coerceAtLeast(0f)).roundToPx()
        val capsule = measurables[0].measure(Constraints.fixed(width, height))
        val content = measurables[1].measure(Constraints(maxHeight = height))
        layout(width, height) {
            capsule.place(0, 0)
            content.place(0, (height - content.height) / 2)
        }
    }
}

// ---- Landscape side pill -------------------------------------------------------------------

/**
 * Sizes for the side pill with and without labels under the icons. Without labels the bubble
 * is taller, so the selected tab reads as a bold filled shape around its icon.
 */
private class SidePillMetrics(
    val bubbleHeight: Dp,
    /** Width of the bubble: wider with labels, so the name fits inside it. */
    val bubbleWidth: Dp,
    /** Height of each item in the side pill. */
    val sideItemHeight: Dp,
    /** Gap above the bubble inside a side-pill item. */
    val sideItemTop: Dp,
)

// With labels the bubble holds the icon and the name together.
private val LabelledMetrics = SidePillMetrics(bubbleHeight = 54.dp, bubbleWidth = 68.dp, sideItemHeight = 60.dp, sideItemTop = 3.dp)
private val IconOnlyMetrics = SidePillMetrics(bubbleHeight = 40.dp, bubbleWidth = 56.dp, sideItemHeight = 52.dp, sideItemTop = 6.dp)

private fun sideMetrics(showLabels: Boolean) = if (showLabels) LabelledMetrics else IconOnlyMetrics

/** Width of the vertical (landscape side) pill. */
internal val SidePillWidth: Dp = 76.dp

/** Gap between the left screen edge and the side pill. */
internal val SidePillMargin: Dp = 12.dp

/** Space the side pill takes from the left of the screen, including a small gap after it. */
internal val SidePillSpace: Dp get() = SidePillMargin + SidePillWidth + 8.dp

private val SidePillPadding = 6.dp

/**
 * The floating pill standing upright beside the camera cutout, for phones in landscape
 * ([onRight] picks the edge). Its bubble flows up and down between tabs: the leading edge
 * springs ahead and the trailing edge follows, then it settles with a slight bounce.
 */
@Composable
internal fun FloatingSideNavigationBar(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
    onRight: Boolean = false,
    showLabels: Boolean = true,
) {
    val m = sideMetrics(showLabels)
    val destinations = TopLevelDestination.entries
    val tracker = remember { SelectionTracker(0) }
    val currentIndex = destinations.indexOfFirst { currentDestination.isTopLevel(it) }
    if (currentIndex >= 0 && currentIndex != tracker.lastIndex) {
        tracker.movingForward = currentIndex > tracker.lastIndex // here: moving down
        tracker.lastIndex = currentIndex
    }
    val selectedIndex = tracker.lastIndex

    Box(
        Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            // Sits just inside the camera cutout, with a small gap.
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(
                start = if (onRight) 0.dp else SidePillMargin,
                end = if (onRight) SidePillMargin else 0.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
        contentAlignment = if (onRight) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
            border = LocalButtonBorder.current,
            modifier = Modifier.width(SidePillWidth),
        ) {
            Box(Modifier.padding(vertical = SidePillPadding)) {
                val targetTop = m.sideItemHeight * selectedIndex + m.sideItemTop
                val reduced = LocalReducedMotion.current
                val snappy = isPerformanceMode
                val leading = if (snappy) NavMotion.snappyBubble else NavMotion.bubbleLeading
                val trailing = if (snappy) NavMotion.snappyBubble else NavMotion.bubbleTrailing
                val top by animateDpAsState(
                    targetTop,
                    when {
                        reduced -> snap()
                        tracker.movingForward -> trailing
                        else -> leading
                    },
                    label = "sideBubbleTop",
                )
                val bottom by animateDpAsState(
                    targetTop + m.bubbleHeight,
                    when {
                        reduced -> snap()
                        tracker.movingForward -> leading
                        else -> trailing
                    },
                    label = "sideBubbleBottom",
                )

                Box(
                    Modifier
                        // Lambda form: the moving bubble is re-placed each frame, not recomposed.
                        .offset { IntOffset(((SidePillWidth - m.bubbleWidth) / 2).roundToPx(), top.roundToPx()) }
                        .width(m.bubbleWidth)
                        .height((bottom - top).coerceAtLeast(m.bubbleHeight))
                        .clip(RoundedCornerShape(percent = 50))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                )

                Column {
                    destinations.forEachIndexed { index, destination ->
                        SidePillItem(
                            destination = destination,
                            selected = index == selectedIndex,
                            onClick = { if (index != currentIndex) onNavigate(destination) },
                            showLabel = showLabels,
                            topPadding = m.sideItemTop,
                            bubbleHeight = m.bubbleHeight,
                            bubbleWidth = m.bubbleWidth,
                            modifier = Modifier.width(SidePillWidth).height(m.sideItemHeight),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidePillItem(
    destination: TopLevelDestination,
    selected: Boolean,
    onClick: () -> Unit,
    showLabel: Boolean,
    topPadding: Dp,
    bubbleHeight: Dp,
    bubbleWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    val colorSpec = if (reduced) snap() else NavMotion.pillColor
    val iconColor by animateColorAsState(if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant, colorSpec, label = "pillIcon")
    // The selected name sits inside the bubble, so it takes the bubble's text colour.
    val labelColor by animateColorAsState(if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant, colorSpec, label = "pillLabel")
    val scale by animateFloatAsState(
        if (selected) 1.12f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pillIconScale",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed && !reduced) NavMotion.PressScale else 1f,
        if (pressed) NavMotion.pressDown else NavMotion.pressRelease,
        label = "sidePillPress",
    )
    val labelStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)

    Column(
        modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .clickable(
                interactionSource = interaction,
                indication = null, // the moving bubble is the feedback
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                this.selected = selected
                // With labels hidden, screen readers still announce the tab's name.
                if (!showLabel) contentDescription = destination.label
            }
            .padding(top = topPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The icon and its name, centred in the space the bubble covers.
        Column(
            Modifier.height(bubbleHeight).width(bubbleWidth),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                if (selected) destination.selectedIcon else destination.unselectedIcon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            )
            if (showLabel) {
                Spacer(Modifier.height(3.dp))
                // Shrinks slightly if needed so long labels like "Collection" fit whole inside the bubble.
                BasicText(
                    text = destination.label,
                    style = labelStyle.copy(color = labelColor, textAlign = TextAlign.Center),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = labelStyle.fontSize),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp),
                )
            }
        }
    }
}
