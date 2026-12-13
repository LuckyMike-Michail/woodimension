package com.woodimension.wear

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.Slider
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import kotlinx.coroutines.delay

/** Settings › Animations: every ring style and tab change, each playing a small demo of itself. Tap one to use it. */
@Composable
fun AnimationsScreen(settings: WatchSettings, store: WatchSettingsStore) {
    ListScreen { spec ->
        item { Header(spec, "Animations") }
        item { Paragraph(spec, "Each one plays by itself. Tap one to use it.") }
        item { Header(spec, "Navigation ring") }
        RingStyle.entries.forEach { style ->
            item {
                Choice(spec, settings.ringStyle == style, style.label, style.description, { MiniRing(style) }) {
                    store.update { it.copy(ringStyle = style) }
                }
            }
        }
        item { Header(spec, "Changing tabs") }
        WatchTransition.entries.forEach { t ->
            item {
                Choice(spec, settings.transition == t, t.label, t.description, { MiniPages(t) }) {
                    store.update { it.copy(transition = t) }
                }
            }
        }
    }
}

/** Settings › Font. Each name is written in its own font. */
@Composable
fun FontScreen(settings: WatchSettings, store: WatchSettingsStore) {
    val context = LocalContext.current
    ListScreen { spec ->
        item { Header(spec, "Font") }
        WatchFont.entries.forEach { f ->
            item {
                val family = remember(f) {
                    when (f) {
                        WatchFont.Rounded -> googleSansFlex(context, rounded = true)
                        WatchFont.Flex -> googleSansFlex(context, rounded = false)
                        WatchFont.Serif -> FontFamily.Serif
                        WatchFont.System -> FontFamily.Default
                    }
                }
                RadioButton(
                    selected = settings.font == f, onSelect = { store.update { it.copy(font = f) } },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                    label = { Text(f.label, fontFamily = family) },
                )
            }
        }
    }
}

/** Settings › Performance. */
@Composable
fun PerformanceScreen(settings: WatchSettings, store: WatchSettingsStore) {
    ListScreen { spec ->
        item { Header(spec, "Performance") }
        WatchPerformance.entries.forEach { p ->
            item {
                RadioButton(
                    selected = settings.performance == p, onSelect = { store.update { it.copy(performance = p) } },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                    secondaryLabel = { Text(p.description, maxLines = 3) },
                    label = { Text(p.label) },
                )
            }
        }
    }
}

/** A labelled slider with whole-number steps. */
@Composable
fun TransformingLazyColumnItemScope.StepSlider(spec: TransformationSpec, label: String, detail: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().edgeTransform(this, spec).padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp))
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp))
        // TalkBack reads the slider by its label (it has no text of its own).
        Slider(value = value, onValueChange = onChange, valueProgression = range, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).semantics { contentDescription = label })
    }
}

@Composable
private fun TransformingLazyColumnItemScope.Choice(
    spec: TransformationSpec, selected: Boolean, label: String, detail: String, demo: @Composable () -> Unit, onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // A card rather than a radio button: the demo needs more room than a radio button's icon slot.
    androidx.wear.compose.material3.Card(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec).semantics { this.selected = selected; role = Role.RadioButton },
        transformation = SurfaceTransformation(spec),
        colors = androidx.wear.compose.material3.CardDefaults.cardColors(containerColor = if (selected) colors.primaryContainer else colors.surfaceContainer),
        border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, colors.primary) else LocalWatchBorder.current,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Box(Modifier.size(44.dp), contentAlignment = androidx.compose.ui.Alignment.Center) { demo() }
            Column(Modifier.padding(start = 10.dp).weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) colors.onPrimaryContainer else colors.onSurface)
                Text(detail, style = MaterialTheme.typography.bodySmall, maxLines = 3, color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant)
            }
        }
    }
}

/** A tiny ring whose bubble moves between three tabs by itself, in [style]. */
@Composable
private fun MiniRing(style: RingStyle) {
    val colors = MaterialTheme.colorScheme
    val motion = LocalWatchMotion.current
    val angles = listOf(150f, 90f, 30f)
    val bubble = remember { RingBubbleState(angles[0]) }
    LaunchedEffect(style) {
        val order = listOf(1, 2, 0, 2, 1, 0)
        var n = 0
        while (true) {
            delay(900)
            bubble.travelTo(angles[order[n++ % order.size]], style, motion, 60f)
        }
    }
    Canvas(Modifier.size(44.dp)) {
        val c = Offset(size.width / 2f, size.height * 0.28f)
        val radius = size.width * 0.4f
        val band = size.width * 0.2f
        drawArc(colors.outlineVariant, 20f, 140f, false, Offset(c.x - radius, c.y - radius), Size(radius * 2, radius * 2), style = Stroke(band, cap = StrokeCap.Round))
        drawRingBubble(bubble, style, c, radius, band * 0.95f, colors.primary)
    }
}

/** Two tiny pages taking turns, in [style]. */
@Composable
private fun MiniPages(style: WatchTransition) {
    val colors = MaterialTheme.colorScheme
    val motion = LocalWatchMotion.current
    val t = remember { Animatable(1f) }
    var front by remember { mutableIntStateOf(0) }
    var direction by remember { mutableIntStateOf(1) }
    LaunchedEffect(style) {
        while (true) {
            delay(1100)
            front = 1 - front
            direction = -direction
            t.snapTo(0f)
            t.animateTo(1f, pageSpec(style, motion, entering = true))
        }
    }
    val pages = listOf(colors.primary, colors.tertiary)
    Box(Modifier.size(width = 34.dp, height = 42.dp).clip(RoundedCornerShape(7.dp)).background(colors.background)) {
        // The old page leaves (0 → 1) while the new one comes in (-1 → 0); Card swipe draws the old one on top.
        val leaving = @Composable {
            MiniPage(pages[1 - front]) { pageLook(style, t.value, direction) }
        }
        val coming = @Composable {
            MiniPage(pages[front]) { pageLook(style, t.value - 1f, direction) }
        }
        if (style.newPageBelow()) { coming(); leaving() } else { leaving(); coming() }
    }
}

@Composable
private fun MiniPage(colour: Color, look: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit) {
    Box(Modifier.fillMaxSize().graphicsLayer { look() }.clip(RoundedCornerShape(5.dp)).background(colour).padding(4.dp)) {
        Box(Modifier.fillMaxWidth().size(height = 3.dp, width = 0.dp).background(Color.Black.copy(alpha = 0.35f)))
    }
}
