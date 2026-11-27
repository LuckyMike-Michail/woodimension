package com.woodimension.app.ui.collection

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import com.woodimension.app.ui.TabTitle
import com.woodimension.app.ui.navigation.TopLevelDestination
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.Shelf
import com.woodimension.app.designsystem.component.EmptyState
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.designsystem.component.ShapeCycleArt
import com.woodimension.app.ui.tabScreenInsets
import com.woodimension.app.ui.common.OwnedProductCard

@Composable
fun CollectionScreen(
    onRegisterProduct: () -> Unit,
    onOpenProduct: (Long) -> Unit,
    viewModel: CollectionViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberWoodHaptics()

    TabTitle(
        destination = TopLevelDestination.Collection,
        title = "My collection",
        subtitle = when (state.all.size) {
            0 -> null
            1 -> "1 product"
            else -> "${state.all.size} products"
        },
    )

    Scaffold(
        contentWindowInsets = tabScreenInsets(),
        floatingActionButton = {
            AnimatedVisibility(visible = state.all.isNotEmpty()) {
                LargeFloatingActionButton(
                    onClick = {
                        haptics.click()
                        onRegisterProduct()
                    },
                    shape = RoundedCornerShape(32.dp),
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
                    message = "Register a Woodimension product with the code on its printed certificate to start your collection.",
                    actionLabel = "Register a product",
                    onAction = onRegisterProduct,
                    // Turns and twists through circle, cookies and clovers, a new shape every 2.5 s.
                    art = { ShapeCycleArt(Icons.Rounded.CollectionsBookmark, size = 104.dp) },
                )
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(
                    start = GridSidePadding, end = GridSidePadding,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 120.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "filters") {
                    FilterRow(
                        state.filter,
                        onSelect = {
                            haptics.tick()
                            viewModel.setFilter(it)
                        },
                        // The grid has 16dp side padding; stretch the chip row across it so the
                        // chips scroll right to the screen edges instead of being cut off 16dp in.
                        modifier = Modifier.layout { measurable, constraints ->
                            val bleed = GridSidePadding.roundToPx()
                            val width = constraints.maxWidth + bleed * 2
                            val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                            layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed, 0) }
                        },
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
                items(state.visible, key = { it.id }) { product ->
                    OwnedProductCard(
                        product = product,
                        onClick = { onOpenProduct(product.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

/** Side padding of the product grid. */
private val GridSidePadding = 16.dp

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
        // First and last chips line up with the cards below.
        contentPadding = PaddingValues(horizontal = GridSidePadding, vertical = 4.dp),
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
