package com.woodimension.studio.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.activity.compose.BackHandler
import com.woodimension.studio.ui.components.rememberStudioTransition
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.woodimension.studio.auth.AuthState
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.ui.components.FloatingPill
import com.woodimension.studio.ui.components.PillItem
import com.woodimension.studio.ui.theme.LocalReducedMotion

/** Studio's areas. [phase] names the phase an unbuilt area arrives in (null: built). */
enum class StudioSection(val label: String, val icon: ImageVector, val phase: Int?) {
    Overview("Overview", Icons.Rounded.Dashboard, null),
    Orders("Orders", Icons.Rounded.ShoppingBag, null),
    Handovers("Handovers", Icons.Rounded.QrCodeScanner, null),
    Products("Products", Icons.Rounded.Inventory2, null),
    Passport("Passport & codes", Icons.Rounded.QrCode2, null),
    News("News", Icons.Rounded.Campaign, null),
    Polls("Polls", Icons.Rounded.HowToVote, null),
    Support("Support", Icons.Rounded.SupportAgent, null),
    Features("Feature requests", Icons.Rounded.Lightbulb, null),
    Diagnostics("Diagnostics", Icons.Rounded.BugReport, null),
    Labs("Labs", Icons.Rounded.Science, null),
    Config("Remote config", Icons.Rounded.Tune, null),
    Releases("Releases", Icons.Rounded.NewReleases, null),
    Monitor("Cloud monitor", Icons.Rounded.Cloud, null),
    Analytics("Analytics", Icons.Rounded.Analytics, null),
    Security("Security", Icons.Rounded.Security, null),
}

private val PrimaryBarSections = listOf(StudioSection.Overview, StudioSection.Orders, StudioSection.Products)

/** Root of Studio: sign-in until the account is confirmed staff, then the adaptive shell. */
@Composable
fun StudioApp(viewModel: StudioViewModel, cloud: StudioCloud, settings: StudioSettings, lock: com.woodimension.studio.lock.AppLock) {
    val auth by viewModel.auth.state.collectAsState()
    val reduced = LocalReducedMotion.current
    // A surface at the root, so text that doesn't set a colour (the sign-in screen has no Scaffold) uses the theme's
    // readable "on background" colour instead of black on the dark theme.
    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        AnimatedContent(
            targetState = auth is AuthState.Staff,
            transitionSpec = { if (reduced) fadeIn() togetherWith fadeOut() else fadeIn() togetherWith fadeOut() },
            label = "studioRoot",
        ) { signedIn ->
            if (signedIn && lock.locked) {
                // The fingerprint lock: nothing of Studio is drawn until it's unlocked.
                LockScreen(lock, onSignOut = { lock.turn(false); viewModel.auth.signOut() })
            } else if (signedIn) {
                StudioShell(viewModel = viewModel, cloud = cloud, settings = settings, lock = lock, email = (auth as? AuthState.Staff)?.email)
            } else {
                SignInScreen(viewModel.auth, cloud)
            }
        }
    }
}

