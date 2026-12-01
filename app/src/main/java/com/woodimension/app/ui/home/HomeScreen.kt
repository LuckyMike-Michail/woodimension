package com.woodimension.app.ui.home

import com.woodimension.app.ui.sideBarBleed
import com.woodimension.app.ui.sideBarContentPadding
import com.woodimension.app.ui.sideBarPadding
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Announcement
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.R
import com.woodimension.app.data.model.Announcement
import com.woodimension.app.designsystem.component.AchievementBadge
import com.woodimension.app.designsystem.component.BrandMark
import com.woodimension.app.designsystem.shapes.OrganicShapes
import com.woodimension.app.designsystem.shapes.rememberFreshShape
import com.woodimension.app.data.content.isDemoBuild
import androidx.compose.material.icons.rounded.CloudOff
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.MorphingIconBlob
import com.woodimension.app.designsystem.component.SectionHeader
import com.woodimension.app.designsystem.component.StatTile
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.component.rememberRevealOnScrollState
import com.woodimension.app.designsystem.component.revealItem
import com.woodimension.app.designsystem.component.revealOnScroll
import com.woodimension.app.designsystem.component.woodGrain
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalButtonBorder
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.NavMotion
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.app.designsystem.theme.WoodMotion
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.TabTitle
import com.woodimension.app.ui.common.CatalogProductCard
import com.woodimension.app.ui.common.OwnedProductCard
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.ui.tabScreenInsets
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

/** The button an announcement offers when expanded, if any. */
private data class AnnouncementAction(val label: String, val onClick: () -> Unit)

/**
 * Home, in order of what matters most: Creative Studio and the catalogue first, then your
 * numbers, workshop news (compact, and dismissible), your recent products and badges.
 */
