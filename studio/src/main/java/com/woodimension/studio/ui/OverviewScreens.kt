package com.woodimension.studio.ui

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Add
import com.woodimension.studio.ui.components.RoundBackButton
import com.woodimension.studio.ui.components.SectionBack
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.ui.components.ColorTile
import com.woodimension.studio.ui.components.ListCard
import com.woodimension.studio.ui.components.OrganicBadge
import com.woodimension.studio.ui.components.OrganicShapes
import com.woodimension.studio.ui.components.SectionTitle
import com.woodimension.studio.ui.components.WoodBanner
import com.woodimension.studio.ui.theme.ThemeChoice

/** The dashboard. Everything on it is read from the backend; nothing is invented. */
@Composable
fun OverviewScreen(viewModel: StudioViewModel, cloud: StudioCloud, settings: StudioSettings, onOpen: (StudioSection) -> Unit = {}) {
    val counts by viewModel.counts.collectAsState()
    val status by viewModel.status.collectAsState()
    val refreshing by viewModel.refreshing.collectAsState()
    val colors = MaterialTheme.colorScheme
    // Pull the page down to reload it.
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WoodBanner("Woodimension Studio", "Data source: ${cloud.environmentLabel}")

        BackendCard(status)

        var editing by remember { mutableStateOf(false) }
        var adding by remember { mutableStateOf(false) }
        // Back leaves edit mode first.
        androidx.activity.compose.BackHandler(enabled = editing) { editing = false }
        if (editing) {
            FilledTonalButton(onClick = { editing = false }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Done")
            }
        } else {
            OutlinedButton(onClick = { editing = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Customise overview")
            }
        }

        val layout = settings.overview
        val shown = layout.filter { it.shown }
        if (shown.isEmpty()) EmptyBox("Nothing on your overview", if (editing) "Tap + below to add a widget." else "Tap Customise overview to choose what appears here.")
        shown.forEachIndexed { index, setting ->
            // Moves within the shown cards; hidden ones keep their place in the saved list.
            fun move(by: Int) {
                val other = shown.getOrNull(index + by) ?: return
                val list = layout.toMutableList()
                val a = list.indexOf(setting); val b = list.indexOf(other)
                list[a] = other; list[b] = setting
                settings.chooseOverview(list)
            }
            key(setting.card) {
                EditableWidget(
                    editing = editing, label = setting.card.label,
                    canMoveUp = index > 0, canMoveDown = index < shown.lastIndex,
                    onMoveUp = { move(-1) }, onMoveDown = { move(1) },
                    onRemove = { settings.chooseOverview(layout.map { if (it.card == setting.card) it.copy(shown = false) else it }) },
                ) {
                    when (setting.card) {
                        OverviewCard.Orders -> OrdersCard(counts, viewModel, onOpen)
                        OverviewCard.Handovers -> HandoversCard(cloud, onOpen)
                        OverviewCard.QuickActions -> QuickActionsCard(onOpen)
                        OverviewCard.Analytics -> { SectionTitle("Analytics"); AnalyticsSummary(cloud) { onOpen(StudioSection.Analytics) } }
                        OverviewCard.Monitor -> { SectionTitle("Cloud monitor"); MonitorSummary(cloud) { onOpen(StudioSection.Monitor) } }
                    }
                }
            }
        }
        // At the very end: the small "+" pill that adds a widget.
        val reducedMotion = com.woodimension.studio.ui.theme.LocalReducedMotion.current
        val plusSpec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntSize>(if (reducedMotion) 0 else 1000, easing = androidx.compose.animation.core.EaseInOutCubic)
        val plusFade = androidx.compose.animation.core.tween<Float>(if (reducedMotion) 0 else 1000, easing = androidx.compose.animation.core.EaseInOutCubic)
        androidx.compose.animation.AnimatedVisibility(
            visible = editing, modifier = Modifier.fillMaxWidth(),
            // Grows in height as it appears, like the widgets' edit buttons, so nothing jumps.
            enter = androidx.compose.animation.expandVertically(plusSpec) + androidx.compose.animation.fadeIn(plusFade) + androidx.compose.animation.scaleIn(plusFade, initialScale = 0.6f),
            exit = androidx.compose.animation.shrinkVertically(plusSpec) + androidx.compose.animation.fadeOut(plusFade) + androidx.compose.animation.scaleOut(plusFade, targetScale = 0.6f),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                FilledTonalButton(onClick = { adding = true }, shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier.semantics { contentDescription = "Add a widget" }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                }
            }
        }
        if (adding) AddWidgetDialog(
            hidden = layout.filter { !it.shown }.map { it.card },
            onAdd = { card ->
                // Added widgets go to the end of the overview.
                settings.chooseOverview(layout.filter { it.card != card } + OverviewCardSetting(card, true))
                adding = false
            },
            onReset = { settings.chooseOverview(OverviewCard.defaults); adding = false },
            onDismiss = { adding = false },
        )

        Text(
            "Pull the page down to reload it.",
            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
    }
}

