package com.woodimension.studio.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlin.math.sqrt
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.roundToInt
import kotlin.math.min
import kotlin.math.abs
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.Animatable
import com.woodimension.studio.ui.theme.LocalAnimationStrength
import com.woodimension.studio.ui.theme.AnimationStrength
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.woodimension.studio.ui.theme.LocalReducedMotion

// Studio's look, taken from the customer app: organic badges, wood-grain banners, bright colour tiles,
// a floating navigation pill and springy presses. Everything is drawn from the theme's colours.

/** A softly organic shape (cookie, flower, clover...) holding an icon, like the badges in the customer app. */
@Composable
fun OrganicBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    polygon: androidx.graphics.shapes.RoundedPolygon = OrganicShapes.Cookie,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val shape = remember(polygon) { OrganicShape(polygon) }
    Box(modifier.size(size).clip(shape).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.5f))
    }
}

/** The badge shapes cycled through so neighbouring items don't all look the same. */
val BadgeShapes by lazy { listOf(OrganicShapes.Cookie, OrganicShapes.Flower, OrganicShapes.Clover8Leaf, OrganicShapes.Sunny, OrganicShapes.Hexagon, OrganicShapes.Burst) }

/**
 * A title that never breaks inside a word: with large system text a long word ("Woodimension") can be wider than the
 * space, and Android would split it. Here the size steps down only as far as needed for the longest word to fit.
 */
@Composable
fun WholeWordsTitle(text: String, style: androidx.compose.ui.text.TextStyle, color: Color) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val available = constraints.maxWidth
        val longest = text.split(' ').maxByOrNull { it.length } ?: text
        val fitted = remember(text, style, available) {
            var s = style
            while (s.fontSize.value > 14f && measurer.measure(longest, s, softWrap = false).size.width > available) {
                s = s.copy(fontSize = s.fontSize * 0.92f, lineHeight = if (s.lineHeight.isSpecified) s.lineHeight * 0.92f else s.lineHeight)
            }
            s
        }
        Text(text, style = fitted, color = color, modifier = Modifier.semantics { heading() })
    }
}

/** Banner with wood grain and a brand badge, for the top of a screen. */
@Composable
fun WoodBanner(title: String, subtitle: String, modifier: Modifier = Modifier, seed: Int = 7) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)
            .woodGrain(colors.primaryContainer, colors.onPrimaryContainer, seed)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // The same spinning W mark as the Woodimension app's Home, in a different shape each time the screen opens.
        BrandMark(size = 64.dp, polygon = rememberFreshShape("banner-$seed", OrganicShapes.Spinnable))
        Column(Modifier.weight(1f)) {
            WholeWordsTitle(title, MaterialTheme.typography.headlineMedium, colors.onPrimaryContainer)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer.copy(alpha = 0.85f))
        }
    }
}

/** A bright tile with a badge, a big number and a label (the customer app's StatTile, with Studio's colours). */
@Composable
fun ColorTile(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    badgeShape: androidx.graphics.shapes.RoundedPolygon = OrganicShapes.Flower,
    onClick: (() -> Unit)? = null,
) {
    val body: @Composable () -> Unit = {
        Column(Modifier.padding(20.dp).semantics(mergeDescendants = true) { contentDescription = "$label: $value" }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OrganicBadge(icon, size = 44.dp, polygon = badgeShape, container = content.copy(alpha = 0.14f), content = content)
            Text(value, style = MaterialTheme.typography.displaySmall)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content, border = com.woodimension.studio.ui.theme.LocalButtonBorder.current, content = body)
    } else {
        Surface(modifier = modifier, shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content, border = com.woodimension.studio.ui.theme.LocalButtonBorder.current, content = body)
    }
}

/** A section heading, like the customer app's: heavy, with room above. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.titleLarge,
        modifier = modifier.padding(start = 4.dp, top = 12.dp).semantics { heading() },
    )
}

/** One destination in the floating pill. */
data class PillItem(val label: String, val icon: ImageVector)

/** The Jelly feel, the numbers of the customer app's Jelly pill preset (PillMotion.Jelly). */
private object Jelly {
    const val CapsuleDamping = 0.55f
    const val CapsuleStiffness = 420f
    const val PressX = 0.86f
    const val PressY = 0.93f
    const val ReleaseDamping = 0.36f
    const val ReleaseStiffness = 520f
    const val IconPopFrom = 0.68f
    const val IconPopDamping = 0.36f
    const val IconPopStiffness = 520f
    const val StretchPerSpeed = 0.02f
    const val StretchMax = 0.14f
}