@Composable
private fun StudioShell(viewModel: StudioViewModel, cloud: StudioCloud, settings: StudioSettings, lock: com.woodimension.studio.lock.AppLock, email: String?) {
    var section by rememberSaveable { mutableStateOf(StudioSection.Overview) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    LaunchedEffect(Unit) { viewModel.refresh() }
    // Where Back goes: the screens opened before this one (the Overview is always the last stop).
    val history = remember { mutableStateListOf<StudioSection>() }
    fun open(s: StudioSection) {
        if (s != section || showMore) { if (s != section) history.add(section); section = s }
        showMore = false
        settingsPage = null
    }
    fun goBack() {
        when {
            showMore -> showMore = false
            section != StudioSection.Overview -> section = history.removeLastOrNull()?.takeIf { it != section } ?: StudioSection.Overview
        }
    }
    val canGoBack = settingsPage == null && (showMore || section != StudioSection.Overview)
    // Back moves back through Studio instead of closing it (which would also ask for the fingerprint again).
    BackHandler(enabled = canGoBack) { goBack() }
    // On the Overview, the first Back only warns; a second one within two seconds closes Studio.
    val context = androidx.compose.ui.platform.LocalContext.current
    var exitArmed by remember { mutableStateOf(false) }
    LaunchedEffect(exitArmed) { if (exitArmed) { kotlinx.coroutines.delay(2000); exitArmed = false } }
    BackHandler(enabled = !canGoBack && settingsPage == null && !exitArmed) {
        exitArmed = true
        android.widget.Toast.makeText(context, "Press back again to close Studio", android.widget.Toast.LENGTH_SHORT).show()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        // The floating pill: four main areas and More on a phone; every built area and Settings on a wide screen.
        val tabs = if (wide) WideTabs else CompactTabs
        val items = tabs.map { PillItem(if (it == StudioSection.Passport) "Codes" else it.label, it.icon) } +
            PillItem(if (wide) "Settings" else "More", if (wide) Icons.Rounded.Settings else Icons.Rounded.MoreHoriz)
        val selected = when {
            showMore || section !in tabs -> tabs.size
            else -> tabs.indexOf(section)
        }
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                // Screens run under the pill, so they leave room for it.
                Box(Modifier.fillMaxSize().padding(start = if (wide) 104.dp else 0.dp, bottom = if (wide) 0.dp else 92.dp), contentAlignment = Alignment.TopCenter) {
                    // Moving between screens fades and slides softly, towards the side the new screen is "ahead" on.
                    val forward = rememberStudioTransition(forward = true)
                    val backward = rememberStudioTransition(forward = false)
                    AnimatedContent(
                        targetState = ScreenKey(section, showMore, settingsPage),
                        transitionSpec = { if (targetState.order >= initialState.order) forward else backward },
                        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                        label = "studioScreen",
                    ) { k ->
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.woodimension.studio.ui.components.LocalSectionBack provides (if (k.page == null && (k.more || k.section != StudioSection.Overview)) ({ goBack() }) else null),
                        ) {
                        when {
                            k.more && k.page != null -> SettingsPageScreen(k.page, settings, lock, onBack = { settingsPage = null })
                            k.more -> MoreScreen(
                                email = email, settings = settings, wide = wide,
                                onOpen = ::open,
                                onOpenPage = { settingsPage = it },
                                onSignOut = viewModel.auth::signOut,
                            )
                            k.section == StudioSection.Overview -> OverviewScreen(viewModel, cloud, settings, onOpen = ::open)
                            k.section == StudioSection.Orders -> OrdersScreen(cloud)
                            k.section == StudioSection.Handovers -> HandoversScreen(cloud)
                            k.section == StudioSection.Products -> ProductsScreen(cloud)
                            k.section == StudioSection.News -> NewsScreen(cloud)
                            k.section == StudioSection.Polls -> PollsScreen(cloud)
                            k.section == StudioSection.Passport -> CodesScreen(cloud)
                            k.section == StudioSection.Support -> SupportScreen(cloud)
                            k.section == StudioSection.Features -> SupportScreen(cloud, features = true)
                            k.section == StudioSection.Diagnostics -> DiagnosticsScreen()
                            k.section == StudioSection.Labs -> LabsScreen(cloud)
                            k.section == StudioSection.Config -> ConfigScreen(cloud)
                            k.section == StudioSection.Releases -> ReleasesScreen(cloud)
                            k.section == StudioSection.Monitor -> MonitorScreen(cloud)
                            k.section == StudioSection.Analytics -> AnalyticsScreen(cloud)
                            k.section == StudioSection.Security -> SecurityScreen(cloud)
                            else -> SectionComingScreen(k.section)
                        }
                        }
                    }
                }
                FloatingPill(
                    items = items, selectedIndex = selected, vertical = wide,
                    onSelect = { i ->
                        settingsPage = null
                        if (i == tabs.size) showMore = true
                        else {
                            // A tab is a fresh start: Back from it goes to the Overview.
                            history.clear()
                            if (tabs[i] != StudioSection.Overview) history.add(StudioSection.Overview)
                            section = tabs[i]
                            showMore = false
                        }
                    },
                    modifier = if (wide) Modifier.align(Alignment.CenterStart).padding(start = 12.dp) else Modifier.align(Alignment.BottomCenter).padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                )
            }
        }
    }
}

/** Which screen is showing; its [order] says whether a change moves forward (right) or back (left), like the pill's order. */
private data class ScreenKey(val section: StudioSection, val more: Boolean, val page: SettingsPage?) {
    val order: Int
        get() = when {
            more && page != null -> 200 + page.ordinal
            more -> 100
            else -> WideTabs.indexOf(section).let { if (it >= 0) it else 20 + section.ordinal }
        }
}

private val CompactTabs = listOf(StudioSection.Overview, StudioSection.Orders, StudioSection.Products, StudioSection.News)
private val WideTabs = listOf(StudioSection.Overview, StudioSection.Orders, StudioSection.Handovers, StudioSection.Products, StudioSection.News, StudioSection.Polls, StudioSection.Passport)