@Composable
private fun OrdersCard(counts: Loadable<OrderCounts>, viewModel: StudioViewModel, onOpen: (StudioSection) -> Unit) {
    val colors = MaterialTheme.colorScheme
    SectionTitle("Orders")
    when (val c = counts) {
        Loadable.Loading -> Loading("Loading orders")
        is Loadable.Failed -> ErrorBox("Couldn't load orders", c.message, onRetry = viewModel::refresh)
        is Loadable.Loaded -> if (c.value.total == 0L) {
            EmptyBox("No orders yet", "New manufacturing requests from customers will appear here.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColorTile(c.value.pending.toString(), "Pending requests", Icons.Rounded.Inbox, Modifier.weight(1f).fillMaxHeight(),
                        colors.primaryContainer, colors.onPrimaryContainer, OrganicShapes.Cookie, onClick = { onOpen(StudioSection.Orders) })
                    ColorTile(c.value.inProduction.toString(), "In production", Icons.Rounded.Construction, Modifier.weight(1f).fillMaxHeight(),
                        colors.secondaryContainer, colors.onSecondaryContainer, OrganicShapes.Flower, onClick = { onOpen(StudioSection.Orders) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColorTile(c.value.readyOrShipped.toString(), "Ready or shipped", Icons.Rounded.LocalShipping, Modifier.weight(1f).fillMaxHeight(),
                        colors.tertiaryContainer, colors.onTertiaryContainer, OrganicShapes.Clover8Leaf, onClick = { onOpen(StudioSection.Orders) })
                    ColorTile(c.value.completed.toString(), "Completed", Icons.Rounded.TaskAlt, Modifier.weight(1f).fillMaxHeight(),
                        colors.surfaceVariant, colors.onSurfaceVariant, OrganicShapes.Sunny, onClick = { onOpen(StudioSection.Orders) })
                }
            }
        }
    }
}

@Composable
private fun HandoversCard(cloud: StudioCloud, onOpen: (StudioSection) -> Unit) {
    val colors = MaterialTheme.colorScheme
    SectionTitle("Handovers")
    if (!cloud.isAvailable) { EmptyBox("No backend", "Handovers need Woodimension's backend."); return }
    val repository = remember(cloud) { com.woodimension.studio.data.HandoversRepository(cloud) }
    val lists by remember(repository) { repository.lists() }.collectAsState(initial = Loadable.Loading)
    when (val l = lists) {
        Loadable.Loading -> Loading("Loading handovers")
        is Loadable.Failed -> EmptyBox("Couldn't load handovers", l.message)
        is Loadable.Loaded -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ColorTile(l.value.waiting.size.toString(), "Waiting for pickup", Icons.Rounded.QrCodeScanner, Modifier.weight(1f).fillMaxHeight(),
                colors.primaryContainer, colors.onPrimaryContainer, OrganicShapes.Flower, onClick = { onOpen(StudioSection.Handovers) })
            ColorTile(l.value.posted.size.toString(), "Posted", Icons.Rounded.LocalShipping, Modifier.weight(1f).fillMaxHeight(),
                colors.tertiaryContainer, colors.onTertiaryContainer, OrganicShapes.Cookie, onClick = { onOpen(StudioSection.Handovers) })
        }
    }
}

@Composable
private fun QuickActionsCard(onOpen: (StudioSection) -> Unit) {
    val colors = MaterialTheme.colorScheme
    SectionTitle("Quick actions")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile("Products", "Add or publish", Icons.Rounded.Inventory2, OrganicShapes.Cookie, colors.primaryContainer, colors.onPrimaryContainer, Modifier.weight(1f).fillMaxHeight()) { onOpen(StudioSection.Products) }
            ActionTile("News", "Write a post", Icons.Rounded.Campaign, OrganicShapes.Flower, colors.secondaryContainer, colors.onSecondaryContainer, Modifier.weight(1f).fillMaxHeight()) { onOpen(StudioSection.News) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile("Polls", "Ask customers", Icons.Rounded.HowToVote, OrganicShapes.Clover8Leaf, colors.tertiaryContainer, colors.onTertiaryContainer, Modifier.weight(1f).fillMaxHeight()) { onOpen(StudioSection.Polls) }
            ActionTile("Codes", "Make certificates", Icons.Rounded.QrCode2, OrganicShapes.Sunny, colors.surfaceVariant, colors.onSurfaceVariant, Modifier.weight(1f).fillMaxHeight()) { onOpen(StudioSection.Passport) }
        }
    }
}

