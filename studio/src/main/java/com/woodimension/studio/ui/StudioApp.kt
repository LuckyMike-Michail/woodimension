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
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Science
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
import com.woodimension.studio.ui.theme.LocalReducedMotion

/** Studio's areas. Only Overview is built so far; the rest say so and name the phase they arrive in. */
enum class StudioSection(val label: String, val icon: ImageVector, val phase: Int?) {
    Overview("Overview", Icons.Rounded.Dashboard, null),
    Orders("Orders", Icons.Rounded.ShoppingBag, null),
    Products("Products", Icons.Rounded.Inventory2, null),
    Passport("Passport & codes", Icons.Rounded.QrCode2, null),
    News("News", Icons.Rounded.Campaign, null),
    Polls("Polls", Icons.Rounded.HowToVote, null),
    Support("Support", Icons.Rounded.SupportAgent, 4),
    Diagnostics("Diagnostics", Icons.Rounded.BugReport, 4),
    Labs("Labs", Icons.Rounded.Science, 4),
    Config("Remote config", Icons.Rounded.Tune, 4),
    Releases("Releases", Icons.Rounded.NewReleases, 4),
    Monitor("Cloud monitor", Icons.Rounded.Cloud, 4),
    Analytics("Analytics", Icons.Rounded.Analytics, 5),
}

private val PrimaryBarSections = listOf(StudioSection.Overview, StudioSection.Orders, StudioSection.Products)

/** Root of Studio: sign-in until the account is confirmed staff, then the adaptive shell. */
@Composable
fun StudioApp(viewModel: StudioViewModel, cloud: StudioCloud, settings: StudioSettings) {
    val auth by viewModel.auth.state.collectAsState()
    val reduced = LocalReducedMotion.current
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = auth is AuthState.Staff,
            transitionSpec = { if (reduced) fadeIn() togetherWith fadeOut() else fadeIn() togetherWith fadeOut() },
            label = "studioRoot",
        ) { signedIn ->
            if (signedIn) {
                StudioShell(viewModel = viewModel, cloud = cloud, settings = settings, email = (auth as? AuthState.Staff)?.email)
            } else {
                SignInScreen(viewModel.auth, cloud)
            }
        }
    }
}

@Composable
private fun StudioShell(viewModel: StudioViewModel, cloud: StudioCloud, settings: StudioSettings, email: String?) {
    var section by rememberSaveable { mutableStateOf(StudioSection.Overview) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.refresh() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        Scaffold(
            bottomBar = {
                if (!wide) {
                    NavigationBar {
                        PrimaryBarSections.forEach { s ->
                            NavigationBarItem(
                                selected = section == s && !showMore,
                                onClick = { section = s; showMore = false },
                                icon = { Icon(s.icon, contentDescription = null) },
                                label = { Text(s.label) },
                            )
                        }
                        NavigationBarItem(
                            selected = showMore || section !in PrimaryBarSections,
                            onClick = { showMore = true },
                            icon = { Icon(Icons.Rounded.MoreHoriz, contentDescription = null) },
                            label = { Text("More") },
                        )
                    }
                }
            },
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
                if (wide) {
                    NavigationRail {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            StudioSection.entries.forEach { s ->
                                NavigationRailItem(
                                    selected = section == s && !showMore,
                                    onClick = { section = s; showMore = false },
                                    icon = { Icon(s.icon, contentDescription = null) },
                                    label = { Text(s.label, maxLines = 1) },
                                )
                            }
                            NavigationRailItem(
                                selected = showMore,
                                onClick = { showMore = true },
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                label = { Text("Settings") },
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        when {
                            showMore -> MoreScreen(
                                email = email, settings = settings, wide = wide,
                                onOpen = { section = it; showMore = false },
                                onSignOut = viewModel.auth::signOut,
                            )
                            section == StudioSection.Overview -> OverviewScreen(viewModel, cloud)
                            section == StudioSection.Orders -> OrdersScreen(cloud)
                            section == StudioSection.Products -> ProductsScreen(cloud)
                            section == StudioSection.News -> NewsScreen(cloud)
                            section == StudioSection.Polls -> PollsScreen(cloud)
                            section == StudioSection.Passport -> CodesScreen(cloud)
                            else -> SectionComingScreen(section)
                        }
                    }
                }
            }
        }
    }
}
