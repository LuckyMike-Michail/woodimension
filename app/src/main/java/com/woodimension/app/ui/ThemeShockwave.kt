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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.toArgb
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
 * stays full screen) and blurs; then the new theme spreads across the screen like a drop landing in a
 * pond: a train of rings, each weaker than the one before, bends the content as it passes, their crests
 * catch a soft light that fades as they spread, and the old screen melts into the new one behind the
 * front (no edge anywhere). The blur fades away behind it; then the content settles back to full size.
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
        const val WaveMillis = 4000

        /** The blur is gone a little before the wave finishes, so the last of it is crisp. */
        const val BlurFadeMillis = 3400

        /** Steady, with a gentle start and a gentle stop. */
        val WaveEasing = CubicBezierEasing(0.3f, 0f, 0.7f, 1f)
    }
}

private const val ZoomOutBy = 0.14f
private val ZoomedBlur = 14.dp

/** The distance from one ring to the next. */
private val RingSpacing = 80.dp

/** How wide the band is where the old screen melts into the new one, behind the front. */
private val MeltWidth = 220.dp

/** How far the first ring bends the content (the ones behind it bend it less). */
private val RippleDepth = 22.dp

/** Where the wave starts: the middle of the bottom edge, or of the top edge when it falls. */
private fun waveCentre(size: Size, fromTop: Boolean): Offset = Offset(size.width / 2f, if (fromTop) 0f else size.height)

/**
 * How far the front has spread: from its edge until it, and the melting band and rings behind it, have
 * passed the far corners, so nothing of the old screen is left when it ends.
 */