/**
 * One overview widget. In edit mode it zooms out a little over a second and gains a border in the theme's colour, with
 * small buttons to move it up or down or remove it; its own buttons rest until you're done.
 */
@Composable
private fun EditableWidget(
    editing: Boolean, label: String, canMoveUp: Boolean, canMoveDown: Boolean,
    onMoveUp: () -> Unit, onMoveDown: () -> Unit, onRemove: () -> Unit, content: @Composable () -> Unit,
) {
    val reduced = com.woodimension.studio.ui.theme.LocalReducedMotion.current
    val progress by androidx.compose.animation.core.animateFloatAsState(
        if (editing) 1f else 0f,
        androidx.compose.animation.core.tween(if (reduced) 0 else 1000, easing = androidx.compose.animation.core.EaseInOutCubic),
        label = "editWidget",
    )
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraLarge
    Column(
        Modifier.fillMaxWidth()
            .graphicsLayer { val s = 1f - 0.06f * progress; scaleX = s; scaleY = s }
            .border(androidx.compose.foundation.BorderStroke(2.5.dp, colors.primary.copy(alpha = progress)), shape)
            .background(colors.primaryContainer.copy(alpha = 0.18f * progress), shape)
            .padding((14 * progress).dp),
    ) {
        // The edit buttons grow in over the same second, so everything below glides down instead of jumping.
        val duration = if (reduced) 0 else 1000
        androidx.compose.animation.AnimatedVisibility(
            visible = editing,
            enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(duration, easing = androidx.compose.animation.core.EaseInOutCubic), expandFrom = Alignment.Top),
            exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(duration, easing = androidx.compose.animation.core.EaseInOutCubic), shrinkTowards = Alignment.Top),
        ) {
            Row(Modifier.fillMaxWidth().graphicsLayer { alpha = progress }, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DragIndicator, contentDescription = null, tint = colors.primary, modifier = Modifier.semantics { contentDescription = "$label widget" })
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onMoveUp, enabled = editing && canMoveUp) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move $label up") }
                IconButton(onClick = onMoveDown, enabled = editing && canMoveDown) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move $label down") }
                IconButton(onClick = onRemove, enabled = editing) { Icon(Icons.Rounded.Close, contentDescription = "Remove $label") }
            }
        }
        Box {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
            // While editing, taps on the widget itself do nothing (only its edit buttons work); swipes still scroll the page.
            if (editing) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
        }
    }
}

