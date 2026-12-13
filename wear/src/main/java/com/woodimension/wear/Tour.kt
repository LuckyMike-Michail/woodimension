package com.woodimension.wear

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.HorizontalPageIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class TourPage(val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String, val text: String, val showsRing: Boolean = false)

private val TourPages = listOf(
    TourPage(Icons.Rounded.Watch, "Welcome", "Woodimension on your wrist: your orders, designs, collection, news and the Shop, straight from your phone."),
    TourPage(Icons.Rounded.ViewCarousel, "The ring", "Tap the half ring at the bottom to jump between Home, Collection, Discover, Shop and Settings, like the phone app's tabs. It slides away while you scroll.", showsRing = true),
    TourPage(Icons.Rounded.QrCode2, "Orders and pickup", "Open My orders from Home to follow each order step by step. When one is ready, open its pickup code and show it at the counter."),
    TourPage(Icons.Rounded.Inventory2, "Your collection", "Every piece you've registered, with its passport details and serial number."),
    TourPage(Icons.Rounded.Watch, "On your watch face", "Add the Woodimension tile, or the order complication on your watch face, for a glance at your latest order."),
    TourPage(Icons.Rounded.Palette, "Make it yours", "Pick colours and text size in Settings, or let your watch match your phone."),
)

/**
 * The welcome tour, offered once after the first pairing (and any time from Settings). Swipe between pages (the
 * Material 3 Expressive pager: pages shrink a little as they leave); each page scrolls if the text is large, and the
 * last one offers the hands-on navigation guide, with Start on the edge button.
 */
@Composable
fun TourScreen(onDone: (startGuide: Boolean) -> Unit) {
    val pages = TourPages.size + 1
    val pager = rememberPagerState { pages }
    val scope = rememberCoroutineScope()
    // The page dots step aside on the ring page and the last page, where the ring or the edge button has the bottom edge.
    val ringPage = TourPages.indexOfFirst { it.showsRing }
    val dots by androidx.compose.animation.core.animateFloatAsState(if (pager.currentPage == ringPage || pager.currentPage == pages - 1) 0f else 1f, label = "tourDots")
    androidx.wear.compose.material3.HorizontalPagerScaffold(
        pagerState = pager,
        pageIndicator = { HorizontalPageIndicator(pagerState = pager, modifier = Modifier.graphicsLayer { alpha = dots }) },
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            androidx.wear.compose.material3.AnimatedPage(pageIndex = page, pagerState = pager) {
                val p = TourPages.getOrNull(page)
                Box(Modifier.fillMaxSize()) {
                    TourPageColumn(bottom = when { p?.showsRing == true -> 76.dp; p == null -> 64.dp; else -> 30.dp }) {
                        if (p != null) {
                            if (!p.showsRing) {
                                HeroIcon(p.icon, key = pager.currentPage == page)
                                Spacer(Modifier.height(8.dp))
                            }
                            Text(p.title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                            Spacer(Modifier.height(4.dp))
                            Text(p.text, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (page < TourPages.size - 1) {
                                Spacer(Modifier.height(6.dp))
                                CompactButton(onClick = { scope.launch { pager.animateScrollToPage(page + 1) } }, label = { Text("Next") })
                            }
                        } else {
                            HeroIcon(Icons.Rounded.CheckCircle, key = pager.currentPage == page)
                            Spacer(Modifier.height(6.dp))
                            Text("You're all set", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                            Spacer(Modifier.height(6.dp))
                            Button(onClick = { onDone(true) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.filledTonalButtonColors(), icon = { Icon(Icons.Rounded.Explore, contentDescription = null) }, label = { Text("Try the gestures") })
                        }
                    }
                    if (p == null) {
                        // The main way on: Start, curved along the bottom edge.
                        Box(Modifier.align(Alignment.BottomCenter)) { WatchEdgeButton("Start") { onDone(false) } }
                    }
                    if (p?.showsRing == true) {
                        // The real ring, full size where it lives, walking through its stops by itself.
                        var demo by remember { mutableIntStateOf(0) }
                        LaunchedEffect(pager.currentPage == page) {
                            while (pager.currentPage == page) { kotlinx.coroutines.delay(900); demo = (demo + 1) % RingDestination.entries.size }
                        }
                        RingNav(RingDestination.entries[demo], visible = true, onSelect = { demo = it.ordinal })
                    }
                }
            }
        }
    }
}

/**
 * One tour page's text, centred when it fits and scrolling (with the scroll indicator) when the text is large.
 * The scrolling area stops [bottom] above the edge of the screen, so nothing runs under the page dots, the ring or
 * the edge button.
 */
@Composable
private fun TourPageColumn(bottom: androidx.compose.ui.unit.Dp, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val scroll = androidx.compose.foundation.rememberScrollState()
    androidx.wear.compose.material3.ScreenScaffold(scrollState = scroll) { _ ->
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = bottom)) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(scroll).heightIn(min = maxHeight)
                    .padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                content = content,
            )
        }
    }
}

