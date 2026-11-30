package com.woodimension.app.ui

import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Window
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.hypot

/**
 * Experimental: the theme switch. The content of the screen slowly zooms out (the background
 * stays full screen) and blurs; then a thick, glowing, blurred wave crosses the screen over three
 * seconds and turns everything to the new theme, rippling the content it passes through while the
 * blur fades away behind it; then the content settles back to full size.
 *
 * Going from dark to light the wave rises from the bottom edge to the top; going from light to dark
 * it falls from the top edge to the bottom.
 *
 * It works from a picture of the screen taken just before the theme changes. The live screen
 * (already in the new theme) sits underneath; the picture covers everything the wave hasn't reached yet.
 */
@Stable
class ThemeShockwave {
    /** 0 = full screen, 1 = zoomed out. */
    var zoom by mutableFloatStateOf(0f)
        private set

    /** How much of the zoomed-out blur is left: 1 while zooming out, fading to 0 as the wave crosses the screen. */
    var blurAmount by mutableFloatStateOf(0f)
        private set

    /** True when the wave falls from the top (light to dark); false when it rises from the bottom (dark to light). */
    var fromTop by mutableStateOf(false)
        private set

    /** The old screen as it was when the wave started; null when no wave is running. */
    var snapshot by mutableStateOf<ImageBitmap?>(null)
        private set

    /** The wave's size: 0 at the bottom edge to 1 when it has crossed the whole screen. */
    var wave by mutableFloatStateOf(0f)
        private set

    val running: Boolean get() = zoom > 0f || snapshot != null

    /**
     * Plays the whole effect. [switchTheme] is called once, at the moment the wave starts, to
     * switch the real screen to the new theme. It's always called, even if the effect is
     * cancelled or can't take its picture, so the theme never gets stuck on the old one.
     * [towardDark]: the wave falls from the top; otherwise it rises from the bottom.
     */
    suspend fun play(window: Window, towardDark: Boolean, switchTheme: () -> Unit) {
        var applied = false
        try {
            fromTop = towardDark
            // 1. Slowly zoom the content out and blur it.
            blurAmount = 1f
            animate(0f, 1f, animationSpec = tween(1400, easing = FastOutSlowInEasing)) { v, _ -> zoom = v }
            delay(150)
            // 2. A picture of the zoomed-out old screen, then the real screen switches under it.
            //    The new screen starts out just as blurred, and sharpens as the wave crosses it.
            val picture = capture(window)
            if (picture != null) {
                wave = 0f
                snapshot = picture.asImageBitmap()
            }
            switchTheme()
            applied = true
            // 3. The wave, across the screen: the far edge is reached after three seconds (the far
            //    corners a moment later). The blur fades out as it goes.
            if (picture != null) {
                coroutineScope {
                    launch { animate(1f, 0f, animationSpec = tween(BlurFadeMillis, easing = LinearEasing)) { v, _ -> blurAmount = v } }
                    animate(0f, 1f, animationSpec = tween(WaveMillis, easing = WaveEasing)) { v, _ -> wave = v }
                }
            }
        } finally {
            if (!applied) switchTheme()
            snapshot = null
            blurAmount = 0f
            wave = 0f
            // 4. Settle back to full size (or snap, if we were cancelled part way).
            animate(zoom, 0f, animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)) { v, _ -> zoom = v }
        }
    }

    private suspend fun capture(window: Window): Bitmap? {
        val view = window.decorView
        if (view.width <= 0 || view.height <= 0) return null
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        return suspendCancellableCoroutine { continuation ->
            try {
                PixelCopy.request(window, bitmap, { result ->
                    continuation.resume(if (result == PixelCopy.SUCCESS) bitmap else null)
                }, Handler(Looper.getMainLooper()))
            } catch (_: IllegalArgumentException) {
                continuation.resume(null)
            }
        }
    }

    private companion object {
        /**
         * The wave runs until it has covered the far corners, a little further than the top edge.
         * Sized so the top edge is reached at three seconds.
         */
        const val WaveMillis = 3200

        /** The blur is gone a little before the wave finishes, so the last of it is crisp. */
        const val BlurFadeMillis = 3000

        /** Steady, with a gentle start and a gentle stop. */
        val WaveEasing = CubicBezierEasing(0.3f, 0f, 0.7f, 1f)
    }
}

private const val ZoomOutBy = 0.14f
private val ZoomedBlur = 14.dp

/** Half the thickness of the wave's glowing, blurred band. */
private val WaveHalfWidth = 110.dp

/** How far the content is pushed about as the wave passes through it. */
private val WaveRipple = 30.dp

/** Where the wave starts: the middle of the bottom edge, or of the top edge when it falls. */
private fun waveCentre(size: Size, fromTop: Boolean): Offset = Offset(size.width / 2f, if (fromTop) 0f else size.height)

/** How far the wave has grown: from its edge until it covers the far corners. */
private fun waveRadius(size: Size, wave: Float): Float = hypot(size.width / 2f, size.height) * 1.04f * wave

