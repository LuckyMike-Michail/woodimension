package com.woodimension.app.ui.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignChecks
import com.woodimension.app.data.model.EngravingDepth
import com.woodimension.app.data.model.MeasurementUnit
import com.woodimension.app.data.model.Measurements
import com.woodimension.app.data.model.PriceEstimator
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.designsystem.LocalMeasurementUnit
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.rememberBrandFontFamily
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Under Studio's preview: the piece's approximate size, a live price estimate, friendly size
 * advice, and the close-up and real-size viewers. All worked out on the phone.
 */
@Composable
internal fun DesignCheckCard(design: Design, onCloseUp: () -> Unit, onRealSize: () -> Unit, onSeeInRoom: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val unit = LocalMeasurementUnit.current
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fontFamily = design.font.rememberFontFamily()
    val warnings = remember(design, fontFamily, density) {
        DesignChecks.warnings(design, measureTextFit(design, measurer, fontFamily, density))
    }
    val estimate = remember(design) { PriceEstimator.estimate(design) }
    val haptics = rememberWoodHaptics()
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(estimate.label, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        if (estimate.exact) "Paid when you collect" else "Estimate in the ${estimate.rangeLabel} range",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    // The unit stays on the same line as its number.
                    val realSize = design.category == com.woodimension.app.data.model.ProductCategory.Keychain
                    Text((if (realSize) "" else "About ") + "${Measurements.size(design.pieceSize(), unit).replace(" cm", " cm").replace(" in", " in")}", style = MaterialTheme.typography.titleSmall, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    Text(if (realSize) "${design.size.label} · 3 mm birch" else "Approximate size", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            warnings.forEach { warning ->
                Row(
                    Modifier.semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(warning.title, style = MaterialTheme.typography.labelLarge)
                        Text(warning.advice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { haptics.click(); onCloseUp() },
                    label = { Text("Close-up") },
                    leadingIcon = { Icon(Icons.Rounded.ZoomIn, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
                )
                AssistChip(
                    onClick = { haptics.click(); onRealSize() },
                    label = { Text("Show at real size") },
                    leadingIcon = { Icon(Icons.Rounded.Straighten, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
                )
                if (onSeeInRoom != null) {
                    AssistChip(
                        onClick = { haptics.click(); onSeeInRoom() },
                        label = { Text("See it in your room") },
                        leadingIcon = { Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
                    )
                }
            }
            Text(
                "Sizes and prices are estimates. Woodimension confirms the real size and price before anything is made.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A full-screen page with a title and a close button, for the viewers below. */
@Composable
private fun ViewerDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // Dark status bar icons on a light page, light ones on a dark page.
        val view = androidx.compose.ui.platform.LocalView.current
        val lightPage = MaterialTheme.colorScheme.surface.luminance() > 0.5f
        androidx.compose.runtime.SideEffect {
            (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { window ->
                androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = lightPage
            }
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
                    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp).semantics { heading() })
                }
                content()
            }
        }
    }
}

/**
 * Draws [content] [zoom] times bigger than its box (sharp, not stretched), cropped to the box,
 * with [focus] (fractions of the content) in the middle, then shifted by [pan].
 */
private fun Modifier.zoomed(zoom: Float, pan: Offset = Offset.Zero, focus: Offset = Offset(0.5f, 0.5f)): Modifier = clipToBounds().layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val placeable = measurable.measure(Constraints.fixed((width * zoom).roundToInt(), (height * zoom).roundToInt()))
    layout(width, height) {
        // Keep the content covering the box, even when the focus is near its edge.
        val x = (width / 2f - placeable.width * focus.x).coerceIn((width - placeable.width).toFloat(), 0f)
        val y = (height / 2f - placeable.height * focus.y).coerceIn((height - placeable.height).toFloat(), 0f)
        placeable.place((x + pan.x).roundToInt(), (y + pan.y).roundToInt())
    }
}

/**
 * Close-up of the engraving: pinch to zoom and drag to look around, and the three engraving
 * depths side by side. Tapping a depth uses it for the design.
 */
@Composable
internal fun EngravingCloseUpDialog(design: Design, onPickDepth: (EngravingDepth) -> Unit, onDismiss: () -> Unit) {
    var zoom by remember { mutableFloatStateOf(1.6f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val haptics = rememberWoodHaptics()
    val surface = MaterialTheme.colorScheme.surfaceContainer
    ViewerDialog("Engraving close-up", onDismiss) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(32.dp), color = surface) {
                BoxWithConstraints(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, panChange, zoomChange, _ ->
                                val newZoom = (zoom * zoomChange).coerceIn(1f, 3f)
                                // Keep the edges of the piece reachable but no further.
                                val limitX = size.width * (newZoom - 1f) / 2f
                                val limitY = size.height * (newZoom - 1f) / 2f
                                zoom = newZoom
                                pan = Offset(
                                    (pan.x + panChange.x).coerceIn(-limitX, limitX),
                                    (pan.y + panChange.y).coerceIn(-limitY, limitY),
                                )
                            }
                        }
                        .semantics { contentDescription = "Close-up of ${design.name}, zoomed ${"%.1f".format(zoom)} times. Pinch to zoom, drag to look around." },
                ) {
                    DesignPreview(design, Modifier.fillMaxSize().zoomed(zoom, pan), holeColor = surface)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pinch to zoom, drag to look around", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                TextButton(onClick = { zoom = 1.6f; pan = Offset.Zero }) { Text("Reset") }
            }
            Text("Engraving depth", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(
                "Deeper engraving is darker and easier to feel. Tap one to use it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EngravingDepth.entries.forEach { depth ->
                    val selected = depth == design.depth
                    Surface(
                        onClick = { haptics.tick(); onPickDepth(depth) },
                        modifier = Modifier.weight(1f).semantics { contentDescription = "${depth.displayName} engraving" + if (selected) ", chosen" else "" },
                        shape = RoundedCornerShape(20.dp),
                        color = surface,
                        border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                                DesignPreview(design.copy(depth = depth), Modifier.fillMaxSize().zoomed(2.2f, focus = textCentreFraction(design)), holeColor = surface)
                            }
                            Text(depth.displayName, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * The design drawn at its approximate real size, worked out from the screen's own size in
 * millimetres, with a ruler to check it against. No camera is used.
 */
@Composable
internal fun RealSizeDialog(design: Design, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val unit = LocalMeasurementUnit.current
    val metrics = context.resources.displayMetrics
    // Physical pixels per millimetre, from the screen's real size (not the display zoom).
    val pxPerMm = max(1f, (metrics.xdpi + metrics.ydpi) / 2f / 25.4f)
    val piece = design.pieceSize()
    val canvasPx = max(piece.widthMm, piece.heightMm) / pieceFraction(design.category) * pxPerMm
    val canvasDp = with(density) { canvasPx.toDp() }
    val surface = MaterialTheme.colorScheme.surface
    ViewerDialog("Real size", onDismiss) {
        Column(Modifier.fillMaxSize()) {
            Text(
                "About ${Measurements.size(piece, unit)}. Hold your keys, a book or a ruler next to the screen to get a feel for it.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                // Whether the piece itself fits (the space drawn around it may not).
                val fits = with(density) {
                    (piece.widthMm * pxPerMm).toDp() <= maxWidth && (piece.heightMm * pxPerMm).toDp() <= maxHeight
                }
                val boxWidth = if (canvasDp > maxWidth) canvasDp else maxWidth
                val boxHeight = if (canvasDp > maxHeight) canvasDp else maxHeight
                val across = rememberScrollState()
                val down = rememberScrollState()
                // Start in the middle of the piece when it's bigger than the screen.
                androidx.compose.runtime.LaunchedEffect(across.maxValue, down.maxValue) {
                    across.scrollTo(across.maxValue / 2)
                    down.scrollTo(down.maxValue / 2)
                }
                Box(
                    Modifier.fillMaxSize().horizontalScroll(across).verticalScroll(down),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(boxWidth, boxHeight), contentAlignment = Alignment.Center) {
                        DesignPreview(design, Modifier.size(canvasDp), holeColor = surface)
                    }
                }
                if (!fits) {
                    Text(
                        "It's bigger than the screen: scroll to see it all.",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
                    )
                }
            }
            Ruler(pxPerMm, unit, Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp))
            Text(
                "Check the ruler against a real one: on some phones sizes on screen are a few millimetres out. " +
                    "The size is approximate; Woodimension confirms the real size.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

/** A ruler in centimetres (millimetre ticks) or inches (eighth-inch ticks), drawn at real size. */
@Composable
private fun Ruler(pxPerMm: Float, unit: MeasurementUnit, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val ink = MaterialTheme.colorScheme.onSurface
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = ink)
    val description = if (unit == MeasurementUnit.Centimetres) "Ruler in centimetres" else "Ruler in inches"
    Canvas(modifier.semantics { contentDescription = description }) {
        val step: Float
        val perMajor: Int
        if (unit == MeasurementUnit.Centimetres) {
            step = pxPerMm // 1 mm
            perMajor = 10
        } else {
            step = pxPerMm * 25.4f / 8f // 1/8 inch
            perMajor = 8
        }
        drawLine(ink, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.5f)
        var i = 0
        while (i * step <= size.width) {
            val x = i * step
            val length = when {
                i % perMajor == 0 -> size.height * 0.5f
                i % (perMajor / 2) == 0 -> size.height * 0.35f
                else -> size.height * 0.2f
            }
            drawLine(ink, Offset(x, 0f), Offset(x, length), strokeWidth = if (i % perMajor == 0) 2f else 1f)
            if (i % perMajor == 0 && i > 0) {
                val label = measurer.measure((i / perMajor).toString() + if (unit == MeasurementUnit.Centimetres) "" else "″", labelStyle)
                drawText(label, topLeft = Offset(x - label.size.width / 2f, size.height * 0.55f))
            }
            i++
        }
    }
}