private fun waveRadius(size: Size, wave: Float, trail: Float): Float = (hypot(size.width / 2f, size.height) + trail) * wave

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
    // The light the ripples' crests catch: the theme's accent, pale enough to glow on the dark screen and
    // strong enough to show on the light one.
    val glow = if (state.fromTop) lerp(scheme.primary, Color.White, 0.45f) else lerp(scheme.primary, Color.White, 0.5f)
    val ripple = remember { WaveRipples.create() }
    Box(Modifier.fillMaxSize().background(scheme.background)) {
        // The content and the picture of the old screen share one layer, so the ripple bends both.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    renderEffect = null
                    val picture = state.snapshot
                    // From the moment the picture is taken, not only once the wave moves: the theme underneath
                    // has already changed, and until the wave starts the picture is all that may show (otherwise
                    // the new theme flashes up for a few frames).
                    if (picture != null) {
                        // The rings settle as they spread: deep and bright at first, calm by the far edge.
                        val calm = 1f - state.wave * state.wave
                        WaveRipples.apply(
                            scope = this, ripple = ripple, old = picture,
                            centre = waveCentre(size, state.fromTop),
                            radius = waveRadius(size, state.wave, trail(this)),
                            spacing = RingSpacing.toPx(), melt = MeltWidth.toPx(),
                            depth = RippleDepth.toPx() * (0.35f + 0.65f * calm), light = 0.2f + 0.8f * calm, glow = glow,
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
            // With the ripple shader the old screen is melted into the new one inside it. Without it (before
            // Android 13): the old screen, fading out softly across the band behind the front.
            if (picture != null && !WaveRipples.supported) {
                Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                    val centre = waveCentre(size, state.fromTop)
                    val melt = MeltWidth.toPx()
                    val radius = waveRadius(size, state.wave, melt)
                    drawImage(picture, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    if (radius > 0f) {
                        val start = ((radius - melt) / radius).coerceAtLeast(0f)
                        drawRect(
                            Brush.radialGradient(0f to Color.Transparent, start to Color.Transparent, 1f to Color.Black, center = centre, radius = radius),
                            blendMode = BlendMode.DstIn,
                        )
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
        if (state.snapshot != null && state.wave > 0f && !WaveRipples.supported) {
            // Before Android 13: a few soft rings of light, each fainter than the one before, fading as they spread.
            Canvas(Modifier.fillMaxSize()) {
                val centre = waveCentre(size, state.fromTop)
                val spacing = RingSpacing.toPx()
                val radius = waveRadius(size, state.wave, MeltWidth.toPx())
                val calm = 1f - state.wave * state.wave
                for (ring in 0 until 4) {
                    val r = radius - ring * spacing
                    if (r <= 0f) break
                    val half = spacing * 0.45f
                    val outer = r + half
                    val inner = ((r - half) / outer).coerceAtLeast(0f)
                    val alpha = 0.5f * calm * (1f - ring / 4f) * (1f - ring / 4f)
                    drawCircle(
                        Brush.radialGradient(
                            0f to Color.Transparent, inner to Color.Transparent, (r / outer) to glow.copy(alpha = alpha), 1f to Color.Transparent,
                            center = centre, radius = outer,
                        ),
                        radius = outer, center = centre,
                    )
                }
            }
        }
    }
}

/** How far behind the front the melting band and the rings reach, so the wave can run until they've passed. */
private fun trail(density: androidx.compose.ui.unit.Density): Float = with(density) { MeltWidth.toPx() + RingSpacing.toPx() }

/**
 * The ripple, like a drop landing in a pond, in one shader (Android 13 or newer):
 * - a train of rings behind the front, each weaker than the one before, bends the content outward
 *   and back as it passes;
 * - each ring's crest catches a soft light that fades towards the rings behind it;
 * - the old screen (a picture) melts into the new one across a wide band behind the front, so there's
 *   no edge anywhere.
 */
private object WaveRipples {
    private const val AGSL = """
        uniform shader content;
        uniform shader old;
        uniform float2 centre;
        uniform float radius;
        uniform float spacing;
        uniform float melt;
        uniform float depth;
        uniform float light;
        layout(color) uniform half4 glow;
        half4 main(float2 coord) {
            float2 d = coord - centre;
            float dist = length(d);
            float2 dir = d / max(dist, 1.0);
            // How far behind the front this point is (negative: the front hasn't reached it yet).
            float behind = radius - dist;
            // The rings, as on a pond: the first one at the front is faint, they swell just behind it, then die
            // away ring by ring. Nothing starts sharply, so there's no line at the front.
            float rise = smoothstep(-0.6 * spacing, 1.4 * spacing, behind);
            float settle = exp(-max(behind, 0.0) / (spacing * 3.2));
            // Calm right where the drop lands (rings there would bunch up into a sharp point).
            float train = rise * settle * smoothstep(0.0, spacing * 1.5, dist);
            float phase = behind / spacing * 6.2831853;
            float height = sin(phase) * train;
            float slope = cos(phase) * train;
            float2 at = coord - dir * height * depth;
            // The old screen melts into the new one across the band behind the front.
            float m = smoothstep(0.0, melt, behind);
            half4 colour = mix(old.eval(at), content.eval(at), m);
            // Light on the crests: wide and soft, and broken into streaks that fade in and out along each ring
            // (as light catches water), drifting from ring to ring. Spaced along the ring's length, not by
            // angle, so they never bunch into spokes near the middle.
            float along = atan(d.y, d.x) * dist;
            float streaks = 0.5 + 0.5 * sin(along / (spacing * 0.9) + behind / spacing * 2.3);
            streaks = streaks * (0.55 + 0.45 * sin(along / (spacing * 2.6) - behind / spacing * 1.1));
            float crest = 0.5 + 0.5 * slope / max(train, 0.0001);
            float shine = crest * crest * crest * train * streaks * light;
            colour.rgb = mix(colour.rgb, glow.rgb, clamp(shine * 0.9, 0.0, 0.6));
            // A faint shade on the far side of each crest, so the rings read as water rather than stripes.
            float trough = 0.5 - 0.5 * slope / max(train, 0.0001);
            colour.rgb *= 1.0 - trough * trough * trough * train * light * 0.18;
            return colour;
        }
    """

    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun create(): Any? = if (supported) make() else null

    fun apply(
        scope: GraphicsLayerScope, ripple: Any?, old: ImageBitmap, centre: Offset, radius: Float,
        spacing: Float, melt: Float, depth: Float, light: Float, glow: Color,
    ) {
        if (ripple == null || !supported) return
        applyOn33(scope, ripple as RuntimeShader, old, centre, radius, spacing, melt, depth, light, glow)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun make(): RuntimeShader = RuntimeShader(AGSL)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun applyOn33(
        scope: GraphicsLayerScope, shader: RuntimeShader, old: ImageBitmap, centre: Offset, radius: Float,
        spacing: Float, melt: Float, depth: Float, light: Float, glow: Color,
    ) {
        // The picture of the old screen, stretched to the layer (it's the size of the window).
        val bitmap = old.asAndroidBitmap()
        val picture = android.graphics.BitmapShader(bitmap, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP)
        picture.setLocalMatrix(android.graphics.Matrix().apply { setScale(scope.size.width / bitmap.width, scope.size.height / bitmap.height) })
        shader.setInputShader("old", picture)
        shader.setFloatUniform("centre", centre.x, centre.y)
        shader.setFloatUniform("radius", radius)
        shader.setFloatUniform("spacing", spacing)
        shader.setFloatUniform("melt", melt)
        shader.setFloatUniform("depth", depth)
        shader.setFloatUniform("light", light)
        shader.setColorUniform("glow", glow.toArgb())
        scope.renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}
