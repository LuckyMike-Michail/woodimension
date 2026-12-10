package com.woodimension.app.ui.home

import com.woodimension.app.ui.guide.tourTarget
import com.woodimension.app.ui.guide.AppTour
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.animation.core.snap
import androidx.compose.runtime.key
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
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
    onOpenIdeas: (com.woodimension.app.data.model.ProductCategory?) -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenOrders: () -> Unit = {},
    onEditDesign: (Long) -> Unit = {},
    onNewDesign: (com.woodimension.app.data.model.ProductCategory?) -> Unit = { onOpenStudio() },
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
    // Customise Home: the pen button in the title bar.
    var editing by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = editing) { editing = false }
    // Just finished the welcome tour: a couple of seconds after arriving, offer the guided tour.
    com.woodimension.app.ui.guide.OfferTourOnce(state.tourPending, viewModel::tourOffered)

    // Each time you arrive on Home the title greets you, then crossfades to the app name.
    // (Not saveable on purpose: coming back to Home greets you again.)
    var showAppName by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(NavMotion.GreetingHoldMillis)
        showAppName = true
    }
    TabTitle(
        destination = TopLevelDestination.Home,
        title = if (editing) "Customise Home" else if (showAppName) "Woodimension" else rememberGreeting(state.displayName),
        // My orders on the left, so the title keeps room in the middle.
        leading = {
            if (!editing) {
                androidx.compose.material3.BadgedBox(
                    badge = { if (state.activeOrders > 0) androidx.compose.material3.Badge { Text(state.activeOrders.toString()) } },
                    modifier = Modifier.padding(start = 4.dp),
                ) {
                    IconButton(onClick = { haptics.click(); onOpenOrders() }, modifier = Modifier.tourTarget(AppTour.Targets.ORDERS)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = if (state.activeOrders > 0) "My orders, ${state.activeOrders} in progress" else "My orders",
                        )
                    }
                }
            }
        },
        actions = {
            if (editing) {
                androidx.compose.material3.FilledTonalButton(onClick = { haptics.click(); editing = false }, modifier = Modifier.padding(end = 4.dp)) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Done")
                }
            } else {
                IconButton(onClick = { haptics.click(); editing = true }, modifier = Modifier.tourTarget(AppTour.Targets.CUSTOMISE)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Customise Home")
                }
                Box(Modifier.tourTarget(AppTour.Targets.PROFILE)) {
                    ProfileAvatarButton(state.displayName) {
                        haptics.click()
                        onOpenProfile()
                    }
                }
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
    val openShop: (Set<com.woodimension.app.data.model.ProductCategory>) -> Unit = { categories ->
        com.woodimension.app.ui.catalog.ShopLink.pending = com.woodimension.app.data.model.ShopFilter(categories = categories)
        onOpenCatalogue()
    }
    val today = remember { java.time.LocalDate.now() }
    val banner = remember(today) { com.woodimension.app.data.model.Seasons.forDate(today) }
    val lastDesign = state.recentDesigns.firstOrNull()

    Scaffold(
        contentWindowInsets = tabScreenInsets(),
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            // Resume and the arrow (another design, and My orders); just the arrow once you scroll.
            if (!editing) {
                ResumeButtons(
                    designs = state.recentDesigns.take(2),
                    atTop = fabExpanded,
                    activeOrders = state.activeOrders,
                    onOpen = { onEditDesign(it.id) },
                    onOpenOrders = onOpenOrders,
                    modifier = Modifier.sideBarPadding(),
                )
            }
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = sideBarContentPadding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 104.dp),
        ) {
            // Cards from Woodimension come first and can't be removed: maintenance, a notice, or a newer version.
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

            // The demo app says that everything in it is sample data (dismissible, remembered across restarts).
            if (isDemoBuild && !state.serviceNoticeDismissed) {
                item(key = "serviceStatus") {
                    ServiceNotice(
                        text = "Demo build: registration uses sample codes, and orders and polls use sample services on this phone. Nothing is sent to Woodimension.",
                        onDismiss = {
                            haptics.click()
                            viewModel.dismissServiceNotice()
                        },
                        modifier = Modifier
                            .animateItem(fadeOutSpec = if (reduced) null else tween(180))
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    )
                }
            }

            if (state.layout.isEmpty()) {
                item(key = "emptyHome") {
                    Text(
                        if (editing) "Home is empty. Tap + below to add a widget." else "Home is empty. Tap the pen button at the top to add widgets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem().padding(20.dp),
                    )
                }
            }

            // Home's widgets, in the order you chose (Customise Home).
            state.layout.forEachIndexed { index, widget ->
                fun move(by: Int) {
                    val list = state.layout.toMutableList()
                    val other = index + by
                    if (other !in list.indices) return
                    list[index] = list[other].also { list[other] = list[index] }
                    haptics.tick()
                    viewModel.setLayout(list)
                }
                item(key = "widget-" + widget.id) {
                    EditableHomeWidget(
                        editing = editing, widget = widget,
                        canMoveUp = index > 0, canMoveDown = index < state.layout.lastIndex,
                        onMoveUp = { move(-1) }, onMoveDown = { move(1) },
                        onRemove = { haptics.click(); viewModel.setLayout(state.layout - widget) },
                        // Moving, adding or removing a widget slides the others into place.
                    ) {
                        Column(
                            Modifier
                                .revealOnScroll(reveal, "widget-" + widget.id)
                                .padding(bottom = if (widget == com.woodimension.app.data.model.HomeWidget.Seasonal) 8.dp else 0.dp),
                        ) {
                            HomeWidgetContent(
                                widget = widget, state = state, banner = banner,
                                onSeasonAction = {
                                    when (val action = banner.action) {
                                        is com.woodimension.app.data.model.SeasonAction.Shop -> openShop(action.categories)
                                        is com.woodimension.app.data.model.SeasonAction.Design -> onNewDesign(action.category)
                                    }
                                },
                                onEditDesign = onEditDesign, onNewDesign = { onNewDesign(null) }, onOpenStudio = onOpenStudio,
                                onOpenShop = openShop, onOpenCatalogue = onOpenCatalogue, onOpenCatalogProduct = onOpenCatalogProduct,
                                announcementAction = actionFor, onDismissAnnouncement = dismiss, onOpenLabs = onOpenLabs, onOpenIdeas = { onOpenIdeas(null) },
                                onRegisterProduct = onRegisterProduct, onOpenOwnedProduct = onOpenOwnedProduct,
                                onOpenCollection = onOpenCollection, onOpenProfile = onOpenProfile,
                                onSetBannerHour = viewModel::setBannerHour,
                            )
                        }
                    }
                }
            }

            // While customising: add a widget, or go back to the standard Home.
            if (editing) {
                item(key = "addWidget") {
                    Box(Modifier.animateItem().fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.FilledTonalButton(onClick = { haptics.click(); adding = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add a widget")
                        }
                    }
                }
            }
        }
    }
    if (adding) {
        AddHomeWidgetDialog(
            hidden = com.woodimension.app.data.model.HomeWidget.entries.filter { it !in state.layout },
            // Added widgets go to the end of Home.
            onAdd = { viewModel.setLayout(state.layout + it); adding = false },
            onReset = { viewModel.setLayout(null); adding = false },
            onDismiss = { adding = false },
        )
    }
}

