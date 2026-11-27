package com.woodimension.app.ui.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.ColorTheme
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalDarkTheme
import com.woodimension.app.designsystem.theme.colorSchemeFor
import com.woodimension.app.designsystem.theme.isAvailable

/** Brightness used for picked colours; the theme sets the actual lightness of each colour. */
private const val PickerValue = 0.8f

/** Quick picks for Custom colours. */
private val QuickColors = listOf(
    Color(0xFFB5651D), Color(0xFFC0392B), Color(0xFFC2185B), Color(0xFF7B1FA2), Color(0xFF3949AB),
    Color(0xFF1E88E5), Color(0xFF00897B), Color(0xFF43A047), Color(0xFF827717), Color(0xFFFFA000),
    Color(0xFFF4511E), Color(0xFF6D4C41), Color(0xFF546E7A),
)

/** One-line description of a colour theme, for the tile's subtitle. */
internal fun ColorTheme.description(): String = when (this) {
    ColorTheme.Woodimension -> "Woodimension: warm wood tones"
    ColorTheme.Wallpaper -> if (isAvailable()) "Wallpaper: Material You colours" else "Wallpaper needs Android 12 or newer"
    ColorTheme.Custom -> "Custom: your own main and accent colours"
    else -> "$label: ready-made theme"
}

/**
 * The colour theme choice: a row of swatches (each showing that theme's main, accent and
 * secondary colours in the current light or dark mode), and, for Custom, pickers for your
 * own main and accent colours. Everything applies to the whole app straight away.
 */
@Composable
internal fun ColorThemeSettings(
    selected: ColorTheme,
    customMain: Color,
    customAccent: Color,
    onSelect: (ColorTheme) -> Unit,
    onCustomColorsChange: (main: Color, accent: Color) -> Unit,
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ColorTheme.entries.forEach { theme ->
                ThemeSwatch(
                    theme = theme,
                    selected = theme == selected,
                    customMain = customMain,
                    customAccent = customAccent,
                    onClick = { onSelect(theme) },
                )
            }
        }
        AnimatedVisibility(
            visible = selected == ColorTheme.Custom,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                ColorPicker("Main colour", customMain) { onCustomColorsChange(it, customAccent) }
                ColorPicker("Accent colour", customAccent) { onCustomColorsChange(customMain, it) }
            }
        }
    }
}

@Composable
private fun ThemeSwatch(
    theme: ColorTheme,
    selected: Boolean,
    customMain: Color,
    customAccent: Color,
    onClick: () -> Unit,
) {
    val dark = LocalDarkTheme.current
    val context = LocalContext.current
    val scheme = remember(theme, dark, customMain, customAccent, context) {
        colorSchemeFor(theme, dark, customMain, customAccent, context)
    }
    val available = theme.isAvailable()
    val ring = MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .width(84.dp) // room for "Woodimension", even with larger text
            .selectable(selected = selected, enabled = available, role = Role.RadioButton, onClick = onClick)
            .alpha(if (available) 1f else 0.38f)
            .padding(vertical = 4.dp)
            .semantics { contentDescription = "${theme.label} colour theme" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(60.dp)
                .then(if (selected) Modifier.border(3.dp, ring, CircleShape) else Modifier)
                .padding(5.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Left half main colour, top right accent, bottom right the secondary container.
            Canvas(Modifier.fillMaxSize().clip(CircleShape)) {
                val full = Size(size.width, size.height)
                drawArc(scheme.primary, 90f, 180f, useCenter = true, topLeft = Offset.Zero, size = full)
                drawArc(scheme.tertiary, 270f, 90f, useCenter = true, topLeft = Offset.Zero, size = full)
                drawArc(scheme.secondaryContainer, 0f, 90f, useCenter = true, topLeft = Offset.Zero, size = full)
            }
            if (selected) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        // Long names like "Woodimension" shrink slightly to fit instead of being cut off.
        val labelStyle = MaterialTheme.typography.labelMedium
        BasicText(
            text = theme.label,
            style = labelStyle.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = labelStyle.fontSize),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        )
    }
}

/**
 * Pick a colour: quick swatches, then a hue slider and a vividness slider for anything else.
 * The preview follows your finger; the app re-colours when you let go.
 */
@Composable
private fun ColorPicker(title: String, color: Color, onCommit: (Color) -> Unit) {
    val haptics = rememberWoodHaptics()
    val hsv = remember(color) { FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) } }
    val hueSlider = remember(color) { SliderState(value = hsv[0], trackRange = 0f..360f) }
    val vividnessSlider = remember(color) { SliderState(value = hsv[1].coerceIn(0.15f, 1f), trackRange = 0.15f..1f) }
    val hue = hueSlider.value
    val vividness = vividnessSlider.value
    val preview = Color.hsv(hue, vividness, PickerValue)
    // Re-colour the app a moment after the sliders stop moving (by finger, keyboard or
    // screen reader), rather than on every step of a drag.
    val latestCommit by rememberUpdatedState(onCommit)
    LaunchedEffect(hue, vividness) {
        if (hue == hsv[0] && vividness == hsv[1].coerceIn(0.15f, 1f)) return@LaunchedEffect
        delay(250)
        haptics.tick()
        latestCommit(Color.hsv(hue, vividness, PickerValue))
    }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(preview)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickColors.forEach { quick ->
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(quick)
                        .clickable(role = Role.Button, onClickLabel = "Use this colour") {
                            haptics.tick()
                            onCommit(quick)
                        },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        GradientSlider(
            state = hueSlider,
            brush = Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 0.85f, PickerValue) }),
            description = "$title hue",
        )
        GradientSlider(
            state = vividnessSlider,
            brush = Brush.horizontalGradient(listOf(Color.hsv(hue, 0.15f, PickerValue), Color.hsv(hue, 1f, PickerValue))),
            description = "$title vividness",
        )
    }
}

/** A slider drawn over a colour gradient, so you can see what you're choosing. */
@Composable
private fun GradientSlider(
    state: SliderState,
    brush: Brush,
    description: String,
) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .height(14.dp)
                .clip(CircleShape)
                .background(brush),
        )
        Slider(
            state = state,
            onValueChange = { state.value = it },
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.onSurface,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}
