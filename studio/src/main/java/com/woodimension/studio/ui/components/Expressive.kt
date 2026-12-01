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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
            Text(title, style = MaterialTheme.typography.headlineMedium, color = colors.onPrimaryContainer)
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
        Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content, content = body)
    } else {
        Surface(modifier = modifier, shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content, content = body)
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

/**
 * The floating navigation pill: icons in a rounded capsule, with the chosen one stretched into a coloured capsule that
 * shows its name. Horizontal along the bottom on a phone, upright at the side on a wide screen. It presses with a spring.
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
    val shape = RoundedCornerShape(if (vertical) 36.dp else 40.dp)
    val strength = LocalAnimationStrength.current
    val reduced = LocalReducedMotion.current
    // On a phone the chosen tab shows its name for a moment when you arrive, then the name melts away with a jelly-like
    // wobble and fade, which leaves the pill narrow and clear of the screen's edges.
    var labelOn by remember { mutableStateOf(true) }
    LaunchedEffect(selectedIndex) { labelOn = true; delay(1600); labelOn = false }
    val jelly = if (reduced) tween<IntSize>(120) else spring<IntSize>(
        dampingRatio = AnimationStrength.damped(strength, 0.45f), stiffness = AnimationStrength.stiffer(strength, 300f),
    )
    val surface = @Composable {
        Surface(
            shape = shape, color = colors.surfaceContainerHigh, tonalElevation = 3.dp,
            modifier = Modifier.shadow(10.dp, shape, ambientColor = colors.primary.copy(alpha = 0.25f), spotColor = colors.primary.copy(alpha = 0.25f)),
        ) {
            if (vertical) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    items.forEachIndexed { i, item -> PillTab(item, i == selectedIndex, vertical = true) { onSelect(i) } }
                }
            } else {
                Row(Modifier.padding(horizontal = 6.dp, vertical = 8.dp).animateContentSize(jelly), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    items.forEachIndexed { i, item -> PillTab(item, i == selectedIndex, vertical = false, showLabel = i == selectedIndex && labelOn, sizeSpec = jelly) { onSelect(i) } }
                }
            }
        }
    }
    Box(modifier) { surface() }
}

@Composable
private fun PillTab(item: PillItem, selected: Boolean, vertical: Boolean, showLabel: Boolean = false, sizeSpec: FiniteAnimationSpec<IntSize> = spring(), onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val scale by animateFloatAsState(if (pressed && !reduced) 0.9f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "pillPress")
    val tabShape = RoundedCornerShape(28.dp)
    Box(
        Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(tabShape)
            .background(if (selected) colors.primaryContainer else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected; contentDescription = item.label }
            .animateContentSize(sizeSpec),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
        if (vertical) {
            Column(Modifier.width(72.dp).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                Text(item.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
            }
        } else {
            Row(Modifier.height(48.dp).padding(horizontal = if (showLabel) 14.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                // The name fades and the capsule shrinks around it with the jelly spring, instead of cutting off.
                AnimatedVisibility(
                    visible = showLabel,
                    enter = fadeIn(tween(180)) + expandHorizontally(sizeSpec as FiniteAnimationSpec<IntSize>),
                    exit = fadeOut(tween(200)) + shrinkHorizontally(sizeSpec as FiniteAnimationSpec<IntSize>),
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
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = onContainer, content = body)
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = onContainer, content = body)
    }
}
