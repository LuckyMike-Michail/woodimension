package com.woodimension.wear

import kotlinx.coroutines.launch
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
    fun goTo(d: RingDestination) {
        if (d == RingDestination.Home) nav.popBackStack("home", inclusive = false)
        else nav.navigate(d.route) { popUpTo("home"); launchSingleTop = true }
    }
    fun index(arg: String?) = arg?.toIntOrNull() ?: -1
    // After the first pairing, the tour comes first (once).
    val start = remember { if (settings.tourSeen) "home" else "tour" }
    SwipeDismissableNavHost(navController = nav, startDestination = start) {
        composable("home") { HomeScreen(state, onOpen = { nav.navigate(it) }, onRing = ::goTo) }
        composable("orders") { OrdersScreen(snapshot?.orders.orEmpty(), onOpen = { nav.navigate("order/$it") }, onRing = ::goTo) }
        composable("pieces") { PiecesScreen(snapshot?.pieces.orEmpty(), onOpen = { nav.navigate("piece/$it") }, onRing = ::goTo) }
        composable("news") { NewsScreen(snapshot, onRing = ::goTo) }
        composable("settings") { SettingsScreen(state, settings, appearance, settingsStore, onOpen = { nav.navigate(it) }, onRing = ::goTo) }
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