/**
 * Wraps the screens so their content can zoom out, and draws the wave over them. Put it inside the
 * app theme: the background behind the zoomed-out content is the theme's own, so it stays full
 * screen, and the glow takes its colour from the theme the screen is turning into.
 */
@Composable
fun ThemeShockwaveHost(state: ThemeShockwave, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // A pale tint of the theme's accent: light when the screen is turning light, brighter than the dark
    // surfaces when it is turning dark.
    val glow = if (state.fromTop) lerp(scheme.primary, Color.White, 0.45f) else lerp(scheme.primaryContainer, Color.White, 0.55f)
    val ripple = remember { WaveRipples.create() }
    Box(Modifier.fillMaxSize().background(scheme.background)) {
        // The content and the picture of the old screen share one layer, so the ripple bends both.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    renderEffect = null
                    if (state.snapshot != null && state.wave > 0f) {
                        WaveRipples.apply(
                            scope = this,
                            ripple = ripple,
                            centre = waveCentre(size, state.fromTop),
                            radius = waveRadius(size, state.wave),
                            halfWidth = WaveHalfWidth.toPx(),
                            strength = WaveRipple.toPx() * (1f - state.wave * state.wave),
                        )
                    }
                },
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f - ZoomOutBy * state.zoom
                        scaleX = scale
                        scaleY = scale
                    }
                    .then(
                        if (state.blurAmount > 0f && state.zoom > 0f) {
                            Modifier.blur(ZoomedBlur * state.zoom * state.blurAmount, BlurredEdgeTreatment.Unbounded)
                        } else {
                            Modifier
                        },
                    ),
            ) { content() }

            val picture = state.snapshot
            if (picture != null) {
                // The old screen, everywhere the wave hasn't reached yet.
                Canvas(Modifier.fillMaxSize()) {
                    val centre = waveCentre(size, state.fromTop)
                    val reached = Path().apply { addOval(Rect(centre, waveRadius(size, state.wave))) }
                    clipPath(reached, ClipOp.Difference) {
                        drawImage(picture, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    }
                }
            }
        }

        if (state.running) {
            // Touches are ignored while the effect plays.
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                    }
                },
            )
        }
        if (state.snapshot != null && state.wave > 0f) {
            Canvas(Modifier.fillMaxSize()) {
                val centre = waveCentre(size, state.fromTop)
                val radius = waveRadius(size, state.wave)
                // The wave's front: one thick, soft, glowing band with no hard edge. A radial
                // gradient that is clear, then bright, then clear again across the band.
                val half = WaveHalfWidth.toPx()
                val outer = radius + half
                val inner = ((radius - half) / outer).coerceAtLeast(0f)
                val peak = radius / outer
                // Fades away toward the very end so it doesn't sit on the top corners.
                val fade = 1f - state.wave * state.wave * state.wave * state.wave
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            inner to Color.Transparent,
                            (inner + peak) / 2f to glow.copy(alpha = 0.35f * fade),
                            peak to glow.copy(alpha = 0.9f * fade),
                            (peak + 1f) / 2f to glow.copy(alpha = 0.35f * fade),
                            1f to Color.Transparent,
                        ),
                        center = centre,
                        radius = outer,
                    ),
                    radius = outer,
                    center = centre,
                )
            }
        }
    }
}

/**
 * The ripple: content close to the wave's front is pushed back and forth along the wave's
 * direction, so it bends like a wave passing through it. Needs Android 13 or newer (it's a
 * shader); on older phones the wave is just the glow.
 */
private object WaveRipples {
    private const val AGSL = """
        uniform shader content;
        uniform float2 centre;
        uniform float radius;
        uniform float halfWidth;
        uniform float strength;
        half4 main(float2 coord) {
            float2 d = coord - centre;
            float dist = length(d);
            float x = (dist - radius) / halfWidth;
            float falloff = exp(-x * x * 2.0);
            float push = sin(x * 5.0) * falloff * strength;
            float2 dir = d / max(dist, 1.0);
            return content.eval(coord - dir * push);
        }
    """

    private val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun create(): Any? = if (supported) make() else null

    fun apply(scope: GraphicsLayerScope, ripple: Any?, centre: Offset, radius: Float, halfWidth: Float, strength: Float) {
        if (ripple == null || !supported) return
        applyOn33(scope, ripple as RuntimeShader, centre, radius, halfWidth, strength)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun make(): RuntimeShader = RuntimeShader(AGSL)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun applyOn33(scope: GraphicsLayerScope, shader: RuntimeShader, centre: Offset, radius: Float, halfWidth: Float, strength: Float) {
        shader.setFloatUniform("centre", centre.x, centre.y)
        shader.setFloatUniform("radius", radius)
        shader.setFloatUniform("halfWidth", halfWidth)
        shader.setFloatUniform("strength", strength)
        scope.renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}
