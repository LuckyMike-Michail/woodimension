package com.woodimension.app.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.PageTransition
import kotlinx.coroutines.launch

/** What a page is doing in a screen change. */
enum class PageRole { Enter, Exit, PopEnter, PopExit }

/** The physics-based page transitions (the others are plain Compose enter/exit transitions). */
val PageTransition.isPhysics: Boolean
    get() = this == PageTransition.BookFlip || this == PageTransition.DepthStack || this == PageTransition.Expand || this == PageTransition.Living

/**
 * What the navigation is doing right now, set by the nav host as each change starts, and the last place you
 * touched (Expand grows the new screen from there). Plain fields: read once when a change starts, never observed.
 */
object PageMotionState {
    @Volatile var pop: Boolean = false
    /** The last touch, as a fraction of the window (0..1 across, 0..1 down). */
    @Volatile var touch: Offset = Offset(0.5f, 0.5f)
    /** Where each open screen grew from, so it shrinks back into the same spot. */
    val grewFrom = HashMap<String, Offset>()
}

/** Each style's spring: its physics. Damping below 1 overshoots (a settle); stiffness is speed. */
fun pageSpring(style: PageTransition): SpringSpec<Float> = when (style) {
    PageTransition.BookFlip -> spring(dampingRatio = 0.7f, stiffness = 70f)
    PageTransition.DepthStack -> spring(dampingRatio = 0.86f, stiffness = 260f)
    PageTransition.Expand -> spring(dampingRatio = 0.78f, stiffness = 230f)
    PageTransition.Living -> spring(dampingRatio = 0.5f, stiffness = 190f)
    PageTransition.Fade -> spring(dampingRatio = 1f, stiffness = 120f)
    else -> spring(dampingRatio = 0.85f, stiffness = 300f)
}

/**
 * How a page looks part-way through a change. [v] runs 0 (out of view) to 1 (settled), and can overshoot 1 a
 * little on a bouncy spring. Offsets are fractions of the page's size; [shade] darkens the page (0..1).
 */
data class PageLook(
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val scale: Float = 1f,
    val rotationY: Float = 0f,
    val origin: Offset = Offset(0.5f, 0.5f),
    val alpha: Float = 1f,
    val shade: Float = 0f,
    /** 0..1 of the full corner rounding (28 dp). */
    val corner: Float = 0f,
    /** Living: how far each band of the page still has to drop (fractions of the height), top first. */
    val bands: FloatArray? = null,
)

/** The look of [style] for a page in [role] at [v]. [grewFrom] is where Expand grows from (a fraction). */
fun pageLook(style: PageTransition, role: PageRole, v: Float, grewFrom: Offset = Offset(0.5f, 0.5f), rtl: Boolean = false): PageLook {
    val out = (1f - v).coerceAtLeast(-0.2f) // how far from settled (negative while overshooting)
    val hidden = out.coerceIn(0f, 1f)
    val dir = if (rtl) -1f else 1f
    val under = role == PageRole.Exit || role == PageRole.PopEnter
    return when (style) {
        PageTransition.BookFlip -> if (under) {
            PageLook(scale = 1f - 0.03f * hidden, shade = 0.3f * hidden)
        } else {
            // The page on top turns around the spine: edge-on (90°) when hidden, flat when settled, a few degrees
            // past flat while the spring settles. It darkens as it turns away from the light.
            PageLook(
                rotationY = (-90f * out * dir).coerceIn(-90f, 90f),
                origin = Offset(if (rtl) 1f else 0f, 0.5f),
                shade = 0.45f * hidden,
            )
        }
        PageTransition.DepthStack -> if (under) {
            PageLook(scale = 1f - 0.08f * hidden, shade = 0.35f * hidden, corner = hidden)
        } else {
            PageLook(translationX = out * dir, corner = hidden.coerceAtMost(0.6f))
        }
        PageTransition.Expand -> if (under) {
            PageLook(scale = 1f - 0.05f * hidden, shade = 0.3f * hidden)
        } else {
            PageLook(scale = 0.12f + 0.88f * v, origin = grewFrom, alpha = (v * 2.5f).coerceIn(0f, 1f), corner = hidden)
        }
        PageTransition.Living -> when (role) {
            PageRole.Enter, PageRole.PopEnter -> {
                val drop = if (role == PageRole.Enter) 0.14f else 0.06f
                // Five bands, each starting a little after the one above, all on the same bouncy spring.
                val bands = FloatArray(LIVING_BANDS) { i ->
                    val local = ((v * 1.6f) - i * 0.15f).coerceAtMost(v.coerceAtLeast(1f)).coerceAtLeast(0f)
                    drop * (1f - local).coerceAtLeast(-0.25f)
                }
                PageLook(alpha = (v * 2f).coerceIn(0f, 1f), bands = bands)
            }
            PageRole.Exit -> PageLook(translationY = -0.04f * hidden, alpha = v.coerceIn(0f, 1f))
            PageRole.PopExit -> PageLook(translationY = 0.06f * hidden, alpha = v.coerceIn(0f, 1f))
        }
        // The plain styles, for the demos on the Animations screen.
        PageTransition.Fade -> PageLook(alpha = v.coerceIn(0f, 1f))
        PageTransition.Zoom -> PageLook(scale = if (under) 1f + 0.06f * hidden else 0.9f + 0.1f * v, alpha = v.coerceIn(0f, 1f))
        PageTransition.Slide -> if (under) PageLook(translationX = -0.25f * hidden * dir, alpha = 0.4f + 0.6f * v.coerceIn(0f, 1f))
            else PageLook(translationX = out * dir)
    }
}

