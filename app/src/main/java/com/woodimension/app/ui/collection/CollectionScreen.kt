package com.woodimension.app.ui.collection

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.semantics.role
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import com.woodimension.app.ui.sideBarPadding
import com.woodimension.app.ui.sideBarContentPadding
import com.woodimension.app.ui.LocalSideBarInset
import com.woodimension.app.data.content.WoodCare
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.AchievementState
import com.woodimension.app.data.model.CollectionProgress
import com.woodimension.app.data.model.CollectionViewMode
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.Shelf
import com.woodimension.app.data.model.ShelfAppearance
import com.woodimension.app.designsystem.component.AchievementBadge
import com.woodimension.app.designsystem.component.EmptyState
import com.woodimension.app.designsystem.component.ProductImage
import com.woodimension.app.designsystem.component.ShapeCycleArt
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalButtonBorder
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.TabTitle
import com.woodimension.app.ui.common.OwnedProductCard
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.ui.tabScreenInsets

/**
 * My collection: registered pieces (each with its Woodimension Passport) as a grid, a list or
 * a virtual display shelf, plus official collections and badges.
 */
@Composable
fun CollectionScreen(
    onRegisterProduct: () -> Unit,
    onOpenProduct: (Long) -> Unit,
    onOpenAchievement: (String) -> Unit = {},
    onOpenWoodCare: (woodId: String) -> Unit = {},
    onReceiveGift: () -> Unit = {},
    viewModel: CollectionViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberWoodHaptics()
    var movingId by rememberSaveable { mutableStateOf<Long?>(null) }

    TabTitle(
        destination = TopLevelDestination.Collection,
        title = "My collection",
        subtitle = when (state.all.size) {
            0 -> null
            1 -> "1 product · ${state.unlockedCount} badges"
            else -> "${state.all.size} products · ${state.unlockedCount} badges"
        },
    )

    Scaffold(
        contentWindowInsets = tabScreenInsets(),
        floatingActionButton = {
            AnimatedVisibility(visible = state.all.isNotEmpty() && state.viewMode != CollectionViewMode.Shelf) {
                LargeFloatingActionButton(
                    onClick = {
                        haptics.click()
                        onRegisterProduct()
                    },
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier.sideBarPadding(),
                ) { Icon(Icons.Rounded.Add, contentDescription = "Register a product") }
            }
        },
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                WoodLoadingIndicator()
            }
            state.all.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Rounded.CollectionsBookmark,
                    title = "Your shelf is waiting",
                    message = "Register a Woodimension product with the code on its printed certificate. Each one unlocks its Woodimension Passport.",
                    actionLabel = "Register a product",
                    onAction = onRegisterProduct,
                    art = { ShapeCycleArt(Icons.Rounded.CollectionsBookmark, size = 104.dp) },
                )
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = sideBarContentPadding(
                    horizontal = GridSidePadding,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 120.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "mode") {
                    ViewModePicker(state.viewMode) {
                        haptics.tick()
                        movingId = null
                        viewModel.setViewMode(it)
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }, key = "collections") {
                    CollectionsRow(state.collections, onReceiveGift, Modifier.bleed())
                }
                item(span = { GridItemSpan(maxLineSpan) }, key = "badges") {
                    BadgesRow(state.achievements, onOpenAchievement, Modifier.bleed())
                }
                item(span = { GridItemSpan(maxLineSpan) }, key = "woodCare") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Wood care guides", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WoodCare.guides.forEach { g ->
                                androidx.compose.material3.AssistChip(
                                    onClick = { haptics.click(); onOpenWoodCare(g.wood.id) },
                                    label = { Text(g.wood.displayName) },
                                    leadingIcon = { Icon(Icons.Rounded.Spa, contentDescription = null) },
                                )
                            }
                        }
                    }
                }

                when (state.viewMode) {
                    CollectionViewMode.Shelf -> {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "shelfWood") {
                            ShelfWoodPicker(state.shelfAppearance) {
                                haptics.tick()
                                viewModel.setShelfAppearance(it)
                            }
                        }
                        item(span = { GridItemSpan(maxLineSpan) }, key = "shelf") {
                            VirtualShelf(
                                products = state.all,
                                arrangement = state.shelf,
                                appearance = state.shelfAppearance,
                                selectedId = movingId,
                                onSelect = { movingId = it },
                                onPlace = { slot ->
                                    movingId?.let { id ->
                                        haptics.confirm()
                                        viewModel.moveOnShelf(id, slot)
                                    }
                                    movingId = null
                                },
                                onOpen = onOpenProduct,
                                lighting = state.shelfLighting,
                            )
                        }
                    }
                    else -> {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "filters") {
                            FilterRow(
                                state.filter,
                                onSelect = {
                                    haptics.tick()
                                    viewModel.setFilter(it)
                                },
                                modifier = Modifier.bleed(),
                            )
                        }
                        if (state.visible.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "noMatches") {
                                Text(
                                    "Nothing here yet. Open a product and place it on a shelf or mark it as a favourite.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                        if (state.viewMode == CollectionViewMode.Grid) {
                            items(state.visible, key = { it.id }) { product ->
                                OwnedProductCard(product = product, onClick = { onOpenProduct(product.id) }, modifier = Modifier.animateItem())
                            }
                        } else {
                            items(state.visible, key = { it.id }, span = { GridItemSpan(maxLineSpan) }) { product ->
                                ProductListRow(product, onClick = { onOpenProduct(product.id) }, modifier = Modifier.animateItem())
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Side padding of the product grid. */
private val GridSidePadding = 16.dp

/**
 * Stretches a horizontal row across the grid's side padding (and the room beside the side
 * pill), so it scrolls edge to edge: under the pill, and out the other side.
 */
@Composable
private fun Modifier.bleed(): Modifier {
    val inset = LocalSideBarInset.current
    return layout { measurable, constraints ->
        val start = (GridSidePadding + inset.start).roundToPx()
        val end = (GridSidePadding + inset.end).roundToPx()
        val width = constraints.maxWidth + start + end
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(-start, 0) }
    }
}

/**
 * Grid, List or Shelf: Material 3 Expressive's connected buttons, split by a thin gap. Pressing one makes it grow
 * wider while its neighbours make room (springing back on release), the chosen one turns rounder and its icon pops.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ViewModePicker(selected: CollectionViewMode, onSelect: (CollectionViewMode) -> Unit) {
    val modes = CollectionViewMode.entries
    val reduced = com.woodimension.app.designsystem.theme.LocalReducedMotion.current
    val haptics = com.woodimension.app.designsystem.rememberWoodHaptics()
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(androidx.compose.material3.ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        modes.forEachIndexed { index, mode ->
            val checked = selected == mode
            val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            // Pressed: wider (the others give way); released: springs back with a little bounce.
            val width by androidx.compose.animation.core.animateFloatAsState(
                if (pressed && !reduced) 1.3f else 1f,
                if (reduced) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 600f),
                label = "viewModeWidth",
            )
            // The icon pops when this one is chosen.
            val pop = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
            var first by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
            androidx.compose.runtime.LaunchedEffect(checked) {
                if (first) { first = false; return@LaunchedEffect }
                if (checked && !reduced) {
                    pop.snapTo(0.6f)
                    pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = 500f))
                }
            }
            androidx.compose.material3.ToggleButton(
                checked = checked,
                onCheckedChange = { haptics.click(); onSelect(mode) },
                interactionSource = interaction,
                shapes = when (index) {
                    0 -> androidx.compose.material3.ButtonGroupDefaults.connectedLeadingButtonShapes()
                    modes.lastIndex -> androidx.compose.material3.ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> androidx.compose.material3.ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier.weight(width).semantics { role = androidx.compose.ui.semantics.Role.RadioButton },
            ) {
                Icon(
                    when (mode) {
                        CollectionViewMode.Grid -> Icons.Rounded.GridView
                        CollectionViewMode.List -> Icons.AutoMirrored.Rounded.ViewList
                        CollectionViewMode.Shelf -> Icons.Rounded.ViewModule
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = (1f - pop.value) * -30f },
                )
                Spacer(Modifier.width(androidx.compose.material3.ToggleButtonDefaults.IconSpacing))
                Text(mode.label, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ShelfWoodPicker(selected: ShelfAppearance, onSelect: (ShelfAppearance) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Shelf wood", style = MaterialTheme.typography.titleSmall)
        ShelfAppearance.entries.forEach { appearance ->
            FilterChip(selected = selected == appearance, onClick = { onSelect(appearance) }, label = { Text(appearance.label) })
        }
    }
}

@Composable
private fun CollectionsRow(collections: List<CollectionProgress>, onReceiveGift: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            "Collections",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = GridSidePadding + LocalSideBarInset.current.start, bottom = 8.dp).semantics { heading() },
        )
        LazyRow(contentPadding = sideBarContentPadding(horizontal = GridSidePadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(collections, key = { it.collection.id }) { progress ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (progress.isComplete) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = LocalButtonBorder.current,
                    modifier = Modifier.width(220.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(progress.collection.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            if (progress.isComplete) Icon(Icons.Rounded.CheckCircle, contentDescription = "Complete", tint = MaterialTheme.colorScheme.primary)
                        }
                        Text(progress.collection.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
                        Text(
                            "${progress.ownedCount} of ${progress.total}: " + progress.collection.categories.joinToString { c ->
                                (if (c in progress.owned) "✓ " else "") + c.shortName
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Home & Gifts pieces are often presents: a way in for the person receiving one.
                        if (progress.collection.id == "home") {
                            androidx.compose.material3.TextButton(onClick = onReceiveGift, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                                Text("Received one as a gift?", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgesRow(achievements: List<AchievementState>, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberWoodHaptics()
    Column(modifier) {
        Text(
            "Badges · ${achievements.count { it.isUnlocked }} of ${achievements.size}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = GridSidePadding + LocalSideBarInset.current.start, bottom = 8.dp).semantics { heading() },
        )
        LazyRow(contentPadding = sideBarContentPadding(horizontal = GridSidePadding), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(achievements, key = { it.definition.id.key }) { a ->
                Column(
                    Modifier
                        .width(76.dp)
                        .clickable(role = Role.Button) {
                            haptics.click()
                            onOpen(a.definition.id.key)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AchievementBadge(a.definition, unlocked = a.isUnlocked, progress = a.fraction, size = 60.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(a.definition.title, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ProductListRow(product: RegisteredProduct, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberWoodHaptics()
    Surface(
        onClick = {
            haptics.click()
            onClick()
        },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = LocalButtonBorder.current,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ProductImage(category = product.category, shape = RoundedCornerShape(18.dp), modifier = Modifier.size(64.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(product.productName, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${product.woodType.displayName} · ${product.serialLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Tag("Passport")
                    if (product.isFavourite) Icon(Icons.Rounded.Favorite, contentDescription = "Favourite", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun FilterRow(selected: CollectionFilter, onSelect: (CollectionFilter) -> Unit, modifier: Modifier = Modifier) {
    val options: List<Pair<CollectionFilter, String>> = buildList {
        add(CollectionFilter.All to "All")
        add(CollectionFilter.Favourites to "Favourites")
        Shelf.entries.forEach { add(CollectionFilter.OnShelf(it) to it.label) }
    }
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = sideBarContentPadding(horizontal = GridSidePadding, top = 4.dp, bottom = 4.dp),
    ) {
        items(options, key = { it.second }) { (filter, label) ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = { Text(label) },
                leadingIcon = if (filter == CollectionFilter.Favourites) {
                    { Icon(Icons.Rounded.Favorite, contentDescription = null) }
                } else {
                    null
                },
            )
        }
    }
}
