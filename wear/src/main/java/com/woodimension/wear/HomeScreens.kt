package com.woodimension.wear

import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.curvedText
import androidx.wear.compose.material3.placeholder
import androidx.wear.compose.material3.placeholderShimmer
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.woodimension.app.data.model.HomeWidget
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.SeasonAction
import com.woodimension.app.data.model.SeasonIcon
import com.woodimension.app.data.model.SeasonalBanner
import com.woodimension.app.data.model.Seasons
import com.woodimension.app.designsystem.shapes.toPath
import com.woodimension.app.ui.home.drawFestiveScene
import com.woodimension.app.ui.home.festiveFlakes
import com.woodimension.app.ui.home.skyAt
import com.woodimension.shared.watch.WatchBadge
import com.woodimension.shared.watch.WatchDesign
import com.woodimension.shared.watch.WatchOrderGroup
import com.woodimension.shared.watch.WatchProduct
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/**
 * Home, like the phone app's: the seasonal banner, your designs, shortcuts into the Shop, featured products, how it
 * works, news, your pieces and badges, in the order you choose (the pen at the top: Customise Home). My orders, the
 * pickup code and your latest order sit at the top, since Orders moved off the ring.
 */
@Composable
fun HomeScreen(state: WatchState, settings: WatchSettings, settingsStore: WatchSettingsStore, onOpen: (String) -> Unit, onRing: (RingDestination) -> Unit) {
    val context = LocalContext.current
    val store = remember { WatchStore.get(context) }
    val readySeen by store.readySeen.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snapshot = state.snapshot
    var syncing by remember { mutableStateOf(false) }
    // The answer to Sync now, shown as a confirmation: true = the phone got the request, false = it couldn't be reached.
    var synced by remember { mutableStateOf<Boolean?>(null) }
    val shop: (Set<String>) -> Unit = { categories -> ShopFilterState.showOnly(categories); onRing(RingDestination.Shop) }
    ListScreen(RingDestination.Home, onRing) { spec ->
        item { HomeTitle(spec, "Woodimension") { onOpen("customise") } }
        if (snapshot?.demo == true) item { Text("Demo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().edgeTransform(this, spec)) }
        item { SyncBadge(state.receivedAt, modifier = Modifier.edgeTransform(this, spec)) }
        if (state.phoneNewer) item {
            // The phone app is newer than this watch app: its copies can't be read until the watch app is updated.
            Card(border = LocalWatchBorder.current, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text("Update the watch app", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                Text("Your phone has a newer Woodimension. Install the matching watch app to see the latest here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
        if (snapshot == null) {
            item { Paragraph(spec, "Waiting for your phone. Open Woodimension on it, or tap Sync now.") }
            // Where your orders and the rest will appear, shimmering until the first copy arrives.
            repeat(2) { item { LoadingButton(spec) } }
        } else {
            if (!settings.appTourOffered) {
                item {
                    TourOffer(spec, onStart = { settingsStore.update { it.copy(appTourOffered = true) }; WatchAppTour.start() },
                        onLater = { settingsStore.update { it.copy(appTourOffered = true) } })
                }
            }
            // Newly ready: a card that pops in with a buzz, once per order.
            snapshot.orders.firstOrNull { it.group == WatchOrderGroup.Ready && it.pickupCode != null && it.reference !in readySeen }?.let { o ->
                item {
                    ReadyCard(o, spec, onShowCode = { store.markReadySeen(o.reference); onOpen(route("qr", o.key)) }, onDismiss = { store.markReadySeen(o.reference) })
                }
            }
            // Something ready to collect: the pickup code is one tap away, and gently pulses.
            snapshot.orders.firstOrNull { it.group == WatchOrderGroup.Ready && it.pickupCode != null && it.reference in readySeen }?.let { o ->
                item {
                    val pulse = pulseScale()
                    WatchButton(
                        spec, "Pickup code", o.name, Icons.Rounded.QrCode2, ButtonDefaults.buttonColors(),
                        modifier = Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse },
                    ) { onOpen(route("qr", o.key)) }
                }
            }
            // My orders: on the phone it's the arrow beside Resume; here it leads Home.
            item {
                val active = snapshot.orders.count { it.group == WatchOrderGroup.Active || it.group == WatchOrderGroup.Waiting || it.group == WatchOrderGroup.Ready }
                WatchButton(
                    spec, "My orders",
                    if (active > 0) "${countUp(active)} in progress" else countText(snapshot.orders.size, "order", "orders"),
                    Icons.Rounded.ReceiptLong, ButtonDefaults.filledTonalButtonColors(),
                ) { onOpen("orders") }
            }
            snapshot.headline?.let { order ->
                item { HeadlineCard(order, spec) { onOpen(route("order", order.key)) } }
            }
            snapshot.updates.forEach { note ->
                item {
                    Card(border = LocalWatchBorder.current, onClick = { onRing(RingDestination.Discover) }, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
            settings.homeLayout.forEach { widget ->
                homeWidget(widget, spec, state, settings, settingsStore, onOpen, onRing, shop)
            }
            if (settings.homeLayout.isEmpty()) item { Paragraph(spec, "Home is empty. Tap the pen at the top to add things back.") }
        }
        item {
            WatchButton(
                spec, if (syncing) "Asking your phone…" else "Sync now", rememberUpdatedText(state.receivedAt), colors = ButtonDefaults.outlinedButtonColors(), enabled = !syncing,
                iconContent = { SyncIcon(spinning = syncing) },
            ) {
                syncing = true
                scope.launch {
                    val ok = PhoneLink.requestSync(context)
                    syncing = false
                    synced = ok
                }
            }
        }
    }
    val curved = androidx.wear.compose.material3.ConfirmationDialogDefaults.curvedTextStyle
    androidx.wear.compose.material3.SuccessConfirmationDialog(
        visible = synced == true, onDismissRequest = { synced = null }, colors = successDialogColors(),
        curvedText = { curvedText("Syncing", style = curved) },
    )
    androidx.wear.compose.material3.FailureConfirmationDialog(
        visible = synced == false, onDismissRequest = { synced = null }, colors = failureDialogColors(),
        curvedText = { curvedText("No phone", style = curved) },
    ) { androidx.wear.compose.material3.ConfirmationDialogDefaults.ConnectionFailureIcon() }
}

/** One part of Home. */
private fun TransformingLazyColumnScope.homeWidget(
    widget: HomeWidget, spec: TransformationSpec, state: WatchState, settings: WatchSettings, settingsStore: WatchSettingsStore,
    onOpen: (String) -> Unit, onRing: (RingDestination) -> Unit, shop: (Set<String>) -> Unit,
) {
    val snapshot = state.snapshot ?: return
    when (widget) {
        HomeWidget.Seasonal -> item {
            SeasonalBannerCard(spec, Seasons.forDate(LocalDate.now()), settings.bannerTime,
                onTime = { settingsStore.update { it.copy(bannerTime = it.bannerTime.next()) } },
                onAction = { action ->
                    when (action) {
                        is SeasonAction.Shop -> shop(action.categories.map { it.id }.toSet())
                        is SeasonAction.Design -> shop(setOf(action.category.id))
                    }
                })
        }
        // Ideas open Creative Studio, which is on the phone only.
        HomeWidget.Ideas -> Unit
        HomeWidget.Designs -> {
            item { Header(spec, "Your designs") }
            if (snapshot.designs.isEmpty()) {
                item { Paragraph(spec, "Design a keychain, bookmark or coaster in Creative Studio on your phone, and it shows up here.") }
            } else {
                snapshot.designs.take(3).forEach { d -> item { DesignCard(spec, d) { onOpen(route("design", d.key)) } } }
                if (snapshot.designs.size > 3) item { WatchButton(spec, "All designs", "${snapshot.designs.size} designs", Icons.Rounded.Palette, ButtonDefaults.outlinedButtonColors()) { onOpen("designs") } }
            }
        }
        HomeWidget.Categories -> {
            item { Header(spec, "Categories") }
            item { CategoryGrid(spec, shop) }
        }
        HomeWidget.Featured -> {
            val featured = snapshot.products.filter { it.featured }.take(3)
            if (featured.isNotEmpty()) {
                item { Header(spec, "Featured") }
                featured.forEach { p -> item { ProductButton(spec, p) { onOpen("product/${p.id}") } } }
            }
        }
        HomeWidget.HowItWorks -> {
            item { Header(spec, "How it works") }
            item { HowItWorksRow(Modifier.edgeTransform(this, spec)) }
        }
        HomeWidget.News -> if (snapshot.news.isNotEmpty()) {
            item { Header(spec, "News from the workshop") }
            snapshot.news.take(2).forEach { n -> item { NewsCard(spec, n) } }
            if (snapshot.news.size > 2) item { WatchButton(spec, "More news", "In Discover", colors = ButtonDefaults.outlinedButtonColors()) { onRing(RingDestination.Discover) } }
        }
        HomeWidget.Pieces -> if (snapshot.pieces.isNotEmpty()) {
            item { Header(spec, "Your pieces") }
            snapshot.pieces.sortedByDescending { it.registeredAt }.take(3).forEach { p ->
                item { WatchButton(spec, p.name, "${p.wood} ${p.kind.lowercase()}", iconContent = { WoodSwatch(p.wood) }) { onOpen(route("piece", p.key)) } }
            }
        }
        HomeWidget.Badges -> if (snapshot.badgeTotal > 0) {
            item { Header(spec, "Badges (${snapshot.badges.size}/${snapshot.badgeTotal})") }
            item { BadgeRow(spec, snapshot.badges) { onOpen("badges") } }
        }
    }
}

/** "Woodimension", with the pen (Customise Home) beside it. */
@Composable
private fun TransformingLazyColumnItemScope.HomeTitle(spec: TransformationSpec, title: String, onCustomise: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().edgeTransform(this, spec).padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Spacer(Modifier.width(4.dp))
        IconButton(onClick = onCustomise, modifier = Modifier.size(32.dp).semantics { contentDescription = "Customise Home" }) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

/** "Want a quick look around?": offered once, after the welcome tour or the update to this version. */
@Composable
private fun TransformingLazyColumnItemScope.TourOffer(spec: TransformationSpec, onStart: () -> Unit, onLater: () -> Unit) {
    Card(
        onClick = onStart, border = LocalWatchBorder.current, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Text("New: a quick look around", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text("Home, Collection, Discover and the Shop, like the phone app. Tap for a short tour.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        TwoButtons("Show me", onStart, "Not now", onLater, Modifier.padding(top = 4.dp))
    }
}

// ─────────────────────────────── seasonal banner ───────────────────────────────

private fun SeasonIcon.vector(): ImageVector = when (this) {
    SeasonIcon.Gift -> Icons.Rounded.CardGiftcard
    SeasonIcon.Sparkle -> Icons.Rounded.AutoAwesome
    SeasonIcon.Heart -> Icons.Rounded.Favorite
    SeasonIcon.Flower -> Icons.Rounded.LocalFlorist
    SeasonIcon.Book -> Icons.Rounded.Book
    SeasonIcon.Sun -> Icons.Rounded.WbSunny
    SeasonIcon.School -> Icons.Rounded.School
    SeasonIcon.Cup -> Icons.Rounded.Coffee
}

/** What the banner's button says on the watch (Creative Studio stays on the phone, so a design goes to the Shop). */
private fun SeasonalBanner.watchButton(): String = when (val a = action) {
    is SeasonAction.Shop -> button
    is SeasonAction.Design -> "See ${a.category.shortName.lowercase()}s"
}

/** The hour the banner shows: the clock (Live) or the time picked with its clock button. */
@Composable
private fun bannerHour(time: BannerTime): Float {
    var now by remember { mutableFloatStateOf(LocalTime.now().let { it.hour + it.minute / 60f }) }
    LaunchedEffect(time) {
        while (time == BannerTime.Live) {
            delay(60_000)
            now = LocalTime.now().let { it.hour + it.minute / 60f }
        }
    }
    return time.hour ?: now
}

/**
 * The phone's seasonal banner. At Christmas it's the same snowy scene (drawn by the shared design kit, a little
 * smaller to suit the watch), following the time of day; the clock button picks a time or goes back to Live.
 */
@Composable
private fun TransformingLazyColumnItemScope.SeasonalBannerCard(
    spec: TransformationSpec, banner: SeasonalBanner, time: BannerTime, onTime: () -> Unit, onAction: (SeasonAction) -> Unit,
) {
    if (!banner.festive) {
        Card(
            onClick = { onAction(banner.action) }, border = LocalWatchBorder.current, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
            transformation = SurfaceTransformation(spec), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(banner.icon.vector(), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(banner.eyebrow, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Text(banner.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(banner.watchButton() + " ›", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 2.dp))
        }
        return
    }
    val hour = bannerHour(time)
    val sky = remember(hour) { skyAt(hour) }
    // Snow falls for a while, then rests (all the time on Quality), so the banner doesn't keep the watch busy.
    val t = sceneTime(2.6f)
    val flakes = remember { festiveFlakes(30) }
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier.fillMaxWidth().edgeTransform(this, spec).height(150.dp).clip(shape).clickable { onAction(banner.action) }
            .semantics { contentDescription = "${banner.eyebrow}. ${banner.title}. ${banner.watchButton()}" },
    ) {
        // The phone's scene, laid out larger and shrunk to fit, so the cottage and snowman suit the small screen.
        val shrink = 0.68f
        Canvas(
            Modifier.layout { measurable, constraints ->
                val w = (constraints.maxWidth / shrink).toInt()
                val h = (constraints.maxHeight / shrink).toInt()
                val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
            }.graphicsLayer {
                scaleX = shrink; scaleY = shrink
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
            },
        ) { drawFestiveScene(sky, t.value, flakes) }
        Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 52.dp, top = 30.dp, bottom = 12.dp)) {
            Text(banner.eyebrow, style = MaterialTheme.typography.labelSmall, color = sky.eyebrow, fontWeight = FontWeight.Bold)
            Text(banner.title, style = MaterialTheme.typography.titleSmall, color = sky.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            Text(
                banner.watchButton(), style = MaterialTheme.typography.labelMedium, color = Color(0xFF10233F),
                modifier = Modifier.background(Color.White.copy(alpha = 0.92f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        // The clock button: Live, sunrise, day, sunset, night.
        Row(
            Modifier.align(Alignment.TopEnd).padding(top = 26.dp, end = 12.dp).clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f)).clickable(onClick = onTime).padding(horizontal = 6.dp, vertical = 3.dp)
                .semantics { contentDescription = "Time of day: ${time.label}. Tap to change." },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(3.dp))
            Text(time.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

// ─────────────────────────────── designs ───────────────────────────────

@Composable
private fun TransformingLazyColumnItemScope.DesignCard(spec: TransformationSpec, d: WatchDesign, onClick: () -> Unit) {
    val context = LocalContext.current
    Card(onClick = onClick, border = LocalWatchBorder.current, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                d.design?.let { DesignPreview(it, Modifier.size(36.dp)) } ?: Icon(Icons.Rounded.Palette, contentDescription = null)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(d.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    categoryName(d.category) + if (d.updatedAt > 0) " · " + DateUtils.getRelativeTimeSpanString(d.updatedAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE) else "",
                    style = MaterialTheme.typography.bodyExtraSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun DesignsScreen(designs: List<WatchDesign>, onOpen: (String) -> Unit) {
    ListScreen { spec ->
        item { Header(spec, "Your designs") }
        designs.forEach { d -> item { DesignCard(spec, d) { onOpen(d.key) } } }
        item { Paragraph(spec, "Your latest ${designs.size} designs from your phone.") }
    }
}

/** One design: a bigger preview, and where to carry on (Creative Studio is on the phone). */
@Composable
fun DesignScreen(d: WatchDesign) {
    val context = LocalContext.current
    // Resume on phone: opens this design in Creative Studio on the phone (older phones don't send its number).
    val phone = rememberOpenOnPhone()
    ListScreen(edgeButton = if (d.id > 0) ({ WatchEdgeButton("Resume", icon = Icons.Rounded.PhoneAndroid) { phone.open(com.woodimension.shared.watch.WatchLink.designLink(d.id)) } }) else null) { spec ->
        item { Text(categoryName(d.category), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.edgeTransform(this, spec)) }
        item { Text(d.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.edgeTransform(this, spec)) }
        d.design?.let { json -> item { DesignPreview(json, Modifier.edgeTransform(this, spec)) } }
        item { Fact(spec, "Status", if (d.complete) "Ready to send" else "Draft") }
        if (d.updatedAt > 0) item { Fact(spec, "Edited", DateUtils.formatDateTime(context, d.updatedAt, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)) }
        item { Paragraph(spec, if (d.id > 0) "Tap Resume to carry on in Creative Studio on your phone." else "To carry on, tap Resume on Home in Woodimension on your phone.") }
    }
    phone.Dialogs()
}

// ─────────────────────────────── shortcuts, how it works, news ───────────────────────────────

private class CategoryShortcut(val label: String, val icon: ImageVector, val ids: Set<String>)

private val Shortcuts = listOf(
    CategoryShortcut("Keychains", Icons.Rounded.Workspaces, setOf(ProductCategory.Keychain.id)),
    CategoryShortcut("Coasters", Icons.Rounded.Coffee, setOf(ProductCategory.Coaster.id)),
    CategoryShortcut("Bookmarks", Icons.Rounded.Book, setOf(ProductCategory.Bookmark.id)),
    CategoryShortcut("Desk decor", Icons.Rounded.Storefront, DeskDecorIds),
)

/** Keychains, coasters, bookmarks and desk decor: two by two, each opening the Shop filtered to it. */
@Composable
private fun TransformingLazyColumnItemScope.CategoryGrid(spec: TransformationSpec, onShop: (Set<String>) -> Unit) {
    Column(Modifier.fillMaxWidth().edgeTransform(this, spec), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Shortcuts.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                pair.forEach { c ->
                    PressScale(Modifier.weight(1f)) { interaction ->
                        // Icon above the name, so whole names ("Desk decor") fit two to a row.
                        Column(
                            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current) { onShop(c.ids) }
                                .semantics { contentDescription = c.label },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(c.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(c.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

/** Design, we engrave, ready to collect. */
@Composable
fun HowItWorksRow(modifier: Modifier = Modifier) {
    val steps = listOf(Icons.Rounded.Palette to "You design", Icons.Rounded.AutoAwesome to "We engrave", Icons.Rounded.QrCode2 to "You collect")
    Row(modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        steps.forEachIndexed { i, (icon, label) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(Modifier.size(30.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                }
                Text("${i + 1}. $label", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
}

/** A news post that opens to its full text when tapped. */
@Composable
fun TransformingLazyColumnItemScope.NewsCard(spec: TransformationSpec, n: com.woodimension.shared.watch.WatchNews) {
    // Closes again if a new copy puts a different post in this place.
    var open by remember(n.title) { mutableStateOf(false) }
    // A Material 3 Expressive title card: the headline, the summary (tap for all of it), then its tag.
    androidx.wear.compose.material3.TitleCard(
        onClick = { open = !open },
        title = { Text(n.title, style = MaterialTheme.typography.titleSmall) },
        subtitle = if (n.tag.isNotBlank()) ({ TagChip(n.tag) }) else null,
        border = LocalWatchBorder.current, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
    ) {
        Text(
            n.summary, style = MaterialTheme.typography.bodySmall, maxLines = if (open) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.animateContentSize(watchSpring(0.8f)),
        )
    }
}

// ─────────────────────────────── badges ───────────────────────────────

/** A badge in the phone's outline and colours, with its first letter. */
@Composable
fun BadgeMark(badge: WatchBadge, size: Int = 30) {
    val (fill, mark) = WatchShapes.badgeColours(badge.tone)
    val polygon = remember(badge.shape) { WatchShapes.badge(badge.shape) }
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawPath(polygon.toPath(Rect(0f, 0f, this.size.width, this.size.height)), fill) }
        Text(badge.title.take(1), style = MaterialTheme.typography.labelMedium, color = mark, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TransformingLazyColumnItemScope.BadgeRow(spec: TransformationSpec, badges: List<WatchBadge>, onOpen: () -> Unit) {
    Card(onClick = onOpen, border = LocalWatchBorder.current, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
        if (badges.isEmpty()) {
            Text("Badges unlock as you register products, design, learn and explore. No streaks, no pressure.", style = MaterialTheme.typography.bodySmall)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                badges.take(4).forEach { BadgeMark(it) }
            }
            Text(badges.first().title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
fun BadgesScreen(badges: List<WatchBadge>, total: Int) {
    ListScreen { spec ->
        item { Header(spec, "Badges (${badges.size}/$total)") }
        if (badges.isEmpty()) item { Paragraph(spec, "None yet. Badges unlock as you register products, design, learn and explore.") }
        badges.forEach { b ->
            item {
                Card(border = LocalWatchBorder.current, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BadgeMark(b, 34)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(b.title, style = MaterialTheme.typography.titleSmall)
                            Text(b.description, style = MaterialTheme.typography.bodyExtraSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { Paragraph(spec, "All your badges are in Profile on your phone.") }
    }
}

// ─────────────────────────────── customise home ───────────────────────────────

/** The pen on Home: move parts up or down, remove them, add them back, or go back to the standard Home. */
@Composable
fun CustomiseHomeScreen(settings: WatchSettings, store: WatchSettingsStore) {
    val layout = settings.homeLayout
    fun save(next: List<HomeWidget>) = store.update { it.copy(homeLayout = next) }
    ListScreen { spec ->
        item { Header(spec, "Customise Home") }
        layout.forEachIndexed { i, w ->
            item {
                Card(border = LocalWatchBorder.current, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Text(w.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                        FilledTonalIconButton(onClick = { save(layout.toMutableList().apply { add(i - 1, removeAt(i)) }) }, enabled = i > 0, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move ${w.label} up", modifier = Modifier.size(16.dp))
                        }
                        FilledTonalIconButton(onClick = { save(layout.toMutableList().apply { add(i + 1, removeAt(i)) }) }, enabled = i < layout.size - 1, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move ${w.label} down", modifier = Modifier.size(16.dp))
                        }
                        FilledTonalIconButton(onClick = { save(layout - w) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove ${w.label}", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        val removed = HomeWidget.entries - layout.toSet()
        if (removed.isNotEmpty()) {
            item { Header(spec, "Add back") }
            removed.forEach { w -> item { WatchButton(spec, w.label, w.description, Icons.Rounded.Add, ButtonDefaults.outlinedButtonColors()) { save(layout + w) } } }
        }
        if (layout != HomeWidget.defaults) item { WatchButton(spec, "Standard Home", "Put everything back in place", colors = ButtonDefaults.outlinedButtonColors()) { save(HomeWidget.defaults) } }
    }
}

/** Shrinks its content a little while pressed, and springs back (the phone's joined buttons react the same way). */
@Composable
fun PressScale(modifier: Modifier = Modifier, content: @Composable (androidx.compose.foundation.interaction.MutableInteractionSource) -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalWatchReduceMotion.current
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed && !reduce) 0.92f else 1f, watchSpring(0.45f, 700f), label = "press")
    Box(modifier.graphicsLayer { scaleX = scale; scaleY = scale }) { content(interaction) }
}

/** A product as a button: its name, starting price and whether it can be ordered now. */
@Composable
fun TransformingLazyColumnItemScope.ProductButton(spec: TransformationSpec, p: WatchProduct, onClick: () -> Unit) {
    WatchButton(
        spec, p.name, listOf(p.price, p.availability).filter { it.isNotBlank() }.joinToString(" · "),
        iconContent = { WoodSwatch(p.woods.firstOrNull() ?: "birch") },
        colors = if (p.group == com.woodimension.shared.watch.WatchProductGroup.AvailableNow) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.outlinedButtonColors(),
    ) { onClick() }
}

/** A button-shaped Material 3 Expressive placeholder that shimmers while Home waits for the phone's first copy. */
@Composable
private fun TransformingLazyColumnItemScope.LoadingButton(spec: TransformationSpec) {
    val placeholder = androidx.wear.compose.material3.rememberPlaceholderState(isVisible = true)
    androidx.wear.compose.material3.Button(
        onClick = {}, enabled = false,
        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec).placeholderShimmer(placeholder)
            .semantics { contentDescription = "Waiting for your phone" },
        transformation = SurfaceTransformation(spec),
        colors = ButtonDefaults.filledTonalButtonColors(),
        icon = { Box(Modifier.size(24.dp).placeholder(placeholder, CircleShape)) },
        secondaryLabel = { Text("", Modifier.fillMaxWidth(0.5f).placeholder(placeholder)) },
        label = { Text("", Modifier.fillMaxWidth(0.8f).placeholder(placeholder)) },
    )
}