@Composable
fun HomeScreen(
    onRegisterProduct: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCatalogProduct: (String) -> Unit,
    onOpenOwnedProduct: (Long) -> Unit,
    onOpenWood: (String) -> Unit,
    onOpenCatalogue: () -> Unit,
    onOpenLabs: () -> Unit,
    onOpenUpdates: () -> Unit = {},
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val haptics = rememberWoodHaptics()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val reduced = LocalReducedMotion.current
    // Items fade in quickly as they scroll into view (RevealMotion in Motion.kt).
    val reveal = rememberRevealOnScrollState()

    // Each time you arrive on Home the title greets you, then crossfades to the app name.
    // (Not saveable on purpose: coming back to Home greets you again.)
    var showAppName by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(NavMotion.GreetingHoldMillis)
        showAppName = true
    }
    TabTitle(
        destination = TopLevelDestination.Home,
        title = if (showAppName) "Woodimension" else rememberGreeting(state.displayName),
        actions = {
            ProfileAvatarButton(state.displayName) {
                haptics.click()
                onOpenProfile()
            }
        },
    )

    val dismiss: (Announcement) -> Unit = { announcement ->
        haptics.click()
        viewModel.dismiss(announcement.id)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                "Dismissed. You can find it in Woodimension Labs.",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restore(announcement.id)
        }
    }
    val actionFor: (Announcement) -> AnnouncementAction? = { announcement ->
        when (announcement.id) {
            "spruce" -> AnnouncementAction("Explore spruce") { onOpenWood("spruce") }
            "registration" -> AnnouncementAction("Register a product", onRegisterProduct)
            "ornaments" -> AnnouncementAction("See ornaments") { onOpenCatalogProduct("christmas-ornament") }
            else -> null
        }
    }

    Scaffold(
        contentWindowInsets = tabScreenInsets(),
        snackbarHost = { SnackbarHost(snackbar) },
                floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {
                        haptics.click()
                        onOpenStudio()
                    },
                    expanded = fabExpanded,
                    icon = { Icon(Icons.Rounded.Brush, contentDescription = null) },
                    text = { Text("Open Creative Studio") },
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.sideBarPadding(),
                )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = sideBarContentPadding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 104.dp),
        ) {
            revealItem(reveal, "hero") { HomeHero() }

            // 1. Creative Studio, the heart of the app.
            revealItem(reveal, "studio") { StudioQuickAccessCard(state.designCount, onOpenStudio) }

            // 2. The catalogue.
            revealItem(reveal, "featuredHeader") {
                SectionHeader("Featured products", actionLabel = "Browse all", onAction = onOpenCatalogue)
            }
            revealItem(reveal, "featured") {
                LazyRow(
                    modifier = Modifier.sideBarBleed(),
                    contentPadding = sideBarContentPadding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.featuredProducts, key = { it.id }) { product ->
                        CatalogProductCard(product, onClick = { onOpenCatalogProduct(product.id) }, modifier = Modifier.width(196.dp))
                    }
                }
            }

            // Which parts work offline and which wait for Woodimension's online service. Below
            // Studio and the catalogue, and dismissible (remembered across restarts).
            if (!state.serviceNoticeDismissed) {
                item(key = "serviceStatus") {
                    ServiceNotice(
                        text = if (isDemoBuild) {
                            "Demo build: registration uses sample codes, and orders and polls use sample services on this phone. Nothing is sent to Woodimension."
                        } else {
                            "Offline-first beta: your designs, collection and settings stay on this phone. Online registration, ordering and order updates aren't connected yet."
                        },
                        onDismiss = {
                            haptics.click()
                            viewModel.dismissServiceNotice()
                        },
                        modifier = Modifier
                            .animateItem(fadeOutSpec = if (reduced) null else tween(180))
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    )
                }
            }

            revealItem(reveal, "stats") {
                BoxWithConstraints(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp),
                ) {
                    val compact = maxWidth < 380.dp
                    FlowRow(
                        maxItemsInEachRow = if (compact) 2 else 3,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                    StatTile(
                        value = state.registeredCount.toString(), label = "Products",
                        icon = Icons.Rounded.CollectionsBookmark, modifier = Modifier.weight(1f),
                        onClick = onOpenCollection,
                    )
                    StatTile(
                        value = state.designCount.toString(), label = "Designs",
                        icon = Icons.Rounded.Palette, modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = onOpenStudio,
                    )
                    StatTile(
                        value = "${state.unlockedCount}/${state.totalAchievements}", label = "Badges",
                        icon = Icons.Rounded.EmojiEvents, modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onOpenProfile,
                    )
                    }
                }
            }

            // Cards from Woodimension: maintenance, a notice, or a newer version.
            items(state.notices, key = { "notice-" + it.key }) { notice ->
                val (container, content) = when (notice) {
                    is com.woodimension.app.data.model.HomeNotice.UpdateAvailable -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                    is com.woodimension.app.data.model.HomeNotice.Maintenance -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                }
                Surface(
                    onClick = { if (notice is com.woodimension.app.data.model.HomeNotice.UpdateAvailable) onOpenUpdates() },
                    enabled = notice is com.woodimension.app.data.model.HomeNotice.UpdateAvailable,
                    shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content,
                    modifier = Modifier.animateItem().padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        when (notice) {
                            is com.woodimension.app.data.model.HomeNotice.Maintenance -> {
                                Text("Paused for a short while", style = MaterialTheme.typography.titleMedium)
                                Text(notice.text, style = MaterialTheme.typography.bodyMedium)
                            }
                            is com.woodimension.app.data.model.HomeNotice.Notice -> {
                                Text("From Woodimension", style = MaterialTheme.typography.labelLarge)
                                Text(notice.text, style = MaterialTheme.typography.bodyLarge)
                            }
                            is com.woodimension.app.data.model.HomeNotice.UpdateAvailable -> {
                                Text(if (notice.required) "Please update Woodimension" else "Version ${notice.versionName} is out", style = MaterialTheme.typography.titleMedium)
                                if (notice.notes.isNotBlank()) Text(notice.notes, style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                                Text("Tap to check for updates.", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // An open poll waiting for the customer's vote.
            state.openPoll?.let { poll ->
                item(key = "openPoll") {
                    Surface(
                        onClick = onOpenLabs,
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.animateItem().padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Community poll", style = MaterialTheme.typography.labelLarge)
                            Text(poll.title, style = MaterialTheme.typography.titleMedium)
                            Text("One anonymous vote each. Tap to vote in Woodimension Labs.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // 3. Workshop news: compact cards you can expand or dismiss.
            revealItem(reveal, "newsHeader") {
                SectionHeader(
                    "News from the workshop",
                    actionLabel = if (state.dismissedCount > 0) "Dismissed (${state.dismissedCount})" else null,
                    onAction = onOpenLabs,
                )
            }
            if (state.announcements.isEmpty()) {
                item(key = "newsEmpty") {
                    Text(
                        "You're all caught up. Dismissed news stays in Discover › Woodimension Labs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .animateItem()
                            .padding(horizontal = 20.dp),
                    )
                }
            }
            items(state.announcements, key = { "news-" + it.id }) { announcement ->
                CompactAnnouncementCard(
                    announcement = announcement,
                    action = actionFor(announcement),
                    onDismiss = { dismiss(announcement) },
                    modifier = Modifier
                        // Dismissing fades the card out and the cards below slide up into place.
                        .animateItem(
                            fadeInSpec = if (reduced) null else tween(220),
                            placementSpec = if (reduced) null else spring(dampingRatio = 0.8f, stiffness = 380f),
                            fadeOutSpec = if (reduced) null else tween(180),
                        )
                        .revealOnScroll(reveal, "news-${announcement.id}")
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }

            revealItem(reveal, "recentHeader") {
                SectionHeader(
                    "Recently registered",
                    actionLabel = if (state.recentProducts.isNotEmpty()) "See all" else null,
                    onAction = onOpenCollection,
                )
            }
            revealItem(reveal, "recent") {
                if (state.recentProducts.isEmpty()) {
                    RegisterPromptCard(onRegisterProduct)
                } else {
                    LazyRow(
                        modifier = Modifier.sideBarBleed(),
                        contentPadding = sideBarContentPadding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.recentProducts, key = { it.id }) { product ->
                            OwnedProductCard(product, onClick = { onOpenOwnedProduct(product.id) }, modifier = Modifier.width(176.dp))
                        }
                    }
                }
            }

            revealItem(reveal, "achievementsHeader") {
                SectionHeader("Recent achievements", actionLabel = "All badges", onAction = onOpenProfile)
            }
            revealItem(reveal, "achievements") {
                if (state.recentAchievements.isEmpty()) {
                    Text(
                        "Badges unlock as you register products, design, learn and explore. No streaks, no pressure.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                } else {
                    LazyRow(
                        modifier = Modifier.sideBarBleed(),
                        contentPadding = sideBarContentPadding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(state.recentAchievements, key = { it.definition.id.key }) { achievement ->
                            Column(
                                Modifier.width(88.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AchievementBadge(achievement.definition, unlocked = true, size = 72.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    achievement.definition.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The service status note with a close button. */
@Composable
private fun ServiceNotice(text: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CloudOff, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
            IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Dismiss this note") }
        }
    }
}

/** "Good morning, Sam" (or just "Good morning" without a name), shown in the Home title bar. */
@Composable
private fun rememberGreeting(displayName: String): String {
    // Re-checks the clock every minute so the greeting stays right if the app is left open.
    val hour by produceState(LocalTime.now().hour) {
        while (true) {
            delay(60_000)
            value = LocalTime.now().hour
        }
    }
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
    return if (displayName.isBlank()) greeting else "$greeting, ${displayName.trim()}"
}

/** Round initial in the Home title bar that opens Profile. */
@Composable
private fun ProfileAvatarButton(displayName: String, onClick: () -> Unit) {
    val initial = displayName.trim().firstOrNull()?.uppercase()
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .padding(end = 4.dp)
            .size(40.dp)
            .semantics { contentDescription = "Profile" },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (initial != null) {
                Text(initial, style = MaterialTheme.typography.titleMedium)
            } else {
                Icon(Icons.Rounded.Person, contentDescription = null)
            }
        }
    }
}

@Composable
private fun HomeHero() {
    val colors = MaterialTheme.colorScheme
    // A free-standing card: rounded on all four corners (firmly, not pill-like), with a margin
    // so it floats below the title bar. Compact, so Studio and the catalogue show without scrolling.
    Surface(
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
            .fillMaxWidth(),
    ) {
        Box {
            Box(
                Modifier
                    .matchParentSize()
                    .woodGrain(colors.primaryContainer, colors.onPrimaryContainer.copy(alpha = 0.18f), seed = 11),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // A different shape each time Home opens; it turns at the same speed whichever it is.
                BrandMark(size = 52.dp, polygon = rememberFreshShape("home-mark", OrganicShapes.Spinnable))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Woodimension", style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.slogan), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun StudioQuickAccessCard(designCount: Int, onOpenStudio: () -> Unit) {
    val haptics = rememberWoodHaptics()
    Surface(
        onClick = {
            haptics.click()
            onOpenStudio()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        shape = RoundedCornerShape(36.dp),
        color = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        border = LocalButtonBorder.current,
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            MorphingIconBlob(
                icon = Icons.Rounded.Palette,
                size = 64.dp,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Creative Studio", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Design a keychain, bookmark or coaster and see it engraved live.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (designCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$designCount saved design${if (designCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun RegisterPromptCard(onRegister: () -> Unit) {
    Surface(
        onClick = onRegister,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = LocalButtonBorder.current,
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            MorphingIconBlob(Icons.Rounded.ConfirmationNumber, size = 56.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Register your first product", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Enter the code printed on your Woodimension certificate.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * A one-glance announcement: tag, title and a line of summary. Tap to expand it (the card
 * springs open to show the full story and its button); the close button dismisses it. The
 * featured one (spruce) keeps its light wood look in every theme.
 */
@Composable
private fun CompactAnnouncementCard(
    announcement: Announcement,
    action: AnnouncementAction?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(announcement.id) { mutableStateOf(false) }
    val haptics = rememberWoodHaptics()
    val featured = announcement.featured
    val container = if (featured) WoodBrand.SpruceCream else MaterialTheme.colorScheme.surfaceContainerLow
    val content = if (featured) WoodBrand.DarkWood else MaterialTheme.colorScheme.onSurface
    val secondary = if (featured) WoodBrand.DarkWood.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, WoodMotion.spatial(), label = "newsChevron")
    // The corners round out as the card opens (Material 3 Expressive shape change).
    val corner by animateDpAsState(if (expanded) 32.dp else 24.dp, WoodMotion.spatial(), label = "newsCorner")
    Surface(
        onClick = {
            haptics.tick()
            expanded = !expanded
        },
        modifier = modifier
            .fillMaxWidth()
            .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
        shape = RoundedCornerShape(corner),
        color = container,
        contentColor = content,
        border = LocalButtonBorder.current,
    ) {
        Box {
            if (featured) Box(Modifier.matchParentSize().woodGrain(WoodBrand.SpruceWood, WoodBrand.SpruceGrain, seed = 42))
            Column(
                Modifier
                    .animateContentSize(WoodMotion.spatial())
                    .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (featured) {
                        Tag(announcement.tag, containerColor = WoodBrand.ForestGreen, contentColor = WoodBrand.BirchCream)
                    } else {
                        Icon(
                            Icons.AutoMirrored.Rounded.Announcement,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(announcement.tag, style = MaterialTheme.typography.labelMedium, color = secondary)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(
                        Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = secondary,
                        modifier = Modifier.graphicsLayer { rotationZ = rotation },
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss \"${announcement.title}\"", tint = secondary)
                    }
                }
                Column(Modifier.padding(end = 12.dp)) {
                    Text(announcement.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (expanded) announcement.body else announcement.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondary,
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (expanded && action != null) {
                        Spacer(Modifier.height(12.dp))
                        if (featured) {
                            // Fixed brand colours: this card is light cream in every theme.
                            ExpressiveButton(
                                text = action.label,
                                onClick = action.onClick,
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                containerColor = WoodBrand.ForestGreen,
                                contentColor = WoodBrand.BirchCream,
                            )
                        } else {
                            TextButton(onClick = action.onClick) {
                                Text(action.label)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