const val LIVING_BANDS = 5

/** Draws a page with [look] (read every frame, so the page itself never recomposes while it moves). */
fun Modifier.pageLayer(look: () -> PageLook): Modifier = this
    .graphicsLayer {
        val l = look()
        translationX = l.translationX * size.width
        translationY = l.translationY * size.height
        scaleX = l.scale
        scaleY = l.scale
        rotationY = l.rotationY
        cameraDistance = 14f * density
        transformOrigin = TransformOrigin(l.origin.x, l.origin.y)
        alpha = l.alpha
        val corner = l.corner * 28.dp.toPx()
        shape = if (corner > 0.5f) RoundedCornerShape(corner) else RectangleShape
        clip = corner > 0.5f
        shadowElevation = if (l.translationX != 0f || l.corner > 0f) 12.dp.toPx() else 0f
    }
    .drawWithContent {
        val l = look()
        val bands = l.bands
        if (bands == null) {
            drawContent()
        } else {
            val h = size.height / bands.size
            bands.forEachIndexed { i, drop ->
                clipRect(top = i * h, bottom = (i + 1) * h) { translate(top = drop * size.height) { this@drawWithContent.drawContent() } }
            }
        }
        if (l.shade > 0.001f) drawRect(Color.Black.copy(alpha = l.shade.coerceIn(0f, 1f)))
    }

/**
 * A screen in the nav host, moving the physics way. The motion is part of the screen change itself, so it also
 * follows your finger during a back gesture. [key] identifies the screen (its back-stack entry).
 */
@Composable
fun AnimatedVisibilityScope.PhysicsPage(style: PageTransition, key: String, content: @Composable () -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val entering = transition.targetState == EnterExitState.Visible
    // Which way this change goes is read once, when it starts.
    val role = remember(entering) {
        val pop = PageMotionState.pop
        when {
            entering && pop -> PageRole.PopEnter
            entering -> PageRole.Enter
            pop -> PageRole.PopExit
            else -> PageRole.Exit
        }
    }
    val grewFrom = remember(key) { PageMotionState.touch.also { PageMotionState.grewFrom[key] = it } }
    val v by transition.animateFloat(transitionSpec = { pageSpring(style) }, label = "page") { if (it == EnterExitState.Visible) 1f else 0f }

    // Living: the page leans a little with fast scrolling, then settles.
    val lean = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val leaning = remember(style) {
        if (style != PageTransition.Living) null else object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val target = (consumed.y * 0.06f).coerceIn(-4f, 4f)
                scope.launch { lean.animateTo(target, spring(0.6f, 500f)) }
                return Offset.Zero
            }
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                lean.animateTo(0f, spring(0.4f, 160f))
                return Velocity.Zero
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .then(if (leaning != null) Modifier.nestedScroll(leaning).graphicsLayer { rotationX = lean.value; cameraDistance = 14f * density } else Modifier)
            .pageLayer { pageLook(style, role, v, PageMotionState.grewFrom[key] ?: grewFrom, rtl) },
    ) { content() }
}
