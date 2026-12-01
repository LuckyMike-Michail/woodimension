package com.woodimension.studio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.woodimension.studio.ui.theme.LocalReducedMotion

/**
 * Woodimension's mark, as in the customer app: a slowly turning shape (the 8-leaf clover by default) with an upright "W".
 * One full turn every 26 seconds; still when Reduce motion is on.
 */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    letterColor: Color = MaterialTheme.colorScheme.onPrimary,
    polygon: RoundedPolygon = OrganicShapes.Clover8Leaf,
) {
    val reduced = LocalReducedMotion.current
    val angle = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        while (true) {
            val start = angle.value % 360f
            angle.snapTo(start)
            angle.animateTo(360f, tween(((360f - start) / 360f * 26_000).toInt().coerceAtLeast(1), easing = LinearEasing))
            angle.snapTo(0f)
        }
    }
    val letterSize = with(LocalDensity.current) { (size * 0.44f).toSp() }
    Box(modifier.size(size).semantics { contentDescription = "Woodimension logo" }, contentAlignment = Alignment.Center) {
        Spacer(
            Modifier.fillMaxSize()
                .graphicsLayer { rotationZ = if (reduced) 0f else angle.value }
                .drawWithCache {
                    val path = polygon.toPath(Rect(Offset.Zero, this.size))
                    onDrawBehind { drawPath(path, color) }
                },
        )
        Text("W", color = letterColor, style = MaterialTheme.typography.titleLarge.copy(fontSize = letterSize, fontWeight = FontWeight.Bold))
    }
}