/** The pop-up with the widgets you can add, each drawn as a small picture of what it shows. */
@Composable
private fun AddWidgetDialog(hidden: List<OverviewCard>, onAdd: (OverviewCard) -> Unit, onReset: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        title = { Text("Add a widget") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (hidden.isEmpty()) Text("Every widget is already on your overview. Remove one with ✕ to add it again later.", style = MaterialTheme.typography.bodyMedium)
                hidden.forEach { card ->
                    Surface(
                        onClick = { onAdd(card) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Add ${card.label}: ${card.description}" },
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            WidgetIllustration(card, Modifier.fillMaxWidth().height(96.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(card.label, style = MaterialTheme.typography.titleMedium)
                                    Text(card.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                TextButton(onClick = onReset) { Text("Reset to the standard overview") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

/** A small drawn preview of a widget, in the theme's colours. */
@Composable
internal fun WidgetIllustration(card: OverviewCard, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val tones = listOf(c.primaryContainer, c.secondaryContainer, c.tertiaryContainer, c.surfaceVariant)
    val inks = listOf(c.onPrimaryContainer, c.onSecondaryContainer, c.onTertiaryContainer, c.onSurfaceVariant)
    androidx.compose.foundation.Canvas(modifier.background(c.surfaceContainerLow, MaterialTheme.shapes.medium).padding(10.dp)) {
        val gap = 8.dp.toPx()
        val r = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx())
        fun tile(x: Float, y: Float, w: Float, h: Float, i: Int) =
            drawRoundRect(tones[i % 4], androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(w, h), r)
        fun bar(x: Float, y: Float, w: Float, h: Float, color: Color) =
            drawRoundRect(color, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(w, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
        val W = size.width; val H = size.height
        when (card) {
            OverviewCard.Orders -> {
                // Four count tiles, each with a badge dot, a big number and a label line.
                val w = (W - gap) / 2; val h = (H - gap) / 2
                for (i in 0 until 4) {
                    val x = (i % 2) * (w + gap); val y = (i / 2) * (h + gap)
                    tile(x, y, w, h, i)
                    drawCircle(inks[i].copy(alpha = 0.25f), h * 0.18f, androidx.compose.ui.geometry.Offset(x + h * 0.32f, y + h * 0.32f))
                    bar(x + w * 0.45f, y + h * 0.22f, w * 0.18f, h * 0.22f, inks[i].copy(alpha = 0.8f))
                    bar(x + h * 0.15f, y + h * 0.66f, w * 0.6f, h * 0.14f, inks[i].copy(alpha = 0.45f))
                }
            }
            OverviewCard.Handovers -> {
                // Waiting for pickup (a little QR code) and posted (a parcel).
                val w = (W - gap) / 2
                tile(0f, 0f, w, H, 0); tile(w + gap, 0f, w, H, 2)
                val q = H * 0.42f; val ox = w * 0.5f - q / 2; val oy = H * 0.18f; val m = q / 5
                val pattern = listOf(0, 1, 3, 4, 5, 9, 10, 12, 14, 15, 19, 20, 21, 23, 24)
                for (k in pattern) drawRect(inks[0], androidx.compose.ui.geometry.Offset(ox + (k % 5) * m, oy + (k / 5) * m), androidx.compose.ui.geometry.Size(m * 0.9f, m * 0.9f))
                bar(w * 0.2f, H * 0.74f, w * 0.6f, H * 0.1f, inks[0].copy(alpha = 0.5f))
                val px = w + gap + w * 0.3f; val py = H * 0.2f; val ps = w * 0.4f
                drawRect(inks[2].copy(alpha = 0.7f), androidx.compose.ui.geometry.Offset(px, py), androidx.compose.ui.geometry.Size(ps, ps * 0.8f))
                drawRect(tones[2], androidx.compose.ui.geometry.Offset(px + ps * 0.42f, py), androidx.compose.ui.geometry.Size(ps * 0.16f, ps * 0.8f))
                bar(w + gap + w * 0.2f, H * 0.74f, w * 0.6f, H * 0.1f, inks[2].copy(alpha = 0.5f))
            }
            OverviewCard.QuickActions -> {
                // Four shortcut buttons, each a round icon and two lines.
                val w = (W - gap) / 2; val h = (H - gap) / 2
                for (i in 0 until 4) {
                    val x = (i % 2) * (w + gap); val y = (i / 2) * (h + gap)
                    tile(x, y, w, h, i)
                    drawCircle(inks[i].copy(alpha = 0.3f), h * 0.28f, androidx.compose.ui.geometry.Offset(x + h * 0.5f, y + h / 2))
                    bar(x + h * 0.95f, y + h * 0.3f, w * 0.4f, h * 0.16f, inks[i].copy(alpha = 0.8f))
                    bar(x + h * 0.95f, y + h * 0.56f, w * 0.3f, h * 0.12f, inks[i].copy(alpha = 0.45f))
                }
            }
            OverviewCard.Analytics -> {
                // Two figures on top, and paired weekly bars on one axis below.
                val w = (W - gap) / 2; val th = H * 0.34f
                tile(0f, 0f, w, th, 0); tile(w + gap, 0f, w, th, 1)
                bar(w * 0.15f, th * 0.3f, w * 0.3f, th * 0.4f, inks[0].copy(alpha = 0.8f))
                bar(w + gap + w * 0.15f, th * 0.3f, w * 0.3f, th * 0.4f, inks[1].copy(alpha = 0.8f))
                val base = H; val top = th + gap
                val heights = listOf(0.4f, 0.7f, 0.5f, 0.9f, 0.6f, 0.8f, 0.45f, 1f)
                val slot = W / heights.size
                heights.forEachIndexed { i, f ->
                    val bh = (base - top) * f
                    drawRoundRect(c.primary, androidx.compose.ui.geometry.Offset(i * slot + slot * 0.18f, base - bh), androidx.compose.ui.geometry.Size(slot * 0.28f, bh), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                    val bh2 = bh * 0.7f
                    drawRoundRect(c.tertiary, androidx.compose.ui.geometry.Offset(i * slot + slot * 0.52f, base - bh2), androidx.compose.ui.geometry.Size(slot * 0.28f, bh2), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                }
            }
            OverviewCard.Monitor -> {
                // A cloud with two totals beside it.
                val cw = W * 0.38f
                tile(0f, 0f, cw, H, 3)
                val cx = cw / 2; val cy = H / 2
                // One solid cloud: three puffs on a rounded base (opaque, so the overlaps don't darken).
                val cloud = androidx.compose.ui.graphics.lerp(tones[3], inks[3], 0.45f)
                drawCircle(cloud, H * 0.13f, androidx.compose.ui.geometry.Offset(cx - H * 0.17f, cy + H * 0.03f))
                drawCircle(cloud, H * 0.19f, androidx.compose.ui.geometry.Offset(cx, cy - H * 0.05f))
                drawCircle(cloud, H * 0.14f, androidx.compose.ui.geometry.Offset(cx + H * 0.17f, cy + H * 0.02f))
                bar(cx - H * 0.3f, cy + H * 0.0f, H * 0.62f, H * 0.17f, cloud)
                val w = W - cw - gap; val h = (H - gap) / 2
                tile(cw + gap, 0f, w, h, 1); tile(cw + gap, h + gap, w, h, 0)
                bar(cw + gap + w * 0.12f, h * 0.3f, w * 0.25f, h * 0.4f, inks[1].copy(alpha = 0.8f))
                bar(cw + gap + w * 0.45f, h * 0.4f, w * 0.4f, h * 0.22f, inks[1].copy(alpha = 0.45f))
                bar(cw + gap + w * 0.12f, h + gap + h * 0.3f, w * 0.25f, h * 0.4f, inks[0].copy(alpha = 0.8f))
                bar(cw + gap + w * 0.45f, h + gap + h * 0.4f, w * 0.4f, h * 0.22f, inks[0].copy(alpha = 0.45f))
            }
        }
    }
}

@Composable
private fun ActionTile(
    title: String, subtitle: String, icon: ImageVector, polygon: androidx.graphics.shapes.RoundedPolygon,
    container: Color, content: Color, modifier: Modifier, onClick: () -> Unit,
) {
    Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content, border = com.woodimension.studio.ui.theme.LocalButtonBorder.current) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OrganicBadge(icon, size = 44.dp, polygon = polygon, container = content.copy(alpha = 0.14f), content = content)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun BackendCard(status: Loadable<BackendStatus>) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = colors.surfaceContainerHigh) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            when (status) {
                Loadable.Loading -> {
                    CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Checking the backend" })
                    Text("Checking the backend…")
                }
                is Loadable.Failed -> Text("Couldn't check the backend: ${status.message}")
                is Loadable.Loaded -> {
                    val s = status.value
                    OrganicBadge(
                        if (s.reachable) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline, size = 48.dp, polygon = OrganicShapes.Flower,
                        container = if (s.reachable) colors.secondaryContainer else colors.errorContainer,
                        content = if (s.reachable) colors.onSecondaryContainer else colors.onErrorContainer,
                    )
                    Column {
                        Text(if (s.reachable) "Backend connected" else "Backend not reachable", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (s.reachable) "${s.detail} ${s.latencyMs} ms." else s.detail,
                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Loading(what: String) {
    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = what })
    }
}

@Composable
private fun EmptyBox(title: String, body: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ErrorBox(title: String, body: String, onRetry: () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onRetry) { Text("Try again") }
        }
    }
}

/** An area that isn't built yet. Says so plainly, and when it's planned. */
@Composable
fun SectionComingScreen(section: StudioSection) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text(section.label, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        EmptyBox(
            "Not built yet",
            "This area is planned for phase ${section.phase}. Nothing is stored or shown for it yet.",
        )
    }
}

/** The "More" screen: Settings, the areas that don't fit in the pill, the account, and the installed version. */
@Composable
fun MoreScreen(
    email: String?,
    settings: StudioSettings,
    wide: Boolean,
    onOpen: (StudioSection) -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    onSignOut: () -> Unit,
) {
    val version = rememberStudioVersion()
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text(if (wide) "Settings" else "More", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        SettingsList(onOpenPage)
        if (!wide) {
            SectionTitle("More areas")
            StudioSection.entries.filter { it !in setOf(StudioSection.Overview, StudioSection.Orders, StudioSection.Products, StudioSection.News) }.forEachIndexed { i, s ->
                ListCard(s.icon, seed = i, onClick = { onOpen(s) }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(s.label, style = MaterialTheme.typography.titleMedium)
                        Text(if (s.phase == null) "Ready" else "Planned for phase ${s.phase}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        SectionTitle("Account")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(email ?: "Signed in as staff", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onSignOut) { Text("Sign out") }
            }
        }
        Text(
            "Woodimension-Studio $version",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
