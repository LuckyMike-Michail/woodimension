package com.woodimension.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.woodimension.app.designsystem.component.BrandMark
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalAmbientMotion
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.NavMotion
import com.woodimension.app.designsystem.theme.isPerformanceMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** How long the progress line takes to slide to the next step. */
private const val ProgressSlideMillis = 650

/**
 * The staged opening on first launch (as on Woodimension Web): the logo and its shape, then the
 * title, the text, the progress line from the top and finally Next. Skip is there from the start.
 */
private object IntroStage {
    const val TitleMillis = 1_000L
    const val BodyMillis = 2_000L
    const val ProgressMillis = 2_000L
    const val NextMillis = 3_000L

    /** How the title, text and progress line come in. */
    const val RiseMillis = 700

    /** A tap, swipe or key brings everything still hidden in this quickly. */
    const val HurryMillis = 300

    /** How far the title, text and Next rise, and the progress line drops, as they appear. */
    val Rise = 18.dp
    val Drop = 28.dp
}

/** How far the Back button travels from the bottom-left corner as it fades in. */
private val BackFromX = (-28).dp
private val BackFromY = 22.dp

/** Visibility (0 to 1) of each part of the staged opening. All 1 when it isn't staged. */
@Stable
private class IntroReveal(staged: Boolean) {
    private val start = if (staged) 0f else 1f
    val logo = Animatable(start)
    val title = Animatable(start)
    val body = Animatable(start)
    val progress = Animatable(start)
    val next = Animatable(start)

    /** True once a tap, swipe or key has asked for everything at once (or it isn't staged). */
    var hurried by mutableStateOf(!staged)
}

/** One page of the introduction. */
private data class IntroPage(
    val title: String,
    val body: String,
    val icon: ImageVector,
    val shape: RoundedPolygon,
    /** Shows the Woodimension mark instead of the icon. */
    val brand: Boolean = false,
    val tone: @Composable () -> Pair<Color, Color>,
)

private val Pages: List<IntroPage> by lazy {
    listOf(
        IntroPage(
            "Welcome to Woodimension",
            "Your companion for personalised wooden pieces: keychains, bookmarks, coasters and more, cut and engraved to order.",
            Icons.Rounded.Forest,
            MaterialShapes.Cookie9Sided,
            brand = true,
        ) { MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer },
        IntroPage(
            "Explore real wooden products",
            "Browse the catalogue to see what Woodimension makes, which woods are available and where prices start.",
            Icons.Rounded.Storefront,
            MaterialShapes.Clover4Leaf,
        ) { MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer },
        IntroPage(
            "Personalise it in Creative Studio",
            "Choose the wood, shape, text, font and pattern, and watch your design update live. Designs are saved on your phone.",
            Icons.Rounded.Brush,
            MaterialShapes.Flower,
        ) { MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer },
        IntroPage(
            "Register pieces, unlock badges",
            "Add the pieces you own with the code on their certificate, and earn badges for creating, learning and exploring. No streaks, no pressure.",
            Icons.Rounded.EmojiEvents,
            MaterialShapes.Sunny,
        ) { MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer },
        IntroPage(
            "Make the app yours",
            "Pick colours, light or dark, pure black, the navigation bar, text size, reduced motion and more in Profile › Appearance.",
            Icons.Rounded.Palette,
            MaterialShapes.SoftBurst,
        ) { MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer },
    )
}

