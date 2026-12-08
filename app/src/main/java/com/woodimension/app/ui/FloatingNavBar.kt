package com.woodimension.app.ui

import com.woodimension.app.ui.guide.tourTarget
import com.woodimension.app.designsystem.component.PillShapes
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.data.model.PillAnimation
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.Canvas
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.woodimension.app.designsystem.theme.LocalPillAnimation
import com.woodimension.app.designsystem.theme.NavMotion
import com.woodimension.app.designsystem.theme.PillMotion
import com.woodimension.app.designsystem.theme.isPerformanceMode
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.ui.navigation.isTopLevel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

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

/** Hop: how high the capsule jumps above the bar. */
private val HopLift = 30.dp

/** Side pill: corner size of the selected capsule, and room for the name under the icon. */
private val StackedCapsuleRadius = 24.dp
private val StackedLabelExtra = 20.dp
private val StackedLabelPadding = 7.dp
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
    FloatingNavigationBar(
        currentIndex = TopLevelDestination.entries.indexOfFirst { currentDestination.isTopLevel(it) },
        onNavigate = onNavigate,
        showLabels = showLabels,
    )
}

/**
 * The pill for a given selected tab (-1 for none). [preview] draws it as a sample inside a settings
 * screen: no system-bar padding or screen-edge margin.
 */