/**
 * The floating navigation pill with Jelly physics, as in the Woodimension app: one coloured capsule springs from tab to
 * tab (stretching thin while it moves fast and overshooting a little), tabs squish when pressed and spring back, and the
 * chosen icon pops. On a phone it lies along the bottom and the chosen tab shows its name for a moment before the name
 * melts away; on a wide screen it stands upright at the side. The Animation strength slider tunes every spring.
 */
@Composable
fun FloatingPill(
    items: List<PillItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val shape = RoundedCornerShape(if (vertical) 36.dp else 40.dp)
    val strength = LocalAnimationStrength.current
    val reduced = LocalReducedMotion.current
    // The chosen tab shows its name for a moment when you arrive, then the name melts away (phone pill).
    val labels = com.woodimension.studio.ui.theme.LocalPillLabels.current
    var labelOn by remember { mutableStateOf(labels != com.woodimension.studio.ui.theme.PillLabels.Never) }
    LaunchedEffect(selectedIndex, labels) {
        when (labels) {
            com.woodimension.studio.ui.theme.PillLabels.Always -> labelOn = true
            com.woodimension.studio.ui.theme.PillLabels.Never -> labelOn = false
            com.woodimension.studio.ui.theme.PillLabels.Brief -> { labelOn = true; delay(1600); labelOn = false }
        }
    }
    val labelSpec: FiniteAnimationSpec<IntSize> = if (reduced) tween(120) else spring(
        dampingRatio = AnimationStrength.damped(strength, Jelly.CapsuleDamping), stiffness = AnimationStrength.stiffer(strength, Jelly.CapsuleStiffness),
    )

    // Where each tab sits along the pill, so the one capsule can glide between them.
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    var capsulePos by remember { mutableFloatStateOf(0f) }
    var capsuleExtent by remember { mutableFloatStateOf(0f) }
    var capsuleSpeed by remember { mutableFloatStateOf(0f) }
    var placed by remember { mutableStateOf(false) }
    val selected by rememberUpdatedState(selectedIndex)
    // The capsule is a spring that chases the chosen tab's CURRENT position and size on every frame. (Restarting an
    // animation each time the tab's size changes, which it does on every frame while its name opens, would freeze it.)
    LaunchedEffect(vertical, reduced, strength) {
        val stiffness = AnimationStrength.stiffer(strength, Jelly.CapsuleStiffness)
        val damping = 2f * AnimationStrength.damped(strength, Jelly.CapsuleDamping) * sqrt(stiffness)
        var v = 0f; var ve = 0f
        var last = 0L
        var calm = 0
        while (true) {
            // Asleep while nothing moves; wakes when the chosen tab's place changes.
            if (calm > 20) { snapshotFlow { bounds[selected] }.first { t -> t != null && (kotlin.math.abs((if (vertical) t.top else t.left) - capsulePos) > 0.5f || kotlin.math.abs((if (vertical) t.height else t.width) - capsuleExtent) > 0.5f) }; calm = 0; last = 0L }
            withFrameNanos { now ->
                val t = bounds[selected] ?: return@withFrameNanos
                val to = if (vertical) t.top else t.left
                val size = if (vertical) t.height else t.width
                if (!placed || reduced) {
                    capsulePos = to; capsuleExtent = size; capsuleSpeed = 0f; v = 0f; ve = 0f; placed = true; calm = 21
                } else {
                    val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.04f)
                    var left = dt
                    while (left > 0f) {
                        val h = minOf(left, 0.008f); left -= h
                        v += (-stiffness * (capsulePos - to) - damping * v) * h; capsulePos += v * h
                        ve += (-stiffness * (capsuleExtent - size) - damping * ve) * h; capsuleExtent += ve * h
                    }
                    capsuleSpeed = v
                    val settled = kotlin.math.abs(capsulePos - to) < 0.5f && kotlin.math.abs(v) < 2f && kotlin.math.abs(capsuleExtent - size) < 0.5f && kotlin.math.abs(ve) < 2f
                    if (settled) { calm++; if (calm > 20) { capsulePos = to; capsuleExtent = size; capsuleSpeed = 0f; v = 0f; ve = 0f } } else calm = 0
                }
                last = now
            }
        }
    }

    Box(modifier) {
        Surface(
            shape = shape, color = colors.surfaceContainerHigh, tonalElevation = 3.dp, border = com.woodimension.studio.ui.theme.LocalButtonBorder.current,
            modifier = Modifier.shadow(10.dp, shape, ambientColor = colors.primary.copy(alpha = 0.25f), spotColor = colors.primary.copy(alpha = 0.25f)),
        ) {
            Box(if (vertical) Modifier.padding(8.dp) else Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                if (placed) {
                    val extentDp = with(density) { capsuleExtent.coerceAtLeast(0f).toDp() }
                    Box(
                        Modifier
                            .offset { if (vertical) IntOffset(0, capsulePos.roundToInt()) else IntOffset(capsulePos.roundToInt(), 0) }
                            .then(if (vertical) Modifier.width(72.dp).height(extentDp) else Modifier.height(48.dp).width(extentDp))
                            .graphicsLayer {
                                // Thins across while it moves fast, like jelly being stretched.
                                val speedDpPerSecond = abs(capsuleSpeed) / density.density
                                val thin = if (reduced) 0f else min(Jelly.StretchMax, speedDpPerSecond / 100f * Jelly.StretchPerSpeed)
                                if (vertical) scaleX = 1f - thin else scaleY = 1f - thin
                            }
                            .clip(RoundedCornerShape(28.dp))
                            .background(colors.primaryContainer),
                    )
                }
                if (vertical) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        items.forEachIndexed { i, item ->
                            PillTab(item, i == selectedIndex, vertical = true, showLabel = false, labelSpec = labelSpec, onBounds = { bounds[i] = it }) { onSelect(i) }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        items.forEachIndexed { i, item ->
                            PillTab(item, i == selectedIndex, vertical = false, showLabel = i == selectedIndex && labelOn, labelSpec = labelSpec, onBounds = { bounds[i] = it }) { onSelect(i) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillTab(
    item: PillItem,
    selected: Boolean,
    vertical: Boolean,
    showLabel: Boolean,
    labelSpec: FiniteAnimationSpec<IntSize>,
    onBounds: (Rect) -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val strength = LocalAnimationStrength.current
    val reduced = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Squishes while held down and springs back with a wobble when let go.
    val release = spring<Float>(AnimationStrength.damped(strength, Jelly.ReleaseDamping), AnimationStrength.stiffer(strength, Jelly.ReleaseStiffness))
    val scaleX by animateFloatAsState(if (pressed && !reduced) Jelly.PressX else 1f, release, label = "pillPressX")
    val scaleY by animateFloatAsState(if (pressed && !reduced) Jelly.PressY else 1f, release, label = "pillPressY")
    // The icon pops up from small when its tab is picked.
    val pop = remember { Animatable(1f) }
    LaunchedEffect(selected, reduced) {
        if (selected && !reduced) {
            pop.snapTo(Jelly.IconPopFrom)
            pop.animateTo(1f, spring(AnimationStrength.damped(strength, Jelly.IconPopDamping), AnimationStrength.stiffer(strength, Jelly.IconPopStiffness)))
        } else pop.snapTo(1f)
    }
    Box(
        Modifier
            .onGloballyPositioned { c -> onBounds(Rect(c.positionInParent(), c.size.toSize())) }
            .graphicsLayer { this.scaleX = scaleX; this.scaleY = scaleY }
            .clip(RoundedCornerShape(28.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
            .clearAndSetSemantics { this.selected = selected; contentDescription = item.label; role = Role.Tab },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
        if (vertical) {
            Column(Modifier.width(72.dp).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp).graphicsLayer { this.scaleX = pop.value; this.scaleY = pop.value })
                Text(item.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
            }
        } else {
            Row(Modifier.height(48.dp).padding(horizontal = if (showLabel) 14.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp).graphicsLayer { this.scaleX = pop.value; this.scaleY = pop.value })
                // The name fades and the capsule shrinks around it with the jelly spring, instead of cutting off.
                AnimatedVisibility(
                    visible = showLabel,
                    enter = fadeIn(tween(180)) + expandHorizontally(labelSpec),
                    exit = fadeOut(tween(200)) + shrinkHorizontally(labelSpec),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(8.dp))
                        Text(item.label, style = MaterialTheme.typography.labelLarge, color = tint, maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * A list row card: a coloured organic badge beside the content, with the colour and shape chosen from [seed] so
 * neighbouring rows differ. [content] keeps its own padding.
 */
@Composable
fun ListCard(
    icon: ImageVector,
    seed: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tones = listOf(
        colors.primaryContainer to colors.onPrimaryContainer,
        colors.secondaryContainer to colors.onSecondaryContainer,
        colors.tertiaryContainer to colors.onTertiaryContainer,
        colors.surfaceVariant to colors.onSurfaceVariant,
    )
    val index = Math.floorMod(seed, tones.size)
    val (container, onContainer) = tones[index]
    val body: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OrganicBadge(
                icon, Modifier.padding(start = 14.dp), size = 44.dp, polygon = BadgeShapes[Math.floorMod(seed, BadgeShapes.size)],
                container = onContainer.copy(alpha = 0.14f), content = onContainer,
            )
            Box(Modifier.weight(1f)) { content() }
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = onContainer, border = com.woodimension.studio.ui.theme.LocalButtonBorder.current, content = body)
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = onContainer, border = com.woodimension.studio.ui.theme.LocalButtonBorder.current, content = body)
    }
}
