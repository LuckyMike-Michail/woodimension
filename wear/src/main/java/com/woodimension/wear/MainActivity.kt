package com.woodimension.wear

import kotlinx.coroutines.launch
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.togetherWith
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
        setContent { WoodimensionWatch(openPickup) { openPickup = false } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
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
        AppScaffold {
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
                LaunchedEffect(openPickup, state.snapshot) {
                    if (!openPickup) return@LaunchedEffect
                    val orders = state.snapshot?.orders ?: return@LaunchedEffect
                    val i = orders.indexOfFirst { it.group == WatchOrderGroup.Ready && it.pickupCode != null }
                    if (i >= 0) nav.navigate("qr/$i")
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
    fun index(arg: String?) = arg?.toIntOrNull() ?: -1
    // After the first pairing, the tour comes first (once).
    val start = remember { if (settings.tourSeen) "home" else "tour" }
    SwipeDismissableNavHost(navController = nav, startDestination = start) {
        // The five main screens are one page with one ring: only the content changes, and the bubble springs along
        // the ring to the new tab. Details (an order, a piece, settings pages) open on top as before.
        composable("home") {
            MainTabs { tab, onRing ->
                when (tab) {
                    RingDestination.Home -> HomeScreen(state, onOpen = { nav.navigate(it) }, onRing = onRing)
                    RingDestination.Orders -> OrdersScreen(snapshot?.orders.orEmpty(), onOpen = { nav.navigate("order/$it") }, onRing = onRing)
                    RingDestination.Collection -> PiecesScreen(snapshot?.pieces.orEmpty(), onOpen = { nav.navigate("piece/$it") }, onRing = onRing)
                    RingDestination.News -> NewsScreen(snapshot, onRing = onRing)
                    RingDestination.Settings -> SettingsScreen(state, settings, appearance, settingsStore, onOpen = { nav.navigate(it) }, onRing = onRing)
                }
            }
        }
        composable("order/{i}") { e ->
            val i = index(e.arguments?.getString("i"))
            snapshot?.orders?.getOrNull(i)?.let { OrderScreen(it) { nav.navigate("qr/$i") } }
        }
        composable("qr/{i}") { e -> snapshot?.orders?.getOrNull(index(e.arguments?.getString("i")))?.let { o -> o.pickupCode?.let { PickupCodeScreen(it, o.reference) } } }
        composable("piece/{i}") { e -> snapshot?.pieces?.getOrNull(index(e.arguments?.getString("i")))?.let { PieceScreen(it) } }
        composable("theme") { ThemeScreen(settings, settingsStore) }
        composable("textsize") { TextSizeScreen(settings, settingsStore) }
        composable("phone") { PhoneScreen(state) { nav.popBackStack("home", inclusive = false) } }
        composable("tour") {
            TourScreen(
                onDone = { guide ->
                    settingsStore.update { it.copy(tourSeen = true) }
                    nav.navigate("home") { popUpTo("tour") { inclusive = true } }
                    if (guide) nav.navigate("guide")
                },
            )
        }
        composable("guide") { GuideScreen(onFinished = { nav.popBackStack() }) }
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
    val select: (RingDestination) -> Unit = { d -> if (d != tab) { instant = false; host.visible = true; tab = d } }
    androidx.activity.compose.BackHandler(enabled = tab != RingDestination.Home) { select(RingDestination.Home) }
    val swipe = androidx.wear.compose.foundation.rememberSwipeToDismissBoxState()
    androidx.compose.runtime.CompositionLocalProvider(LocalRingHost provides host) {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            androidx.wear.compose.foundation.BasicSwipeToDismissBox(
                state = swipe,
                onDismissed = { instant = true; host.visible = true; tab = RingDestination.Home },
                userSwipeEnabled = tab != RingDestination.Home,
            ) { isBackground ->
                if (isBackground) {
                    content(RingDestination.Home) {}
                } else {
                    androidx.compose.animation.AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                            when {
                                instant -> androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                                reduce -> androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150)) togetherWith
                                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                                else -> (
                                    androidx.compose.animation.slideInHorizontally(motion.spring(0.85f, androidx.compose.animation.core.Spring.StiffnessMediumLow)) { w -> direction * w / 3 } +
                                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 60))
                                    ) togetherWith (
                                    androidx.compose.animation.slideOutHorizontally(motion.spring(0.85f, androidx.compose.animation.core.Spring.StiffnessMediumLow)) { w -> -direction * w / 4 } +
                                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140))
                                    )
                            }.using(androidx.compose.animation.SizeTransform(clip = false))
                        },
                        label = "watchTabs",
                    ) { shown -> content(shown, select) }
                }
            }
            RingNav(tab, host.visible, select)
        }
    }
}