/**
 * The welcome tour: five short pages with Material 3 Expressive shapes, a progress indicator
 * and springy paging. "Skip" is always available. Shown automatically once, on the first launch
 * of a fresh install, and again whenever the user picks Profile › Replay introduction.
 *
 * Respects Reduce motion (no spinning or scaling, instant page changes) and Performance mode.
 *
 * [staged] (first launch only) builds the first page up one piece at a time: the logo, the title
 * after 1 s, the text and the progress line after 2 s, and Next after 3 s. Skip is there
 * from the start, and any tap, swipe or key shows everything at once. Reduce motion and a
 * replay from Profile show it all straight away.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit, modifier: Modifier = Modifier, staged: Boolean = false) {
    val pager = rememberPagerState { Pages.size }
    val scope = rememberCoroutineScope()
    val haptics = rememberWoodHaptics()
    val reduced = LocalReducedMotion.current
    val last = pager.currentPage == Pages.lastIndex
    val reveal = remember { IntroReveal(staged && !reduced) }

    LaunchedEffect(reveal.hurried) {
        val parts = listOf(reveal.logo, reveal.title, reveal.body, reveal.progress, reveal.next)
        if (reveal.hurried) {
            parts.forEach { part -> launch { part.animateTo(1f, tween(IntroStage.HurryMillis)) } }
            return@LaunchedEffect
        }
        launch { reveal.logo.animateTo(1f, NavMotion.pill) }
        val rise = tween<Float>(IntroStage.RiseMillis, easing = EaseOutCubic)
        launch { delay(IntroStage.TitleMillis); reveal.title.animateTo(1f, rise) }
        launch { delay(IntroStage.BodyMillis); reveal.body.animateTo(1f, rise) }
        launch { delay(IntroStage.ProgressMillis); reveal.progress.animateTo(1f, rise) }
        launch { delay(IntroStage.NextMillis); reveal.next.animateTo(1f, NavMotion.pill) }
    }
    fun hurry() {
        if (!reveal.hurried) reveal.hurried = true
    }

    fun goTo(page: Int) {
        scope.launch { if (reduced) pager.scrollToPage(page) else pager.animateScrollToPage(page) }
    }

    // Back steps through the pages; on the first page it leaves as usual.
    BackHandler(enabled = pager.currentPage > 0) { goTo(pager.currentPage - 1) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            // Watches every touch without taking it, so swipes and buttons still work.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        hurry()
                    }
                }
            }
            .onPreviewKeyEvent { hurry(); false },
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Slides (0.65 s, easing in and out) to the page you're heading for, starting as
                // soon as you tap Next or Back or let go of a swipe, instead of jumping there.
                // Reduce motion keeps it instant.
                val progress by animateFloatAsState(
                    targetValue = (pager.targetPage + 1f) / Pages.size,
                    animationSpec = if (reduced) snap() else tween(ProgressSlideMillis, easing = FastOutSlowInEasing),
                    label = "introProgress",
                )
                val description = "Step ${pager.currentPage + 1} of ${Pages.size}"
                val indicatorModifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        val p = reveal.progress.value
                        alpha = p
                        translationY = -IntroStage.Drop.toPx() * (1f - p)
                    }
                    .semantics { contentDescription = description }
                if (reduced || isPerformanceMode) {
                    LinearProgressIndicator(progress = { progress }, modifier = indicatorModifier)
                } else {
                    // The wave stops travelling 10 s after the last touch (to save battery) and
                    // carries on at the next one.
                    val wavelength = WavyProgressIndicatorDefaults.LinearDeterminateWavelength
                    LinearWavyProgressIndicator(
                        progress = { progress },
                        modifier = indicatorModifier,
                        wavelength = wavelength,
                        waveSpeed = if (LocalAmbientMotion.current) wavelength else 0.dp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        haptics.click()
                        onFinish()
                    },
                    // Hidden on the last page, where "Get started" does the same.
                    enabled = !last,
                    modifier = Modifier.graphicsLayer { alpha = if (last) 0f else 1f },
                ) { Text("Skip") }
            }

            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                beyondViewportPageCount = 1,
            ) { index ->
                // How far this page is from the centre (0 = fully showing), for the parallax.
                val offset = { (pager.currentPage - index) + pager.currentPageOffsetFraction }
                IntroPageContent(Pages[index], offset, reveal.takeIf { index == 0 })
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Back fades in from the bottom-left corner when you move on, settling with a
                // small bounce, and slips back out on the first page.
                val backShown = pager.currentPage > 0
                val backAlpha by animateFloatAsState(
                    targetValue = if (backShown) 1f else 0f,
                    animationSpec = when {
                        reduced -> snap()
                        backShown -> tween(300, easing = EaseOutCubic)
                        else -> tween(200, easing = FastOutLinearInEasing)
                    },
                    label = "introBackAlpha",
                )
                val backAway by animateFloatAsState(
                    targetValue = if (backShown) 0f else 1f,
                    animationSpec = when {
                        reduced -> snap()
                        backShown -> NavMotion.pill
                        else -> tween(250, easing = FastOutLinearInEasing)
                    },
                    label = "introBackOffset",
                )
                TextButton(
                    onClick = {
                        haptics.tick()
                        goTo(pager.currentPage - 1)
                    },
                    enabled = backShown,
                    modifier = Modifier.graphicsLayer {
                        alpha = backAlpha
                        translationX = BackFromX.toPx() * backAway
                        translationY = BackFromY.toPx() * backAway
                    },
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Back")
                }
                Spacer(Modifier.weight(1f))
                AnimatedContent(
                    targetState = last,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "introNext",
                    modifier = Modifier.graphicsLayer {
                        val p = reveal.next.value
                        alpha = p.coerceIn(0f, 1f)
                        translationY = IntroStage.Rise.toPx() * (1f - p)
                    },
                ) { isLast ->
                    ExpressiveButton(
                        text = if (isLast) "Get started" else "Next",
                        icon = if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                        large = true,
                        onClick = {
                            // Ignore taps while it's still appearing (the tap shows it instead).
                            if (reveal.next.value < 0.9f) return@ExpressiveButton
                            haptics.click()
                            if (isLast) onFinish() else goTo(pager.currentPage + 1)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun IntroPageContent(page: IntroPage, offset: () -> Float, reveal: IntroReveal? = null) {
    val reduced = LocalReducedMotion.current
    val (container, content) = page.tone()
    // The shape turns slowly while the page is showing (not with Reduce motion, in Performance
    // mode, or once the app is idle).
    val spinning = !reduced && !isPerformanceMode && LocalAmbientMotion.current
    val angle = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        if (!spinning) return@LaunchedEffect
        while (true) {
            angle.animateTo(angle.value + 360f, tween(24_000, easing = LinearEasing))
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Smaller art on short screens (landscape, large text) so the words always fit.
        val art = (minOf(maxWidth, maxHeight) * 0.5f).coerceIn(120.dp, 240.dp)
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                Modifier
                    .size(art)
                    .graphicsLayer {
                        if (!reduced) {
                            val distance = abs(offset()).coerceAtMost(1f)
                            val scale = 1f - 0.3f * distance
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - 0.5f * distance
                        }
                        // Staged opening: the logo and shape spin and grow in.
                        if (reveal != null) {
                            val p = reveal.logo.value
                            val grow = 0.6f + 0.4f * p
                            scaleX *= grow
                            scaleY *= grow
                            alpha *= p.coerceIn(0f, 1f)
                            rotationZ = -20f * (1f - p)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = angle.value }
                        .clip(page.shape.toShape())
                        .background(container),
                )
                if (page.brand) {
                    BrandMark(size = art * 0.5f)
                } else {
                    Icon(page.icon, contentDescription = null, tint = content, modifier = Modifier.size(art * 0.36f))
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .graphicsLayer { reveal?.title?.value?.let { p -> alpha = p; translationY = IntroStage.Rise.toPx() * (1f - p) } }
                        .semantics { heading() },
                )
                Text(
                    page.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .heightIn(min = 72.dp)
                        .graphicsLayer { reveal?.body?.value?.let { p -> alpha = p; translationY = IntroStage.Rise.toPx() * (1f - p) } },
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