/**
 * A hands-on guide to getting around: tap the ring, scroll with the crown or bezel, then swipe right to go back
 * (which also closes the guide). Each step waits until it's been done, with a little tick when it is.
 */
@Composable
fun GuideScreen(onFinished: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    fun next() {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        step++
    }
    val reduce = LocalWatchReduceMotion.current
    AnimatedContent(
        targetState = step,
        transitionSpec = { if (reduce) fadeIn() togetherWith fadeOut() else (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
        label = "guideStep",
    ) { s ->
        when (s) {
            0 -> GuideTapRing(onDone = ::next, onSkip = onFinished)
            1 -> GuideScroll(onDone = ::next, onSkip = onFinished)
            else -> GuideSwipeBack(onFinished)
        }
    }
}

@Composable
private fun GuideTop(step: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { i ->
                Box(Modifier.size(6.dp).background(if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape))
            }
        }
        Spacer(Modifier.height(6.dp))
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(text, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun GuideTapRing(onDone: () -> Unit, onSkip: () -> Unit) {
    var selected by remember { mutableStateOf(RingDestination.Home) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(top = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            GuideTop(0, Icons.Rounded.TouchApp, "Tap the ring", "Tap Shop on the ring below.")
            CompactButton(onClick = onSkip, colors = ButtonDefaults.outlinedButtonColors(), label = { Text("Skip guide") })
        }
        RingNav(selected, visible = true, onSelect = { d ->
            selected = d
            if (d == RingDestination.Shop) onDone()
        })
    }
}

@Composable
private fun GuideScroll(onDone: () -> Unit, onSkip: () -> Unit) {
    val state = rememberTransformingLazyColumnState()
    val haptics = LocalWatchHaptics.current
    // Done once the list has moved a little: by the crown or bezel, or by swiping up.
    LaunchedEffect(state) {
        snapshotFlow { state.canScrollBackward }.first { it }
        onDone()
    }
    TransformingLazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 30.dp, bottom = 40.dp, start = 12.dp, end = 12.dp),
        rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(state, hapticFeedbackEnabled = haptics),
    ) {
        item { GuideTop(1, Icons.Rounded.Swipe, "Scroll", "Turn the bezel or crown, or swipe up.") }
        items(8) { i ->
            Box(
                Modifier.fillMaxWidth().padding(vertical = 2.dp).height(34.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, androidx.compose.foundation.shape.RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) { Text("Item ${i + 1}", style = MaterialTheme.typography.labelMedium) }
        }
        item { CompactButton(onClick = onSkip, colors = ButtonDefaults.outlinedButtonColors(), label = { Text("Skip guide") }) }
    }
}

@Composable
private fun GuideSwipeBack(onFinished: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuideTop(2, Icons.Rounded.SwipeRight, "Swipe right to go back", "From any screen, swipe from the left edge to the right to go back. Try it now: it finishes the guide.")
            Spacer(Modifier.height(6.dp))
            CompactButton(onClick = onFinished, label = { Text("Done") })
        }
    }
}
