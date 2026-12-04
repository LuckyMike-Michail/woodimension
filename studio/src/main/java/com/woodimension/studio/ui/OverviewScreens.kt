package com.woodimension.studio.ui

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

        var customising by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { customising = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("  Customise overview")
        }
        if (customising) CustomiseOverviewDialog(settings.overview, onDone = { settings.chooseOverview(it); customising = false }, onDismiss = { customising = false })

        val shown = settings.overview.filter { it.shown }
        if (shown.isEmpty()) EmptyBox("Nothing on your overview", "Tap Customise overview to choose what appears here.")
        shown.forEach { setting ->
            when (setting.card) {
                OverviewCard.Orders -> OrdersCard(counts, viewModel, onOpen)
                OverviewCard.Handovers -> HandoversCard(cloud, onOpen)
                OverviewCard.QuickActions -> QuickActionsCard(onOpen)
                OverviewCard.Analytics -> { SectionTitle("Analytics"); AnalyticsSummary(cloud) { onOpen(StudioSection.Analytics) } }
                OverviewCard.Monitor -> { SectionTitle("Cloud monitor"); MonitorSummary(cloud) { onOpen(StudioSection.Monitor) } }
            }
        }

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

/** Choose which cards the Overview shows, and their order. Nothing changes until Done. */
@Composable
private fun CustomiseOverviewDialog(current: List<OverviewCardSetting>, onDone: (List<OverviewCardSetting>) -> Unit, onDismiss: () -> Unit) {
    val draft = remember { current.toMutableStateList() }
    fun move(i: Int, by: Int) { val j = i + by; if (j in draft.indices) { val x = draft[i]; draft[i] = draft[j]; draft[j] = x } }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
        title = { Text("Customise overview") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Choose what appears on the Overview, and move cards up or down.", style = MaterialTheme.typography.bodyMedium)
                draft.forEachIndexed { i, s ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = s.shown, onCheckedChange = { draft[i] = s.copy(shown = it) })
                        Column(Modifier.weight(1f)) {
                            Text(s.card.label, style = MaterialTheme.typography.titleSmall)
                            Text(s.card.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { move(i, -1) }, enabled = i > 0) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move ${s.card.label} up") }
                        IconButton(onClick = { move(i, 1) }, enabled = i < draft.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move ${s.card.label} down") }
                    }
                }
                TextButton(onClick = { draft.clear(); draft.addAll(OverviewCard.defaults) }) { Text("Reset to the standard overview") }
            }
        },
        confirmButton = { TextButton(onClick = { onDone(draft.toList()) }) { Text("Done") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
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