/** What one widget shows. */
@Composable
private fun HomeWidgetContent(
    widget: com.woodimension.app.data.model.HomeWidget,
    state: HomeUiState,
    banner: com.woodimension.app.data.model.SeasonalBanner,
    onSeasonAction: () -> Unit,
    onEditDesign: (Long) -> Unit,
    onNewDesign: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenShop: (Set<com.woodimension.app.data.model.ProductCategory>) -> Unit,
    onOpenCatalogue: () -> Unit,
    onOpenCatalogProduct: (String) -> Unit,
    announcementAction: (Announcement) -> AnnouncementAction?,
    onDismissAnnouncement: (Announcement) -> Unit,
    onOpenLabs: () -> Unit,
    onOpenIdeas: () -> Unit,
    onRegisterProduct: () -> Unit,
    onOpenOwnedProduct: (Long) -> Unit,
    onOpenCollection: () -> Unit,
    onOpenProfile: () -> Unit,
    onSetBannerHour: (Float?) -> Unit,
) {
    val reduced = LocalReducedMotion.current
    when (widget) {
        com.woodimension.app.data.model.HomeWidget.Seasonal -> Box(Modifier.tourTarget(AppTour.Targets.BANNER)) {
            SeasonalBannerCard(banner, onSeasonAction, state.bannerHour, onSetBannerHour)
        }
        com.woodimension.app.data.model.HomeWidget.Designs -> {
            SectionHeader("Your designs", actionLabel = "Open Studio", onAction = onOpenStudio)
            YourDesignsRow(state.recentDesigns, onOpen = { onEditDesign(it.id) }, onNew = onNewDesign, modifier = Modifier.sideBarBleed().tourTarget(AppTour.Targets.DESIGNS))
        }
        com.woodimension.app.data.model.HomeWidget.Ideas -> {
            SectionHeader("Ideas", actionLabel = "See all", onAction = onOpenIdeas)
            IdeasRow(onOpenIdeas, Modifier.sideBarBleed())
        }
        com.woodimension.app.data.model.HomeWidget.Categories -> {
            Spacer(Modifier.height(20.dp))
            CategoryChips(onOpenShop)
        }
        com.woodimension.app.data.model.HomeWidget.Featured -> {
            SectionHeader("Featured products", actionLabel = "Browse all", onAction = onOpenCatalogue)
            FeaturedGrid(state.featuredProducts, onOpen = { onOpenCatalogProduct(it.id) })
        }
        com.woodimension.app.data.model.HomeWidget.HowItWorks -> {
            Spacer(Modifier.height(24.dp))
            HowItWorksCard()
        }
        com.woodimension.app.data.model.HomeWidget.News -> {
            SectionHeader(
                "News from the workshop",
                actionLabel = if (state.dismissedCount > 0) "Dismissed (${state.dismissedCount})" else null,
                onAction = onOpenLabs,
            )
            if (state.announcements.isEmpty()) {
                Text(
                    "You're all caught up. Dismissed news stays in Discover › Woodimension Labs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            Column(Modifier.animateContentSize(if (reduced) snap() else spring(dampingRatio = 0.8f, stiffness = 380f))) {
                state.announcements.forEach { announcement ->
                    key(announcement.id) {
                        CompactAnnouncementCard(
                            announcement = announcement,
                            action = announcementAction(announcement),
                            onDismiss = { onDismissAnnouncement(announcement) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
        com.woodimension.app.data.model.HomeWidget.Pieces -> {
            SectionHeader(
                "Your pieces",
                actionLabel = if (state.recentProducts.isNotEmpty()) "See all" else null,
                onAction = onOpenCollection,
            )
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
        com.woodimension.app.data.model.HomeWidget.Badges -> {
            SectionHeader("Badges (${state.unlockedCount}/${state.totalAchievements})", actionLabel = "All badges", onAction = onOpenProfile)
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
                        Column(Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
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

/**
 * Home's floating buttons, as one split button: Resume (the design edited last) joined to an arrow. The arrow opens
 * a short menu above it: another of your designs, and My orders (current orders and their history). Scrolling down
 * shrinks the split button to just the arrow, and then Resume moves into the menu too.
 */
@Composable
private fun ResumeButtons(
    designs: List<com.woodimension.app.data.model.Design>,
    atTop: Boolean,
    activeOrders: Int,
    onOpen: (com.woodimension.app.data.model.Design) -> Unit,
    onOpenOrders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val first = designs.firstOrNull()
    val second = designs.getOrNull(1)
    var open by rememberSaveable { mutableStateOf(false) }
    val reduced = LocalReducedMotion.current
    val haptics = rememberWoodHaptics()
    // Resume shows beside the arrow only at the top of the page.
    val joined = first != null && atTop
    val turn by androidx.compose.animation.core.animateFloatAsState(
        if (open) 180f else 0f,
        if (reduced) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "resumeArrow",
    )
    // One spring for every part of joining and splitting (Resume's width, the arrow's corners and width), so they
    // move together as one piece instead of one after the other.
    val joinDp: androidx.compose.animation.core.FiniteAnimationSpec<androidx.compose.ui.unit.Dp> =
        if (reduced) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.86f, stiffness = 260f)
    val joinSize: androidx.compose.animation.core.FiniteAnimationSpec<androidx.compose.ui.unit.IntSize> =
        if (reduced) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.86f, stiffness = 260f, visibilityThreshold = androidx.compose.ui.unit.IntSize(1, 1))
    val joinFade: androidx.compose.animation.core.FiniteAnimationSpec<Float> =
        if (reduced) androidx.compose.animation.core.snap() else spring(dampingRatio = 1f, stiffness = 260f)
    // The arrow's inner corners are small while it's joined to Resume, and round when it stands alone.
    val inner by androidx.compose.animation.core.animateDpAsState(if (joined) 6.dp else 28.dp, joinDp, label = "splitCorner")
    val arrowWidth by androidx.compose.animation.core.animateDpAsState(if (joined) 48.dp else 56.dp, joinDp, label = "splitWidth")
    val container = MaterialTheme.colorScheme.primaryContainer
    val content = MaterialTheme.colorScheme.onPrimaryContainer

    @Composable
    fun Thumb(design: com.woodimension.app.data.model.Design) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.size(32.dp)) {
            com.woodimension.app.ui.studio.DesignPreview(design, Modifier.size(32.dp), holeColor = MaterialTheme.colorScheme.surfaceContainerHighest)
        }
    }

    @Composable
    fun MenuItem(index: Int, count: Int, label: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
        // The lowest item comes in first, the top one a moment later.
        val delay = if (reduced) 0 else (count - 1 - index) * 50
        androidx.compose.animation.AnimatedVisibility(
            visible = open,
            enter = androidx.compose.animation.fadeIn(tween(if (reduced) 0 else 220, delayMillis = delay, easing = androidx.compose.animation.core.EaseOutCubic)) +
                androidx.compose.animation.slideInVertically(if (reduced) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.8f, stiffness = 380f, visibilityThreshold = androidx.compose.ui.unit.IntOffset(1, 1))) { it / 2 } +
                androidx.compose.animation.scaleIn(if (reduced) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.75f, stiffness = 380f), initialScale = 0.85f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)),
            exit = androidx.compose.animation.fadeOut(tween(if (reduced) 0 else 140, easing = androidx.compose.animation.core.EaseInCubic)) +
                androidx.compose.animation.slideOutVertically(tween(if (reduced) 0 else 180, easing = androidx.compose.animation.core.EaseInCubic)) { it / 3 } +
                androidx.compose.animation.scaleOut(tween(if (reduced) 0 else 180), targetScale = 0.9f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)),
        ) {
            ExtendedFloatingActionButton(
                onClick = { haptics.click(); open = false; onClick() },
                icon = icon,
                text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp)) },
                shape = RoundedCornerShape(26.dp),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }

    // The menu, top to bottom.
    val items = buildList<Triple<String, @Composable () -> Unit, () -> Unit>> {
        add(Triple(if (activeOrders > 0) "My orders ($activeOrders in progress)" else "My orders", { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null) }, onOpenOrders))
        if (second != null) add(Triple(second.name, { Thumb(second) }, { onOpen(second) }))
        if (first != null && !joined) add(Triple("Resume ${first.category.shortName.lowercase()}", { Thumb(first) }, { onOpen(first) }))
    }

    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.forEachIndexed { i, (label, icon, action) -> MenuItem(i, items.size, label, icon, action) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.animation.AnimatedVisibility(
                visible = joined,
                enter = androidx.compose.animation.expandHorizontally(joinSize, expandFrom = Alignment.End, clip = false) +
                    androidx.compose.animation.fadeIn(joinFade) + androidx.compose.animation.scaleIn(joinFade, initialScale = 0.92f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)),
                exit = androidx.compose.animation.shrinkHorizontally(joinSize, shrinkTowards = Alignment.End, clip = false) +
                    androidx.compose.animation.fadeOut(joinFade) + androidx.compose.animation.scaleOut(joinFade, targetScale = 0.92f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)),
            ) {
                if (first != null) {
                    Row {
                        // The leading half: round on the outside, small corners where it meets the arrow.
                        Surface(
                            onClick = { haptics.click(); open = false; onOpen(first) },
                            shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                            color = container, contentColor = content,
                            shadowElevation = 6.dp,
                            modifier = Modifier.height(56.dp),
                        ) {
                            Row(Modifier.padding(start = 12.dp, end = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                                Thumb(first)
                                Spacer(Modifier.width(10.dp))
                                Text("Resume ${first.category.shortName.lowercase()}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Spacer(Modifier.width(2.dp))
                    }
                }
            }
            // The trailing half: the arrow.
            Surface(
                onClick = { haptics.click(); open = !open },
                shape = RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = 28.dp, bottomEnd = 28.dp),
                color = container, contentColor = content,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .height(56.dp)
                    .width(arrowWidth)
                    .semantics { contentDescription = if (open) "Close the menu" else "More: your designs and orders" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, modifier = Modifier.graphicsLayer { rotationZ = turn })
                }
            }
        }
    }
}


/** Home's Ideas: a few ready-made designs (this season's first); any of them opens the Ideas page. */
@Composable
private fun IdeasRow(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val ideas = androidx.compose.runtime.remember { com.woodimension.app.data.model.DesignIdeas.ordered().take(6) }
    androidx.compose.foundation.lazy.LazyRow(
        modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(ideas.size) { i ->
            val idea = ideas[i]
            val sample = androidx.compose.runtime.remember(idea) { idea.personalise(idea.sampleName) }
            androidx.compose.material3.Surface(
                onClick = onOpen,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.width(150.dp),
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.woodimension.app.ui.studio.DesignPreview(sample, Modifier.fillMaxWidth().height(110.dp), holeColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    Text(idea.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                }
            }
        }
    }
}
