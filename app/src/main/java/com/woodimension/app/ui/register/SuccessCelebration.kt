package com.woodimension.app.ui.register

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.shapes.OrganicShapes
import com.woodimension.app.designsystem.shapes.toPath
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.app.designsystem.theme.WoodMotion
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(val angle: Float, val distance: Float, val size: Float, val spin: Float, val color: Color)

/** Expressive success moment: a circle morphs into a burst, a tick pops in, wood confetti flies out. */
@Composable
fun SuccessCelebration(
    product: RegisteredProduct,
    onViewProduct: () -> Unit,
    onRegisterAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberWoodHaptics()
    val reduced = LocalReducedMotion.current
    val morph = remember { Morph(OrganicShapes.Circle, OrganicShapes.Burst) }
    val morphProgress = remember { Animatable(0f) }
    val tickScale = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }
    val badgeSpec = WoodMotion.spatialSlow<Float>()
    val tickSpec = WoodMotion.spatial<Float>()
    val particles = remember {
        val random = Random(7)
        val palette = listOf(WoodBrand.Terracotta, WoodBrand.ForestGreen, WoodBrand.WarmBeige, WoodBrand.DarkWood, WoodBrand.SpruceCream)
        List(28) { i ->
            Particle(
                angle = (i / 28f) * 360f + random.nextFloat() * 10f,
                distance = 0.55f + random.nextFloat() * 0.45f,
                size = 6f + random.nextFloat() * 10f,
                spin = random.nextFloat() * 540f - 270f,
                color = palette[i % palette.size],
            )
        }
    }

    LaunchedEffect(Unit) {
        haptics.confirm()
        if (reduced) {
            morphProgress.snapTo(1f)
            tickScale.snapTo(1f)
            return@LaunchedEffect
        }
        launch { morphProgress.animateTo(1f, badgeSpec) }
        launch { burst.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }
        tickScale.animateTo(1f, tickSpec)
    }

    Column(
        modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2, size.height / 2)
                val p = burst.value
                if (p > 0f && p < 1f) {
                    particles.forEach { particle ->
                        val radians = Math.toRadians(particle.angle.toDouble())
                        val travel = particle.distance * (size.minDimension / 2) * p
                        val position = Offset(
                            center.x + (cos(radians) * travel).toFloat(),
                            center.y + (sin(radians) * travel).toFloat(),
                        )
                        rotate(particle.spin * p, pivot = position) {
                            drawRoundRect(
                                color = particle.color.copy(alpha = 1f - p),
                                topLeft = Offset(position.x - particle.size / 2, position.y - particle.size / 4),
                                size = Size(particle.size, particle.size / 2),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(particle.size / 4),
                            )
                        }
                    }
                }
            }
            val badgeColor = MaterialTheme.colorScheme.primary
            Canvas(
                Modifier
                    .size(150.dp)
                    .graphicsLayer {
                        val m = morphProgress.value
                        rotationZ = m * 45f
                        scaleX = 0.4f + 0.6f * m
                        scaleY = 0.4f + 0.6f * m
                    },
            ) {
                drawPath(morph.toPath(morphProgress.value.coerceIn(0f, 1f), Rect(Offset.Zero, size)), badgeColor)
            }
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        scaleX = tickScale.value
                        scaleY = tickScale.value
                    },
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.widthIn(max = 480.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Welcome to your collection!", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(product.productName, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                "Serial ${product.serialLabel} · ${product.woodType.displayName} · passport unlocked",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            ExpressiveButton(
                text = "View product",
                onClick = onViewProduct,
                icon = Icons.Rounded.CollectionsBookmark,
                large = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ExpressiveButton(
                text = "Register another",
                onClick = onRegisterAnother,
                style = ExpressiveButtonStyle.Tonal,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
