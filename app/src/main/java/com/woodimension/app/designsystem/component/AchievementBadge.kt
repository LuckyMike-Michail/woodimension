package com.woodimension.app.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.woodimension.app.data.model.AchievementDefinition
import com.woodimension.app.data.model.BadgeShape
import com.woodimension.app.data.model.BadgeTone
import com.woodimension.app.designsystem.shapes.OrganicShapes
import com.woodimension.app.designsystem.shapes.toPath
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.app.designsystem.theme.WoodMotion

private fun BadgeTone.colors(): Pair<Color, Color> = when (this) {
    BadgeTone.Terracotta -> WoodBrand.Terracotta to Color.White
    BadgeTone.Forest -> WoodBrand.ForestGreen to WoodBrand.BirchCream
    BadgeTone.Beige -> WoodBrand.WarmBeige to WoodBrand.DarkWood
    BadgeTone.Wood -> WoodBrand.DarkWood to WoodBrand.WarmBeige
    BadgeTone.Spruce -> WoodBrand.SpruceCream to WoodBrand.ForestGreen
    BadgeTone.Birch -> Color(0xFFEBD3AE) to WoodBrand.Terracotta
}

/**
 * Organic achievement badge. Locked badges are a grey circle with a progress ring;
 * unlocking morphs the circle into the badge's own shape with a springy pop and spin.
 */
/**
 * Circle-to-badge morphs, built once per badge shape and shared. Building a Morph matches up
 * the two outlines and is relatively expensive, and Profile and Home show several badges, so
 * rebuilding them on every visit cost time on the first frame of those screens.
 */
private val badgeMorphs = java.util.concurrent.ConcurrentHashMap<BadgeShape, Morph>()

private fun badgeMorph(shape: BadgeShape): Morph =
    badgeMorphs.getOrPut(shape) { Morph(OrganicShapes.Circle, OrganicShapes.forBadge(shape)) }

@Composable
fun AchievementBadge(
    definition: AchievementDefinition,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    size: Dp = 72.dp,
    animateEntrance: Boolean = false,
) {
    val morph = badgeMorph(definition.shape)
    val target = if (unlocked) 1f else 0f
    val morphProgress = remember { Animatable(if (animateEntrance) 0f else target) }
    val spec = WoodMotion.spatialSlow<Float>()
    LaunchedEffect(target) { morphProgress.animateTo(target, spec) }

    val (container, content) = if (unlocked) {
        definition.tone.colors()
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = morphProgress.value
                    rotationZ = p * 30f
                    val pop = 0.86f + 0.14f * p
                    scaleX = pop
                    scaleY = pop
                },
        ) {
            drawPath(morph.toPath(morphProgress.value.coerceIn(0f, 1f), Rect(Offset.Zero, this.size)), container)
        }
        if (!unlocked && progress > 0f) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 3.dp,
                trackColor = Color.Transparent,
            )
        }
        Icon(
            imageVector = if (unlocked) definition.id.icon else Icons.Rounded.Lock,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(size * 0.38f),
        )
    }
}
