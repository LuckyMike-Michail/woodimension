package com.woodimension.app.ui

import android.os.Build
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import com.woodimension.app.designsystem.theme.isPerformanceMode
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/*
 * Experimental "Fading interfaces" (Settings › Experimental features).
 *
 * The pages are recorded into a layer as they draw (recordPages). The tab title bar then draws,
 * behind its title, a blurred copy of the part of the pages that's under it, followed by its
 * background colour. The top half of the bar is solid; down the lower half the colour fades
 * away and the blur shows through (the solid part covers the top 70%), so content scrolling up softens and fades into the bar
 * instead of disappearing at a hard edge.
 *
 * Recording only stores what the pages draw (no extra drawing), and the blur only covers the
 * bar, so the cost is one small blur per frame. Blur needs Android 12+; older phones and
 * Performance mode get the colour fade without the blur.
 */

/** Where the bar's colour starts fading out: the top 70% of the bar stays solid. */
private const val FadeStart = 0.7f

/** Down to here the blur is at full strength; below, it eases off to nothing at the edge. */
private const val BlurFull = 0.85f

/** How strongly content under the bar is blurred. */
private val BlurRadius = 24.dp

/** Draws the content normally and also records it into [pages] for the title bar's backdrop. */
fun Modifier.recordPages(pages: GraphicsLayer?): Modifier =
    if (pages == null) this else drawWithContent {
        pages.record { this@drawWithContent.drawContent() }
        drawLayer(pages)
    }

/**
 * The title bar's background with the fading effect: draws the blurred [pages] under the bar,
 * then [color] fading from solid (top half) to clear (bottom). [pages] must be recorded at
 * the same top-left position as the bar.
 */
@Composable
internal fun Modifier.fadingBarBackground(pages: GraphicsLayer, color: Color, blur: Boolean): Modifier {
    val blurred = rememberGraphicsLayer()
    val canBlur = blur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return drawBehind {
        if (canBlur) {
            val r = BlurRadius.toPx()
            blurred.compositingStrategy = CompositingStrategy.Offscreen
            blurred.renderEffect = BlurEffect(r, r, TileMode.Decal)
            blurred.record(IntSize(size.width.toInt(), size.height.toInt())) {
                drawLayer(pages)
                // Keep the blur in the bar only, strongest higher up, nothing at its bottom edge.
                drawRect(Brush.verticalGradient(0f to Color.Black, BlurFull to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            }
            drawLayer(blurred)
        }
        drawRect(Brush.verticalGradient(0f to color, FadeStart to color, 0.88f to color.copy(alpha = 0.55f), 1f to color.copy(alpha = 0f)))
    }
}

/** True when the experimental fading bars are on (provided by WoodimensionApp). */
val LocalFadingBars = staticCompositionLocalOf { false }

/**
 * The fading effect for one screen with its own top app bar (Settings screens and the like).
 * Use [fadingContent] on the scrolling content, [fadingTopBar] on a Box around the top bar and
 * [barColors] for the bar, and let the content scroll under the bar (see [paddingExceptTop]).
 * With the experiment off, all of these leave the screen exactly as it was.
 */
@Stable
class ScreenFade internal constructor(internal val pages: GraphicsLayer?) {
    val on: Boolean get() = pages != null
}

@Composable
fun rememberScreenFade(): ScreenFade {
    val on = LocalFadingBars.current
    val layer = rememberGraphicsLayer()
    return remember(on, layer) { ScreenFade(if (on) layer else null) }
}

/** Records the screen's content for the top bar's blur. */
fun Modifier.fadingContent(fade: ScreenFade): Modifier = recordPages(fade.pages)

/** The top bar's fading background (wrap the bar in a Box with this). */
@Composable
fun Modifier.fadingTopBar(fade: ScreenFade): Modifier {
    val pages = fade.pages ?: return this
    return fadingBarBackground(pages, MaterialTheme.colorScheme.background, blur = !isPerformanceMode)
}

/** Clear bar colours while fading (the background comes from [fadingTopBar]), defaults otherwise. */
@Composable
fun ScreenFade.barColors(): TopAppBarColors =
    if (on) TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent)
    else TopAppBarDefaults.topAppBarColors()

/** The Scaffold's padding without the top, so content can scroll up under the bar. */
@Composable
fun Modifier.paddingExceptTop(padding: PaddingValues): Modifier {
    val direction = LocalLayoutDirection.current
    return padding(
        start = padding.calculateStartPadding(direction),
        end = padding.calculateEndPadding(direction),
        bottom = padding.calculateBottomPadding(),
    )
}
