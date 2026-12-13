package com.woodimension.wear

import kotlinx.coroutines.launch
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.woodimension.shared.watch.WatchOrderGroup

class MainActivity : ComponentActivity() {
    /** Set when the tile's "Pickup code" button opened the app. */
    private var openPickup by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openPickup = intent.wantsPickup()
        // Light mode: the window behind the app is light too, so there's no black flash on opening or swiping back.
        val phoneLook = WatchStore.get(this).state.value.snapshot?.appearance
        if (EffectiveAppearance.of(WatchSettingsStore.get(this).settings.value, phoneLook).light) {
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(WatchPalettes.LIGHT_BACKGROUND))
        }
        setContent { WoodimensionWatch(openPickup) { openPickup = false } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.wantsPickup()) openPickup = true
    }

    private fun Intent?.wantsPickup() = this?.getStringExtra(EXTRA_OPEN) == OPEN_PICKUP

    companion object {
        const val EXTRA_OPEN = "open"
        const val OPEN_PICKUP = "pickup"
    }
}

@Composable
fun WoodimensionWatch(openPickup: Boolean, onPickupOpened: () -> Unit) {
    val context = LocalContext.current
    val store = remember { WatchStore.get(context) }
    val settingsStore = remember { WatchSettingsStore.get(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val appearance = EffectiveAppearance.of(settings, state.snapshot?.appearance)
    WoodimensionWatchTheme(appearance) {
        AppScaffold(timeText = { ClockOrScreenName(enabled = settings.screenName && state.paired) }) {
            if (!state.paired) {
                PairScreen(state)
            } else {
                // Every time the app is opened or comes back: ask the phone for the latest copy, in case one was
                // missed while the watch was asleep.
                androidx.lifecycle.compose.LifecycleResumeEffect(state.pairedPhone) {
                    val job = kotlinx.coroutines.MainScope().launch { PhoneLink.requestSync(context) }
                    onPauseOrDispose { job.cancel() }
                }
                LaunchedEffect(state.pairedPhone) {
                    PhoneLink.refreshPhoneName(context)
                }
                val nav = rememberSwipeDismissableNavController()
                // The tile's Pickup code button: straight to the code of the order that's ready.
                // The copy is read from the watch at start, so with no copy (or nothing ready) this just opens the
                // app, rather than jumping to a code later on.
                LaunchedEffect(openPickup) {
                    if (!openPickup) return@LaunchedEffect
                    val ready = state.snapshot?.orders?.firstOrNull { it.group == WatchOrderGroup.Ready && it.pickupCode != null }
                    if (ready != null) nav.navigate(route("qr", ready.key)) { launchSingleTop = true }
                    onPickupOpened()
                }
                WatchNavHost(nav, state, settings, settingsStore, appearance)
            }
        }
    }
}

@Composable
private fun WatchNavHost(nav: NavHostController, state: WatchState, settings: WatchSettings, settingsStore: WatchSettingsStore, appearance: EffectiveAppearance) {
    val snapshot = state.snapshot
    fun key(e: androidx.navigation.NavBackStackEntry): String? = e.arguments?.getString("k")
    // Pages opened on top keep their first copy of anything passed in, so each reads the settings and the phone's
    // copy live (a choice made on the page shows straight away).
    val store = WatchStore.get(androidx.compose.ui.platform.LocalContext.current)
    @Composable fun liveSettings(): WatchSettings = settingsStore.settings.collectAsStateWithLifecycle().value
    @Composable fun liveState(): WatchState = store.state.collectAsStateWithLifecycle().value
    @Composable fun liveAppearance(): EffectiveAppearance = EffectiveAppearance.of(liveSettings(), liveState().snapshot?.appearance)
    // After the first pairing, the tour comes first (once).
    val start = remember { if (settings.tourSeen) "home" else "tour" }
    SwipeDismissableNavHost(navController = nav, startDestination = start) {
        // The five main screens are one page with one ring: only the content changes, and the bubble springs along
        // the ring to the new tab. Details (an order, a piece, settings pages) open on top as before.
        composable("home") {
            val settings = liveSettings()
            val state = liveState()
            val snapshot = state.snapshot
            val appearance = liveAppearance()
            val tabs: @Composable (RingDestination, (RingDestination) -> Unit) -> Unit = { tab, onRing ->
                when (tab) {
                    RingDestination.Home -> HomeScreen(state, settings, settingsStore, onOpen = { nav.navigate(it) }, onRing = onRing)
                    RingDestination.Collection -> CollectionScreen(snapshot?.pieces.orEmpty(), settings, settingsStore, onOpen = { nav.navigate(route("piece", it)) }, onRing = onRing)
                    RingDestination.Discover -> DiscoverScreen(snapshot, onOpen = { nav.navigate(it) }, onRing = onRing)
                    RingDestination.Shop -> ShopScreen(snapshot, onOpen = { nav.navigate(it) }, onRing = onRing)
                    RingDestination.Settings -> SettingsScreen(state, settings, appearance, settingsStore, onOpen = { nav.navigate(it) }, onRing = onRing)
                }
            }
            if (settings.navStyle == WatchNavStyle.Swipe) SwipeTabs(tabs) else MainTabs(tabs)
        }
        composable("orders") { ScreenName("My orders"); OrdersScreen(liveState().snapshot?.orders.orEmpty(), onOpen = { nav.navigate(route("order", it)) }) }
        composable("designs") { ScreenName("Your designs"); DesignsScreen(liveState().snapshot?.designs.orEmpty()) { nav.navigate(route("design", it)) } }
        composable("design/{k}") { e -> ScreenName("Design"); liveState().snapshot?.designs?.firstOrNull { it.key == key(e) }?.let { DesignScreen(it) } }
        composable("badges") { ScreenName("Badges"); liveState().snapshot?.let { BadgesScreen(it.badges, it.badgeTotal) } }
        composable("customise") { ScreenName("Customise Home"); CustomiseHomeScreen(liveSettings(), settingsStore) }
        composable("filter") { ScreenName("Filter"); FilterScreen(liveState().snapshot?.products.orEmpty()) { nav.popBackStack() } }
        composable("product/{id}") { e ->
            ScreenName("Product")
            val id = e.arguments?.getString("id")
            liveState().snapshot?.products?.firstOrNull { it.id == id }?.let { ProductScreen(it) }
        }
        composable("order/{k}") { e ->
            ScreenName("Order")
            liveState().snapshot?.orders?.firstOrNull { it.key == key(e) }?.let { o -> OrderScreen(o) { nav.navigate(route("qr", o.key)) } }
        }
        composable("qr/{k}") { e -> ScreenName("Pickup code"); liveState().snapshot?.orders?.firstOrNull { it.key == key(e) }?.let { o -> o.pickupCode?.let { PickupCodeScreen(it, o.reference) } } }
        composable("piece/{k}") { e -> ScreenName("Piece"); liveState().snapshot?.pieces?.firstOrNull { it.key == key(e) }?.let { PieceScreen(it) } }
        composable("theme") { ScreenName("Colour theme"); ThemeScreen(liveSettings(), settingsStore) }
        composable("textsize") { ScreenName("Text size"); TextSizeScreen(liveSettings(), settingsStore) }
        composable("phone") { ScreenName("Your phone"); PhoneScreen(liveState()) { nav.popBackStack("home", inclusive = false) } }
        composable("tour") {
            TourScreen(
                onDone = { guide ->
                    settingsStore.update { it.copy(tourSeen = true) }
                    nav.navigate("home") { popUpTo("tour") { inclusive = true } }
                    if (guide) nav.navigate("guide")
                },
            )
        }
        composable("appearance") { ScreenName("Appearance"); AppearanceSettingsScreen(liveSettings(), liveAppearance(), settingsStore) { nav.navigate(it) } }
        composable("motion") { ScreenName("Motion"); MotionSettingsScreen(liveSettings(), liveAppearance(), settingsStore) { nav.navigate(it) } }
        composable("navigation") { ScreenName("Navigation"); NavigationSettingsScreen(liveSettings(), settingsStore) }
        composable("animations") { ScreenName("Animations"); AnimationsScreen(liveSettings(), settingsStore) }
        composable("font") { ScreenName("Font"); FontScreen(liveSettings(), settingsStore) }
        composable("performance") { ScreenName("Performance"); PerformanceScreen(liveSettings(), settingsStore) }
        composable("guide") { ScreenName("Navigation guide"); GuideScreen(onFinished = { nav.popBackStack() }) }
    }
}

/**
 * Home, Orders, Collection, News and Settings with one shared ring. Changing tab slides the content a little towards
 * the side the new tab is on, with a fade, while the ring's bubble springs across. Swiping right (or Back) on any
 * other tab returns to Home, the way it did when tabs were separate pages.
 */
@Composable
private fun MainTabs(content: @Composable (RingDestination, (RingDestination) -> Unit) -> Unit) {
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(RingDestination.Home) }
    // A swipe back already showed Home underneath, so that change isn't animated again.
    var instant by remember { mutableStateOf(false) }
    val host = remember { RingHost() }
    val reduce = LocalWatchReduceMotion.current
    val motion = LocalWatchMotion.current
    // Which tab we came from, for the direction pages move in.
    var previous by remember { mutableStateOf(RingDestination.Home) }
    val style = LocalWatchTransition.current
    val simple = reduce || LocalWatchPerformance.current == WatchPerformance.Performance
    val select: (RingDestination) -> Unit = { d -> if (d != tab) { instant = false; host.visible = true; previous = tab; tab = d } }
    androidx.activity.compose.BackHandler(enabled = tab != RingDestination.Home) { select(RingDestination.Home) }
    androidx.activity.compose.BackHandler(enabled = WatchAppTour.running) { WatchAppTour.close() }
    val swipe = androidx.wear.compose.foundation.rememberSwipeToDismissBoxState()
    androidx.compose.runtime.CompositionLocalProvider(LocalRingHost provides host) {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            androidx.wear.compose.foundation.BasicSwipeToDismissBox(
                state = swipe,
                onDismissed = { instant = true; host.visible = true; previous = tab; tab = RingDestination.Home },
                userSwipeEnabled = tab != RingDestination.Home && !WatchAppTour.running,
            ) { isBackground ->
                if (isBackground) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalAnnounceScreen provides false) { content(RingDestination.Home) {} }
                } else {
                    var z by remember { mutableStateOf(0f) }
                    androidx.compose.animation.AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            // The pages move themselves (pageLook); this only keeps the old one until they're done,
                            // and decides which is on top.
                            z += if (style.newPageBelow() && !instant) -1f else 1f
                            (androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.KeepUntilTransitionsFinished)
                                .apply { targetContentZIndex = z }
                                .using(androidx.compose.animation.SizeTransform(clip = false))
                        },
                        label = "watchTabs",
                    ) { shown ->
                        val e by transition.animateFloat(
                            transitionSpec = {
                                val entering = targetState == androidx.compose.animation.EnterExitState.Visible
                                when {
                                    instant -> androidx.compose.animation.core.snap()
                                    simple -> QuickFade
                                    else -> pageSpec(style, motion, entering)
                                }
                            },
                            label = "page",
                        ) { state ->
                            when (state) {
                                androidx.compose.animation.EnterExitState.PreEnter -> -1f
                                androidx.compose.animation.EnterExitState.Visible -> 0f
                                androidx.compose.animation.EnterExitState.PostExit -> 1f
                            }
                        }
                        androidx.compose.foundation.layout.Box(
                            androidx.compose.ui.Modifier.fillMaxSize().graphicsLayer {
                                pageLook(
                                    if (simple) WatchTransition.Fade else style, e, directionOf(previous, tab), originOf(tab),
                                    entering = transition.targetState == androidx.compose.animation.EnterExitState.Visible,
                                )
                            },
                        ) {
                            // Not during the app tour: its card sits where the name would show.
                            if (shown == tab && !WatchAppTour.running) ScreenName(shown.screenTitle)
                            content(shown, select)
                        }
                    }
                }
            }
            WatchAppTourScrim()
            RingNav(tab, host.visible || WatchAppTour.running, select)
            WatchAppTourCard(tab, select)
        }
    }
}

