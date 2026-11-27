package com.woodimension.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.woodimension.app.designsystem.theme.NavMotion
import com.woodimension.app.ui.TabTitle
import com.woodimension.app.ui.navigation.TopLevelDestination
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.automirrored.rounded.Announcement
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.R
import com.woodimension.app.data.model.Announcement
import com.woodimension.app.designsystem.component.AchievementBadge
import com.woodimension.app.designsystem.component.BrandMark
import com.woodimension.app.designsystem.component.ExpandableCard
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.designsystem.component.MorphingIconBlob
import com.woodimension.app.designsystem.component.SectionHeader
import com.woodimension.app.designsystem.component.StatTile
import com.woodimension.app.designsystem.component.rememberRevealOnScrollState
import com.woodimension.app.designsystem.component.revealItem
import com.woodimension.app.designsystem.component.revealOnScroll
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.component.woodGrain
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalButtonBorder
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.tabScreenInsets
import com.woodimension.app.ui.common.CatalogProductCard
import com.woodimension.app.ui.common.OwnedProductCard
import java.time.LocalTime

@Composable
fun HomeScreen(
    onRegisterProduct: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCatalogProduct: (String) -> Unit,
    onOpenOwnedProduct: (Long) -> Unit,
    onOpenWood: (String) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val haptics = rememberWoodHaptics()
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

    Scaffold(
        contentWindowInsets = tabScreenInsets(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    haptics.click()
                    onRegisterProduct()
                },
                expanded = fabExpanded,
                icon = { Icon(Icons.Rounded.AddCircle, contentDescription = null) },
                text = { Text("Register product") },
                shape = RoundedCornerShape(26.dp),
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 104.dp),
        ) {
            revealItem(reveal, "hero") { HomeHero() }

            revealItem(reveal, "stats") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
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

            state.featuredAnnouncement?.let { announcement ->
                revealItem(reveal, "spruce") {
                    SpruceAnnouncementCard(announcement, onExplore = { onOpenWood("spruce") })
                }
            }

            revealItem(reveal, "studio") { StudioQuickAccessCard(onOpenStudio) }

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
                        contentPadding = PaddingValues(horizontal = 16.dp),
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
                        contentPadding = PaddingValues(horizontal = 16.dp),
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

            revealItem(reveal, "featuredHeader") { SectionHeader("Featured products") }
            revealItem(reveal, "featured") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.featuredProducts, key = { it.id }) { product ->
                        CatalogProductCard(product, onClick = { onOpenCatalogProduct(product.id) }, modifier = Modifier.width(196.dp))
                    }
                }
            }

            revealItem(reveal, "newsHeader") { SectionHeader("News from the workshop") }
            items(state.announcements, key = { it.id }) { announcement ->
                AnnouncementCard(
                    announcement,
                    Modifier
                        .revealOnScroll(reveal, "news-${announcement.id}")
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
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
    // so it floats below the title bar.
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
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(size = 52.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Woodimension", style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.slogan), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "Your creations, designs and discoveries in one warm place.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun SpruceAnnouncementCard(announcement: Announcement, onExplore: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = WoodBrand.SpruceCream,
        contentColor = WoodBrand.DarkWood,
    ) {
        Box {
            Box(Modifier.matchParentSize().woodGrain(WoodBrand.SpruceWood, WoodBrand.SpruceGrain, seed = 42))
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Tag(announcement.tag, containerColor = WoodBrand.ForestGreen, contentColor = WoodBrand.BirchCream)
                Text(announcement.title, style = MaterialTheme.typography.headlineMedium)
                Text(announcement.body, style = MaterialTheme.typography.bodyMedium)
                // Fixed brand colours: this card is light cream in every theme, so a theme-coloured
                // button turned light-on-light (unreadable) in dark mode. Cream on forest green
                // is about 5.2:1 contrast everywhere.
                ExpressiveButton(
                    text = "Explore spruce",
                    onClick = onExplore,
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    containerColor = WoodBrand.ForestGreen,
                    contentColor = WoodBrand.BirchCream,
                )
            }
        }
    }
}

@Composable
private fun StudioQuickAccessCard(onOpenStudio: () -> Unit) {
    val haptics = rememberWoodHaptics()
    Surface(
        onClick = {
            haptics.click()
            onOpenStudio()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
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
                Text("Design a personalised keychain and see it engraved in real time.", style = MaterialTheme.typography.bodyMedium)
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

@Composable
private fun AnnouncementCard(announcement: Announcement, modifier: Modifier = Modifier) {
    ExpandableCard(
        title = announcement.title,
        subtitle = announcement.summary,
        modifier = modifier,
        leading = {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                MorphingIconBlob(
                    Icons.AutoMirrored.Rounded.Announcement, size = 44.dp,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        },
    ) {
        Tag(announcement.tag)
        Spacer(Modifier.height(10.dp))
        Text(announcement.body, style = MaterialTheme.typography.bodyMedium)
    }
}