@Composable
internal fun FloatingNavigationBar(
    currentIndex: Int,
    onNavigate: (TopLevelDestination) -> Unit,
    showLabels: Boolean = true,
    preview: Boolean = false,
    /** The tabs to show: all of them, except in a settings sample, which is narrower. */
    destinations: List<TopLevelDestination> = TopLevelDestination.entries,
) {
    val tracker = remember { SelectionTracker(0) }
    // While the pill slides away on a deeper screen, keep the last tab selected.
    if (currentIndex >= 0 && currentIndex != tracker.lastIndex) tracker.lastIndex = currentIndex
    val selectedIndex = tracker.lastIndex

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .then(if (preview) Modifier else Modifier.navigationBarsPadding())
            // In landscape the camera cutout sits at a side edge; keep the pill clear of it.
            .then(if (preview) Modifier else Modifier.windowInsetsPadding(rememberDisplayCutout().only(WindowInsetsSides.Horizontal)))
            .padding(start = 12.dp, end = 12.dp, bottom = if (preview) 0.dp else FloatingPillMargin),
        contentAlignment = Alignment.Center,
    ) {
        // Bold, so the selected tab's name reads clearly in the capsule.
        val labelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black)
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
                (with(density) { measured.size.width.toDp() } * NavMotion.SelectedLabelScale).coerceAtMost(labelRoom)
            }
        }
        // 1 = names showing in the capsule, 0 = icons only; animates when the setting changes.
        val reduced = LocalReducedMotion.current
        val labels by animateFloatAsState(
            if (showLabels) 1f else 0f,
            if (reduced) snap() else NavMotion.labelToggle,
            label = "pillLabels",
        )

        // Liquid, Hop and Magnet move one capsule between the tabs (ui/PillTravel.kt).
        val traveller = LocalPillAnimation.current.takeIf {
            !reduced && !isPerformanceMode && (it == PillAnimation.Liquid || it == PillAnimation.Hop || it == PillAnimation.Magnet)
        }
        val travel = remember(destinations.size) { PillTravel(destinations.size) }
        travel.noteSelection(selectedIndex, traveller)
        val capsulePx = with(density) { CapsuleSize.toPx() }
        travel.capsule = capsulePx
        val liftPx = with(density) { HopLift.toPx() }
        val snapPx = with(density) { CapsuleSize.toPx() * 1.2f }
        val iconPx = with(density) { 24.dp.toPx() }
        val capsuleColour = MaterialTheme.colorScheme.secondaryContainer
        val iconColour = MaterialTheme.colorScheme.onSecondaryContainer
        val painters = destinations.map { rememberVectorPainter(it.selectedIcon) }
        val haptics = rememberWoodHaptics()
        val scope = rememberCoroutineScope()
        val latestIndex by rememberUpdatedState(currentIndex)
        val latestNavigate by rememberUpdatedState(onNavigate)
        LaunchedEffect(selectedIndex, traveller) {
            val from = travel.fromIndex
            if (traveller == null || from < 0 || from == selectedIndex) return@LaunchedEffect
            when (traveller) {
                PillAnimation.Liquid -> runLiquid(travel, selectedIndex)
                PillAnimation.Hop -> runHop(travel, selectedIndex, capsulePx, liftPx)
                else -> if (travel.arrivedBySwipe) {
                    travel.arrivedBySwipe = false
                } else {
                    val fromX = travel.centreX(from, travel.inner) ?: return@LaunchedEffect
                    val toX = travel.centreX(selectedIndex, travel.inner) ?: return@LaunchedEffect
                    // Flicked towards the new tab: friction slows it, the magnet pulls it in.
                    runMagnet(travel, fromX, (toX - fromX) * 4.2f, null, selectedIndex, snapPx) { haptics.tick() }
                }
            }
        }

        Box(Modifier.onGloballyPositioned { travel.outer = it.positionInWindow() }) {
        Surface(
            shape = RoundedCornerShape(percent = 50),
            // Raised above the page: a deeper tone than the page and a soft, wide shadow.
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            tonalElevation = 6.dp,
            shadowElevation = 14.dp,
            border = LocalButtonBorder.current,
            modifier = Modifier.height(BottomPillHeight),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .onGloballyPositioned { travel.inner = it.positionInWindow() }
                    .then(
                        if (traveller != PillAnimation.Magnet) Modifier else Modifier.pointerInput(Unit) {
                            // Magnet: swipe along the bar to flick the capsule into a tab.
                            val tracker = VelocityTracker()
                            detectHorizontalDragGestures(
                                onDragStart = { at ->
                                    tracker.resetTracking()
                                    travel.dragging = true
                                    travel.puckX = at.x
                                    travel.puckAlpha = 1f
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    travel.puckX = change.position.x
                                },
                                onDragCancel = { travel.dragging = false; travel.puckAlpha = 0f },
                                onDragEnd = {
                                    travel.dragging = false
                                    val velocity = tracker.calculateVelocity().x
                                    scope.launch {
                                        val chosen = runMagnet(
                                            travel, travel.puckX, velocity, { travel.nearest(travel.puckX) },
                                            travel.nearest(travel.puckX), snapPx,
                                        ) { haptics.tick() }
                                        if (chosen != latestIndex) {
                                            travel.arrivedBySwipe = true
                                            latestNavigate(destinations[chosen])
                                        }
                                    }
                                },
                            )
                        },
                    ),
            ) {
                if (traveller == PillAnimation.Liquid || traveller == PillAnimation.Magnet) {
                    Canvas(Modifier.matchParentSize()) {
                        if (traveller == PillAnimation.Liquid) {
                            drawLiquid(travel, selectedIndex, capsulePx, capsuleColour)
                        } else {
                            travel.version
                            val cy = travel.rectIn(selectedIndex, travel.inner)?.center?.y ?: (size.height / 2f)
                            drawPuck(travel, capsulePx, cy, capsuleColour)
                        }
                    }
                }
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
                        drawCapsule = traveller != PillAnimation.Liquid,
                        growDelayMs = if (index == selectedIndex) travel.arriveMs else 0L,
                        onPlaced = { coordinates ->
                            travel.tabs[index] = coordinates.boundsInWindow()
                            travel.version++
                        },
                        iconScale = {
                            when (traveller) {
                                // Hop: the ball carries the new icon; icons it flies over duck under it.
                                PillAnimation.Hop -> if (travel.flying <= 0f) 1f else if (index == selectedIndex) 0f else {
                                    val cx = travel.centreX(index, travel.outer) ?: 0f
                                    1f - 0.3f * (1f - abs(travel.ballX - cx) / capsulePx).coerceIn(0f, 1f)
                                }
                                else -> 1f
                            }
                        },
                        iconShift = {
                            // Magnet: icons near your finger lean towards it.
                            if (traveller != PillAnimation.Magnet || !travel.dragging) 0f else {
                                val cx = travel.centreX(index, travel.inner) ?: 0f
                                val gap = travel.puckX - cx
                                val near = (1f - abs(gap) / (capsulePx * 1.5f)).coerceIn(0f, 1f)
                                gap.coerceIn(-capsulePx, capsulePx) * 0.14f * near
                            }
                        },
                    )
                }
            }
            }
        }
            if (traveller == PillAnimation.Hop) {
                Canvas(Modifier.matchParentSize()) {
                    drawHop(travel, capsulePx, capsuleColour, painters.getOrNull(travel.ballIcon), iconPx, iconColour)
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
    /** Side pill: the name sits under the icon, and the capsule grows taller instead of wider. */
    stacked: Boolean = false,
    /** False when a travelling capsule (Liquid) stands in for the tab's own. */
    drawCapsule: Boolean = true,
    /** How long the capsule waits before growing (a travelling capsule is on its way: Hop, Magnet). */
    growDelayMs: Long = 0L,
    onPlaced: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit = {},
    iconScale: () -> Float = { 1f },
    iconShift: () -> Float = { 0f },
) {
    val reduced = LocalReducedMotion.current
    val colors = MaterialTheme.colorScheme
    val target = if (selected) 1f else 0f
    // Performance mode: quicker, without the springy overshoot.
    val motion = PillMotion.of(LocalPillAnimation.current)
    val barSpring = if (isPerformanceMode) NavMotion.snappyBar else motion.capsule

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
            // A travelling capsule on its way (Hop, Magnet): the tab opens now, so the bar keeps its width, but
            // its own capsule only shows once the traveller arrives.
            launch { expand.animateTo(1f, barSpring) }
            launch { capsuleSquash.animateTo(1f, barSpring) }
            if (growDelayMs > 0L) { capsuleAlpha.snapTo(0f); kotlinx.coroutines.delay(growDelayMs) }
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
        if (selected) colors.onSecondary else colors.onSurfaceVariant, colorSpec, label = "pillIcon",
    )
    // Behind the selected icon: one of Material 3 Expressive's 35 shapes, a new one each time the tab is chosen.
    // It pops in with a little turn, and fades as the tab is left.
    val iconShape = remember(selected) { PillShapes.next() }
    val shapeIn = remember { Animatable(target) }
    LaunchedEffect(selected, reduced) {
        if (reduced) { shapeIn.animateTo(target, NavMotion.reducedFade); return@LaunchedEffect }
        if (selected) {
            shapeIn.snapTo(0f)
            shapeIn.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 420f))
        } else {
            shapeIn.animateTo(0f, spring(dampingRatio = 1f, stiffness = 900f))
        }
    }
    val labelColor by animateColorAsState(
        if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant, colorSpec, label = "pillLabel",
    )

    // A small press-down, released with a bounce.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressSpec = if (pressed) NavMotion.pressDown else if (isPerformanceMode) NavMotion.pressRelease else motion.release
    val pressX by animateFloatAsState(if (pressed && !reduced) motion.pressScaleX else 1f, pressSpec, label = "pillPressX")
    val pressY by animateFloatAsState(if (pressed && !reduced) motion.pressScaleY else 1f, pressSpec, label = "pillPressY")
    // The selected name grows a little (bolder-looking on any font); the icon pops in.
    val labelScale by animateFloatAsState(
        if (selected && !reduced) NavMotion.SelectedLabelScale else 1f,
        if (isPerformanceMode) NavMotion.snappyBar else motion.label,
        label = "pillLabelScale",
    )
    val iconPop = remember { Animatable(1f) }
    var firstComposition by remember { mutableStateOf(true) }
    val iconPopSpec: androidx.compose.animation.core.SpringSpec<Float> = if (isPerformanceMode) NavMotion.snappyBar else motion.iconPop
    LaunchedEffect(selected, reduced) {
        if (firstComposition) { firstComposition = false; return@LaunchedEffect }
        if (selected && !reduced && motion.iconPopFrom < 1f) {
            iconPop.snapTo(motion.iconPopFrom)
            iconPop.animateTo(1f, iconPopSpec)
        } else iconPop.snapTo(1f)
    }
    val capsuleColor = colors.secondaryContainer
    // A full circle/stadium for the bottom pill; rounded (not a stadium) when stacked, so the name
    // under the icon isn't cut off by the capsule's curved ends.
    val shape = if (stacked) RoundedCornerShape(StackedCapsuleRadius) else CircleShape

    // Kept composed with labels off so it can fade and collapse smoothly; hidden from screen
    // readers then (the tab's content description has the name).
    val nameText: @Composable (Modifier) -> Unit = { modifier ->
        BasicText(
            text = destination.label,
            style = labelStyle.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            color = { labelColor },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // Long names like "Collection" shrink a little on narrow phones or big text.
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = labelStyle.fontSize),
            modifier = modifier
                .graphicsLayer {
                    alpha = labels()
                    scaleX = labelScale
                    scaleY = labelScale
                }
                .then(if (showLabel) Modifier else Modifier.clearAndSetSemantics { }),
        )
    }
    val iconBox: @Composable () -> Unit = {
        Box(Modifier.size(CapsuleSize), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    // Smaller than the tab's capsule, so every shape (even the pointy ones) has room inside it.
                    .size(32.dp)
                    .graphicsLayer {
                        val p = shapeIn.value
                        alpha = p.coerceIn(0f, 1f)
                        if (!reduced) {
                            scaleX = 0.4f + 0.6f * p
                            scaleY = 0.4f + 0.6f * p
                            rotationZ = -40f * (1f - p)
                        }
                    }
                    .background(colors.secondary, iconShape),
            )
            Icon(
                // Filled icons on every tab, so the pill reads bold.
                destination.selectedIcon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        // The selected icon shrinks a little with its shape; the other tabs keep their size.
                        val onShape = 1f - 0.18f * shapeIn.value.coerceIn(0f, 1f)
                        scaleX = iconPop.value * iconScale() * onShape
                        scaleY = iconPop.value * iconScale() * onShape
                        translationX = iconShift()
                    },
            )
        }
    }

    Layout(
        content = {
            // The capsule behind the icon (and name).
            Box(
                Modifier
                    .graphicsLayer {
                        // Squashes along the direction it grows in, and gets thinner across while it
                        // moves fast, so it stretches like jelly as it opens and closes.
                        val stretch = if (motion.stretchPerSpeed == 0f) 1f
                            else 1f - (abs(expand.velocity) * motion.stretchPerSpeed).coerceAtMost(motion.stretchMax)
                        if (stacked) { scaleY = capsuleSquash.value; scaleX = stretch } else { scaleX = capsuleSquash.value; scaleY = stretch }
                        alpha = if (drawCapsule) capsuleAlpha.value else 0f
                    }
                    .background(capsuleColor, shape),
            )
            if (stacked) {
                // Icon with the name under it; the tab's size clips the name as the capsule grows.
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    iconBox()
                    nameText(Modifier.width(labelWidth))
                }
            } else {
                // Icon and name at full width; the tab's width clips the name as the capsule grows.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    iconBox()
                    nameText(Modifier.width(labelWidth))
                }
            }
        },
        modifier = Modifier
            .onGloballyPositioned(onPlaced)
            .tourTarget(com.woodimension.app.ui.guide.AppTour.Targets.tab(destination.label))
            .graphicsLayer {
                scaleX = pressX
                scaleY = pressY
            }
            .clip(shape)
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
        if (stacked) {
            // Wider than the circle to hold the name, and taller to fit it under the icon.
            val grow = expand.value.coerceAtLeast(0f)
            val width = (CapsuleSize + (labelWidth + StackedLabelPadding * 2 - CapsuleSize) * labels() * grow).roundToPx()
            val height = (CapsuleSize + lerp(IconOnlyCapsuleExtra, StackedLabelExtra, labels()) * grow).roundToPx()
            val capsule = measurables[0].measure(Constraints.fixed(width, height))
            val content = measurables[1].measure(Constraints())
            layout(width, height) {
                capsule.placeRelative(0, 0)
                content.placeRelative((width - content.width) / 2, 0)
            }
        } else {
        val height = CapsuleSize.roundToPx()
        // Capsule extra width blends between icons-only and with-name as the setting animates.
        val extraWidth = lerp(IconOnlyCapsuleExtra, labelWidth + CapsuleEndPadding, labels())
        // Never narrower than the circle, even while the closing spring undershoots.
        val width = (CapsuleSize + extraWidth * expand.value.coerceAtLeast(0f)).roundToPx()
        val capsule = measurables[0].measure(Constraints.fixed(width, height))
        val content = measurables[1].measure(Constraints(maxHeight = height))
        layout(width, height) {
            capsule.placeRelative(0, 0)
            content.placeRelative(0, (height - content.height) / 2)
        }
        }
    }
}

