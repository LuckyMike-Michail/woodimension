package com.woodimension.wear

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.ui.collection.ShelfDust
import com.woodimension.app.ui.collection.drawShelfLamp
import com.woodimension.shared.watch.WatchPiece
import com.woodimension.shared.watch.WatchProduct
import com.woodimension.shared.watch.WatchProductGroup
import com.woodimension.shared.watch.WatchSnapshot

// ─────────────────────────────── shop ───────────────────────────────

/**
 * The Shop, like the phone's: every product, including the ones on their way, with a Filter for type, price, wood and
 * availability. The choices in use show as chips under the Filter button; tap one to take it away. Ordering stays on
 * the phone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShopScreen(snapshot: WatchSnapshot?, onOpen: (String) -> Unit, onRing: (RingDestination) -> Unit) {
    val filter by ShopFilterState.filter.collectAsStateWithLifecycle()
    val products = snapshot?.products.orEmpty()
    val shown = remember(products, filter) { filter.apply(products) }
    ListScreen(RingDestination.Shop, onRing) { spec ->
        item { Header(spec, "Shop") }
        if (products.isEmpty()) {
            item { Paragraph(spec, "Open Woodimension on your phone to bring the Shop to your watch.") }
            return@ListScreen
        }
        item {
            WatchButton(
                spec, if (filter.activeCount > 0) "Filter (${filter.activeCount})" else "Filter", filter.sort.label, Icons.Rounded.FilterList,
                if (filter.activeCount > 0) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
            ) { onOpen("filter") }
        }
        val chips = filter.chips()
        if (chips.isNotEmpty()) {
            item {
                FlowRow(
                    Modifier.fillMaxWidth().transformedHeight(this, spec).animateContentSize(watchSpring(0.8f)),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    chips.forEach { chip ->
                        RemovableChip(chip.label) { ShopFilterState.filter.value = chip.remove(ShopFilterState.filter.value) }
                    }
                }
            }
        }
        item { Paragraph(spec, if (shown.size == 1) "1 product" else "${shown.size} products") }
        if (shown.isEmpty()) {
            item { WatchButton(spec, "Clear filter", "Show every product", Icons.Rounded.Close, ButtonDefaults.outlinedButtonColors()) { ShopFilterState.filter.value = filter.cleared() } }
        }
        shown.forEach { p -> item { ProductButton(spec, p) { onOpen("product/${p.id}") } } }
        item { Paragraph(spec, "To order, open the Shop in Woodimension on your phone.") }
    }
}

/** A chosen filter, with a cross to take it away. */
@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    PressScale { interaction ->
        Row(
            Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)
                .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current, onClick = onRemove)
                .padding(start = 9.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                .semantics { contentDescription = "$label. Tap to remove." },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1)
            Spacer(Modifier.width(3.dp))
            Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(12.dp))
        }
    }
}