/** 1 when [to] is to the right of [from] on the ring. */
private fun directionOf(from: RingDestination, to: RingDestination) = if (to.ordinal >= from.ordinal) 1 else -1

/** Where a tab's button sits on the screen (for Expand), as a fraction of the screen. */
private fun originOf(tab: RingDestination): androidx.compose.ui.graphics.TransformOrigin {
    val a = Math.toRadians(RingGeometry.angleOf(tab.ordinal).toDouble())
    return androidx.compose.ui.graphics.TransformOrigin(0.5f + 0.42f * kotlin.math.cos(a).toFloat(), 0.5f + 0.42f * kotlin.math.sin(a).toFloat())
}

/**
 * Swipe between screens: the five main screens side by side, with page dots. The chosen tab change follows the
 * finger: half a swipe is half the animation, and it only finishes (past halfway, or with a flick) when you let go;
 * otherwise it springs back.
 */
@Composable
private fun SwipeTabs(content: @Composable (RingDestination, (RingDestination) -> Unit) -> Unit) {
    val count = RingDestination.entries.size
    val pager = androidx.wear.compose.foundation.pager.rememberPagerState { count }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val reduce = LocalWatchReduceMotion.current
    val style = LocalWatchTransition.current
    val simple = reduce || LocalWatchPerformance.current == WatchPerformance.Performance
    val select: (RingDestination) -> Unit = { d ->
        scope.launch {
            val target = d.ordinal
            if (simple) pager.scrollToPage(target)
            else {
                // A long jump goes straight to the neighbouring page first, so only one page change is seen.
                val from = pager.currentPage
                if (kotlin.math.abs(target - from) > 1) pager.scrollToPage(target - kotlin.math.sign((target - from).toFloat()).toInt())
                pager.animateScrollToPage(target)
            }
        }
    }
    androidx.activity.compose.BackHandler(enabled = pager.currentPage != 0) { select(RingDestination.Home) }
    androidx.activity.compose.BackHandler(enabled = WatchAppTour.running) { WatchAppTour.close() }
    // The screen-name bubble: once a page has settled, and again when coming back to it.
    val settled = RingDestination.entries[pager.settledPage]
    androidx.lifecycle.compose.LifecycleResumeEffect(settled) {
        if (!WatchAppTour.running) ScreenNames.enter(settled.screenTitle)
        onPauseOrDispose { }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalSwipeTabs provides true, LocalAnnounceScreen provides false) {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            androidx.wear.compose.foundation.pager.HorizontalPager(
                // No swiping between pages while the app tour runs: the tour moves the pages itself, step by step.
                state = pager, modifier = androidx.compose.ui.Modifier.fillMaxSize(), beyondViewportPageCount = 1, userScrollEnabled = !WatchAppTour.running,
            ) { page ->
                val leaving = page == pager.settledPage
                // Card swipe pulls the old page off the top; otherwise the new page comes in over it.
                val onTop = if (style.newPageBelow()) leaving else !leaving
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier
                        .fillMaxSize()
                        .zIndex(if (onTop) 1f else 0f)
                        .graphicsLayer {
                            // How far this page is from the middle: 0 = showing, ±1 = a whole page away.
                            val d = (pager.currentPage - page) + pager.currentPageOffsetFraction
                            if (kotlin.math.abs(d) >= 1f) { alpha = 0f; return@graphicsLayer }
                            val sign = if (d >= 0f) 1 else -1
                            // Card swipe: the old card goes with the finger (with the ring it goes towards the new tab).
                            if (leaving) pageLook(if (simple) WatchTransition.Fade else style, kotlin.math.abs(d), if (style == WatchTransition.CardSwipe) -sign else sign, entering = false)
                            else pageLook(if (simple) WatchTransition.Fade else style, -kotlin.math.abs(d), -sign, entering = true)
                            // The pager has moved the page aside by d pages; the look decides where it really is.
                            translationX += d * size.width
                        },
                ) { content(RingDestination.entries[page], select) }
            }
            WatchAppTourScrim()
            WatchAppTourCard(RingDestination.entries[pager.currentPage], select)
            androidx.wear.compose.material3.HorizontalPageIndicator(pager, androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter))
        }
    }
}
