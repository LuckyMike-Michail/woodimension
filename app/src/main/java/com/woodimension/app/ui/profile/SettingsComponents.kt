package com.woodimension.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import com.woodimension.app.designsystem.shapes.OrganicShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalButtonBorder
import kotlin.math.roundToInt

// Settings screens in a "segmented list" style: each setting is its own tile, stacked with
// small gaps; only the outer corners of a group are strongly rounded. Each item has a pastel,
// rounded-square icon, a bold title and its current value underneath.

/** Side padding inside a tile, for non-row content such as segmented buttons. */
internal val GroupPadding = 20.dp

private val OuterCorner = 28.dp
private val InnerCorner = 6.dp
private val TileGap = 3.dp

/** Pastel icon colours. They read well on both light and dark (and pure black) backgrounds. */
enum class IconTone(val container: Color, val content: Color) {
    Purple(Color(0xFFE8D7FF), Color(0xFF4A2A7A)),
    Lavender(Color(0xFFD9CCF5), Color(0xFF3E2C6B)),
    Periwinkle(Color(0xFFC9D1FF), Color(0xFF2B3577)),
    Blue(Color(0xFFBFE3FF), Color(0xFF0B4A6E)),
    Cyan(Color(0xFFA8E8F5), Color(0xFF004E5C)),
    Teal(Color(0xFFA6EDE0), Color(0xFF00513F)),
    Green(Color(0xFFCDEBB5), Color(0xFF2C4D14)),
    Peach(Color(0xFFFFD9B5), Color(0xFF6B3A0B)),
    Red(Color(0xFFFFC4C0), Color(0xFF7A1F1A)),
    Pink(Color(0xFFFFD0E8), Color(0xFF6E1F48)),
}

/** Collects a group's tiles; see [SettingsGroup]. */
class SettingsGroupScope internal constructor() {
    internal val tiles = mutableListOf<@Composable () -> Unit>()

    /** Adds one tile to the group. */
    fun tile(content: @Composable () -> Unit) {
        tiles += content
    }
}

/** A group of setting tiles, stacked with small gaps, rounded strongly only on the outside. */
@Composable
internal fun SettingsGroup(build: SettingsGroupScope.() -> Unit) {
    val tiles = SettingsGroupScope().apply(build).tiles
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        tiles.forEachIndexed { index, content ->
            val top = if (index == 0) OuterCorner else InnerCorner
            val bottom = if (index == tiles.lastIndex) OuterCorner else InnerCorner
            Surface(
                shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = LocalButtonBorder.current,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // The tile's shape clips the row, so a press highlight fills the whole tile.
                content()
            }
        }
    }
}

/** Section heading above a group, in the accent colour. */
@Composable
internal fun SettingsSectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 12.dp)
            .semantics { heading() },
    )
}

/**
 * Playful Material 3 Expressive shapes behind setting icons, instead of one plain rounded
 * square. Only shapes with room in the middle for an icon are used.
 */
private val IconShapes: List<Shape> by lazy {
    listOf(
        MaterialShapes.Cookie4Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Cookie7Sided,
        MaterialShapes.Cookie9Sided, MaterialShapes.Cookie12Sided, MaterialShapes.Clover4Leaf,
        MaterialShapes.Clover8Leaf, MaterialShapes.Sunny, MaterialShapes.VerySunny,
        MaterialShapes.SoftBurst, MaterialShapes.Flower, MaterialShapes.Puffy,
        MaterialShapes.PuffyDiamond, MaterialShapes.Gem, MaterialShapes.Pentagon,
        MaterialShapes.Ghostish, MaterialShapes.Arch, MaterialShapes.Bun, MaterialShapes.Slanted,
    ).map { OrganicShape(it) }
}

/**
 * A shape for this icon, picked from [IconShapes]. It looks random, but each icon always gets
 * the same one, so a setting keeps its look on every screen and never changes while you scroll.
 */
internal fun iconShapeFor(icon: ImageVector): Shape =
    IconShapes[(icon.name.hashCode() and Int.MAX_VALUE) % IconShapes.size]

/** The pastel icon at the start of a tile, on a playful shape. */
@Composable
internal fun SettingIcon(icon: ImageVector, tone: IconTone, shape: Shape = iconShapeFor(icon)) {
    Box(
        Modifier
            .size(48.dp)
            .clip(shape)
            .background(tone.container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(24.dp))
    }
}

/** Icon, bold title and the current value underneath: the body of every setting tile. */
@Composable
private fun RowScope.TileText(title: String, subtitle: String?) {
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val TileRowPadding = Modifier.padding(horizontal = GroupPadding, vertical = 18.dp)

/** A tile that opens another screen. */
@Composable
internal fun NavigationRow(
    title: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    subtitle: String? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(TileRowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(18.dp))
        TileText(title, subtitle)
    }
}

/** A tile with an on/off switch; tapping anywhere on it toggles. */
@Composable
internal fun SettingSwitch(
    icon: ImageVector,
    tone: IconTone,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val haptics = rememberWoodHaptics()
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = {
                    haptics.toggle(it)
                    onCheckedChange(it)
                },
            )
            .then(TileRowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingIcon(icon, tone)
        Spacer(Modifier.width(18.dp))
        TileText(title, subtitle)
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/**
 * A tile with a heading (icon, title, value) and a control underneath, such as segmented
 * buttons or a slider.
 */
@Composable
internal fun SettingControl(
    icon: ImageVector,
    tone: IconTone,
    title: String,
    subtitle: String?,
    control: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp)) {
        Row(Modifier.padding(horizontal = GroupPadding), verticalAlignment = Alignment.CenterVertically) {
            SettingIcon(icon, tone)
            Spacer(Modifier.width(18.dp))
            TileText(title, subtitle)
        }
        Spacer(Modifier.size(12.dp))
        Box(Modifier.padding(horizontal = GroupPadding)) { control() }
    }
}

/**
 * A slider that snaps to dotted steps (0 to [maxLevel]). It moves freely under your finger and
 * reports each time it lands on a new step, once.
 */
@Composable
internal fun StepSlider(
    level: Int,
    maxLevel: Int,
    onLevelChange: (Int) -> Unit,
    startLabel: String,
    endLabel: String,
    contentDescription: String,
    enabled: Boolean = true,
) {
    // One state for the slider's life, so saving each new step never interrupts a drag.
    val state = remember(maxLevel) {
        SliderState(value = level.toFloat(), steps = maxLevel - 1, trackRange = 0f..maxLevel.toFloat()) // dots between the ends
    }
    var lastSent by remember { mutableIntStateOf(level) }
    // Follow changes made elsewhere (e.g. the saved value loading) without fighting a drag.
    LaunchedEffect(level) {
        lastSent = level
        if (state.value.roundToInt() != level) state.value = level.toFloat()
    }
    val alpha = if (enabled) 1f else 0.38f
    Column {
        Slider(
            state = state,
            onValueChange = { value ->
                state.value = value
                val step = value.roundToInt()
                if (step != lastSent) {
                    lastSent = step
                    onLevelChange(step)
                }
            },
            enabled = enabled,
            modifier = Modifier.semantics { this.contentDescription = contentDescription },
        )
        Row {
            Text(
                startLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
                modifier = Modifier.weight(1f),
            )
            Text(
                endLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
            )
        }
    }
}