/** The Shop's Filter: type, price, wood, availability and order. Each change shows in the Shop straight away. */
@Composable
fun FilterScreen(products: List<WatchProduct>, onDone: () -> Unit) {
    val filter by ShopFilterState.filter.collectAsStateWithLifecycle()
    fun set(next: WatchShopFilter) { ShopFilterState.filter.value = next }
    val categories = remember(products) { products.map { it.category }.distinct() }
    val woods = remember(products) { products.flatMap { it.woods }.distinct() }
    ListScreen { spec ->
        item { Header(spec, "Filter") }
        item {
            val count = filter.apply(products).size
            WatchButton(spec, "Show $count ${if (count == 1) "product" else "products"}", null, colors = ButtonDefaults.buttonColors()) { onDone() }
        }
        if (filter.activeCount > 0) item { WatchButton(spec, "Clear all", null, Icons.Rounded.Close, ButtonDefaults.outlinedButtonColors()) { set(filter.cleared()) } }
        item { Header(spec, "Type") }
        categories.forEach { c ->
            item { Check(spec, categoryName(c), c in filter.categories) { on -> set(filter.copy(categories = if (on) filter.categories + c else filter.categories - c)) } }
        }
        item { Header(spec, "Price") }
        WatchPriceBand.entries.forEach { b ->
            item { Check(spec, b.label, b in filter.prices) { on -> set(filter.copy(prices = if (on) filter.prices + b else filter.prices - b)) } }
        }
        if (woods.size > 1) {
            item { Header(spec, "Wood") }
            woods.forEach { w -> item { Check(spec, w, w in filter.woods) { on -> set(filter.copy(woods = if (on) filter.woods + w else filter.woods - w)) } } }
        }
        item { Header(spec, "Availability") }
        WatchProductGroup.entries.forEach { a ->
            item { Check(spec, a.label, a in filter.availability) { on -> set(filter.copy(availability = if (on) filter.availability + a else filter.availability - a)) } }
        }
        item { Header(spec, "Order") }
        WatchShopSort.entries.forEach { s ->
            item {
                RadioButton(
                    selected = filter.sort == s, onSelect = { set(filter.copy(sort = s)) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                    label = { Text(s.label) },
                )
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.Check(spec: TransformationSpec, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SwitchButton(
        checked = checked, onCheckedChange = onChange,
        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
        label = { Text(label, maxLines = 2) },
    )
}

/** One product: what it is, its price, woods, size and whether it can be ordered now. */
@Composable
fun ProductScreen(p: WatchProduct) {
    ListScreen { spec ->
        item {
            Box(Modifier.transformedHeight(this, spec), contentAlignment = Alignment.Center) {
                val reduce = LocalWatchReduceMotion.current
                val motion = LocalWatchMotion.current
                val s = remember { androidx.compose.animation.core.Animatable(if (reduce) 1f else 0.3f) }
                LaunchedEffect(Unit) { if (!reduce) s.animateTo(1f, motion.spring(0.45f, 300f)) }
                Box(Modifier.graphicsLayer { scaleX = s.value; scaleY = s.value }) { WoodSwatch(p.woods.firstOrNull() ?: "birch", size = 40) }
            }
        }
        item { Text(categoryName(p.category) + if (p.featured) " · Featured" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.transformedHeight(this, spec)) }
        item { Text(p.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.transformedHeight(this, spec)) }
        if (p.tagline.isNotBlank()) item { Paragraph(spec, p.tagline) }
        if (p.price.isNotBlank()) item { Fact(spec, "Price", p.price) }
        if (p.availability.isNotBlank()) item { Fact(spec, "Availability", p.availability) }
        if (p.materials.isNotBlank()) item { Fact(spec, "Wood", p.materials) }
        item { Fact(spec, "Size", p.dimensions.ifBlank { "Not published yet" }) }
        item {
            Paragraph(
                spec,
                if (p.group == WatchProductGroup.AvailableNow) "To order it, open Shop › ${p.name} in Woodimension on your phone."
                else "It can't be ordered yet. Keep an eye on the Shop on your phone.",
            )
        }
    }
}

// ─────────────────────────────── discover ───────────────────────────────

/** Discover: news from the workshop, how it works and the woods Woodimension uses (as on the phone). */
@Composable
fun DiscoverScreen(snapshot: WatchSnapshot?, onOpen: (String) -> Unit, onRing: (RingDestination) -> Unit) {
    ListScreen(RingDestination.Discover, onRing) { spec ->
        item { Header(spec, "Discover") }
        snapshot?.updates?.forEach { note ->
            item {
                androidx.wear.compose.material3.Card(
                    border = LocalWatchBorder.current, onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                    colors = androidx.wear.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) { Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer) }
            }
        }
        item { Header(spec, "News from the workshop") }
        val news = snapshot?.news.orEmpty()
        if (news.isEmpty()) item { Paragraph(spec, "Nothing new from Woodimension.") }
        news.forEach { n -> item { NewsCard(spec, n) } }
        item { Header(spec, "How it works") }
        item { HowItWorksRow(Modifier.transformedHeight(this, spec)) }
        item { Paragraph(spec, "Design your piece on your phone, send it to Woodimension, then collect it with your pickup code.") }
        item { Header(spec, "Our woods") }
        WoodType.entries.forEach { w ->
            item {
                WatchButton(
                    spec, w.displayName, if (w.isAvailable) "Available now" else "Coming soon", iconContent = { WoodSwatch(w.displayName) },
                    colors = if (w.isAvailable) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.outlinedButtonColors(),
                ) {
                    ShopFilterState.filter.value = WatchShopFilter(woods = setOf(w.displayName))
                    onRing(RingDestination.Shop)
                }
            }
        }
        if ((snapshot?.badgeTotal ?: 0) > 0) {
            item { Header(spec, "Badges") }
            item { WatchButton(spec, "Your badges", "${snapshot!!.badges.size} of ${snapshot.badgeTotal}") { onOpen("badges") } }
        }
    }
}

// ─────────────────────────────── collection ───────────────────────────────

/** My collection in a grid, a list or on a shelf (the phone's joined Grid, List and Shelf buttons). */
@Composable
fun CollectionScreen(pieces: List<WatchPiece>, settings: WatchSettings, store: WatchSettingsStore, onOpen: (Int) -> Unit, onRing: (RingDestination) -> Unit) {
    val sorted = pieces.withIndex().sortedWith(compareByDescending<IndexedValue<WatchPiece>> { it.value.favourite }.thenByDescending { it.value.registeredAt })
    ListScreen(RingDestination.Collection, onRing) { spec ->
        item { Header(spec, "My collection") }
        if (pieces.isEmpty()) {
            item { Paragraph(spec, "No pieces yet. Register one with its certificate code in Woodimension on your phone.") }
            return@ListScreen
        }
        item { ViewButtons(settings.collectionView, Modifier.transformedHeight(this, spec)) { v -> store.update { it.copy(collectionView = v) } } }
        when (settings.collectionView) {
            CollectionView.List -> sorted.forEach { (i, p) ->
                item { WatchButton(spec, (if (p.favourite) "★ " else "") + p.name, "${p.wood} ${p.kind.lowercase()}", iconContent = { WoodSwatch(p.wood) }) { onOpen(i) } }
            }
            CollectionView.Grid -> sorted.chunked(2).forEach { pair ->
                item {
                    Row(Modifier.fillMaxWidth().transformedHeight(this, spec), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { (i, p) -> GridTile(p, Modifier.weight(1f)) { onOpen(i) } }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            CollectionView.Shelf -> {
                item { Shelf(sorted, settings.shelfLamp, Modifier.transformedHeight(this, spec), onOpen) }
                item {
                    SwitchButton(
                        checked = settings.shelfLamp, onCheckedChange = { on -> store.update { it.copy(shelfLamp = on) } },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                        icon = { Icon(Icons.Rounded.Lightbulb, contentDescription = null) },
                        secondaryLabel = { Text("A lamp over your shelf") }, label = { Text("Shelf lighting") },
                    )
                }
            }
        }
    }
}

/**
 * Grid, List and Shelf as one row of joined buttons. The chosen one turns fully round and takes the theme colour;
 * each squashes a little while pressed, and its corners spring as it's chosen.
 */
@Composable
private fun ViewButtons(selected: CollectionView, modifier: Modifier = Modifier, onSelect: (CollectionView) -> Unit) {
    val icons: Map<CollectionView, ImageVector> = mapOf(CollectionView.Grid to Icons.Rounded.GridView, CollectionView.List to Icons.AutoMirrored.Rounded.ViewList, CollectionView.Shelf to Icons.Rounded.ViewModule)
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        CollectionView.entries.forEachIndexed { i, v ->
            val on = v == selected
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val reduce = LocalWatchReduceMotion.current
            val outer = 20.dp
            val inner by animateDpAsState(if (on || pressed) 20.dp else 5.dp, watchSpring(0.5f, 500f), label = "joinedCorner")
            val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed && !reduce) 0.9f else 1f, watchSpring(0.45f, 700f), label = "joinedPress")
            val weight by androidx.compose.animation.core.animateFloatAsState(if (on) 1.25f else 1f, watchSpring(0.6f, 500f), label = "joinedWidth")
            val shape = RoundedCornerShape(
                topStart = if (i == 0) outer else inner, bottomStart = if (i == 0) outer else inner,
                topEnd = if (i == CollectionView.entries.size - 1) outer else inner, bottomEnd = if (i == CollectionView.entries.size - 1) outer else inner,
            )
            Row(
                Modifier.weight(weight).height(38.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(shape)
                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current) {
                        if (!on) { haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick); onSelect(v) }
                    }
                    .semantics { role = Role.Tab; this.selected = on; contentDescription = v.label },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                val pop = remember { androidx.compose.animation.core.Animatable(1f) }
                val motion = LocalWatchMotion.current
                LaunchedEffect(on) { if (on && !reduce) { pop.snapTo(0.6f); pop.animateTo(1f, motion.spring(0.4f, 500f)) } }
                Icon(
                    icons.getValue(v), contentDescription = null, tint = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = (1f - pop.value) * -30f },
                )
            }
        }
    }
}

@Composable
private fun GridTile(p: WatchPiece, modifier: Modifier = Modifier, onClick: () -> Unit) {
    PressScale(modifier) { interaction ->
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current, onClick = onClick)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WoodSwatch(p.wood, size = 30)
            Spacer(Modifier.height(4.dp))
            Text((if (p.favourite) "★ " else "") + p.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Your pieces standing on wooden planks, three to a shelf. With Shelf lighting, the phone's lamp hangs over them
 * (shared drawing), swaying a little with dust floating in its light; still with Reduce motion or Performance.
 */
@Composable
private fun Shelf(pieces: List<IndexedValue<WatchPiece>>, lamp: Boolean, modifier: Modifier = Modifier, onOpen: (Int) -> Unit) {
    val still = LocalWatchReduceMotion.current || LocalWatchPerformance.current == WatchPerformance.Performance
    var t by remember { mutableFloatStateOf(0f) }
    if (lamp && !still) {
        LaunchedEffect(Unit) {
            val from = t
            val start = withFrameNanos { it }
            while (true) withFrameNanos { t = from + (it - start) / 1_000_000_000f }
        }
    }
    val dust = remember { ShelfDust.make() }
    val plank = Color(0xFFEBD3AE)
    val grain = Color(0xFFC9A57A)
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .drawWithContent { drawContent(); if (lamp) drawShelfLamp(t, dust) }
            .padding(start = 12.dp, end = 12.dp, top = if (lamp) 60.dp else 14.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        pieces.chunked(3).forEach { row ->
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    row.forEach { (i, p) ->
                        PressScale(Modifier.weight(1f)) { interaction ->
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                    .background(Brush.verticalGradient(listOf(woodColor(p.wood), woodColor(p.wood).copy(alpha = 0.85f))))
                                    .border(1.dp, grain, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                    .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current) { onOpen(i) }
                                    .semantics { contentDescription = p.name },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(p.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Color(0xFF5C3A1E))
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(plank, grain))))
                Box(Modifier.fillMaxWidth().height(4.dp).padding(horizontal = 4.dp).background(Color.Black.copy(alpha = 0.14f), RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)))
            }
        }
    }
}