// ---- Landscape side pill -------------------------------------------------------------------

/** Gap between the screen edge and the side pill. */
internal val SidePillMargin: Dp = 12.dp

/** Space kept clear beside the pill, between it and the screens. */
private val SidePillGap = 8.dp

/**
 * The side pill is the bottom pill stood upright: the same tabs, capsule, spring, squash and
 * colours, with the selected tab's name under its icon, so the pill stays narrow. Icons are
 * centred, and the capsule grows taller to hold the name. The pill keeps one width as you move
 * between tabs (wide enough for the longest name).
 *
 * [onWidthChanged] tells the app how much room to keep beside it (the pill's width).
 */
@Composable
internal fun FloatingSideNavigationBar(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
    onRight: Boolean = false,
    showLabels: Boolean = true,
    onWidthChanged: (Dp) -> Unit = {},
) {
    val destinations = TopLevelDestination.entries
    val tracker = remember { SelectionTracker(0) }
    val currentIndex = destinations.indexOfFirst { currentDestination.isTopLevel(it) }
    if (currentIndex >= 0 && currentIndex != tracker.lastIndex) tracker.lastIndex = currentIndex
    val selectedIndex = tracker.lastIndex

    val labelStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // Each name's width (measured even with labels off, so turning them back on can grow the capsule smoothly).
    val labelWidths: List<Dp> = remember(labelStyle, density, measurer) {
        destinations.map { destination ->
            with(density) { measurer.measure(destination.label, labelStyle, maxLines = 1, softWrap = false).size.width.toDp() } * NavMotion.SelectedLabelScale
        }
    }
    val reduced = LocalReducedMotion.current
    val labels by animateFloatAsState(
        if (showLabels) 1f else 0f,
        if (reduced) snap() else NavMotion.labelToggle,
        label = "sidePillLabels",
    )
    // Every capsule is as wide as the longest name needs, so the pill keeps one width. Without
    // labels the capsules are just circles, and the pill narrows to fit them.
    val capsuleWidth = CapsuleSize + (labelWidths.max() + StackedLabelPadding * 2 - CapsuleSize).coerceAtLeast(0.dp) * labels
    val pillWidth = capsuleWidth + PillInnerPadding * 2
    LaunchedEffect(pillWidth) { onWidthChanged(pillWidth) }

    Box(
        Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            // Sits just inside the camera cutout, with a small gap.
            .windowInsetsPadding(rememberDisplayCutout().only(WindowInsetsSides.Horizontal))
            .padding(
                start = if (onRight) 0.dp else SidePillMargin,
                end = if (onRight) SidePillMargin else 0.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
        contentAlignment = if (onRight) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            // The same corner size as the bottom pill (half its height), not a full stadium.
            shape = RoundedCornerShape(CapsuleSize / 2 + PillInnerPadding),
            // Raised above the page: a deeper tone than the page and a soft, wide shadow.
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            tonalElevation = 6.dp,
            shadowElevation = 14.dp,
            border = LocalButtonBorder.current,
        ) {
            run {
                Column(
                    Modifier.width(pillWidth).padding(PillInnerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PillItemGap),
                ) {
                    destinations.forEachIndexed { index, destination ->
                        PillTab(
                            destination = destination,
                            selected = index == selectedIndex,
                            showLabel = showLabels,
                            labels = { labels },
                            labelWidth = labelWidths.max(),
                            labelStyle = labelStyle,
                            onClick = { if (index != currentIndex) onNavigate(destination) },
                            stacked = true,
                        )
                    }
                }
            }
        }
    }
}

/** Room the screens leave beside the side pill: its margin, width and a small gap. */
internal fun sidePillSpace(pillWidth: Dp): Dp = SidePillMargin + pillWidth + SidePillGap
