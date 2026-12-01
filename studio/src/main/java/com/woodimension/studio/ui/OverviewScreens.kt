package com.woodimension.studio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.ui.theme.ThemeChoice

/** The dashboard. Everything on it is read from the backend; nothing is invented. */
@Composable
fun OverviewScreen(viewModel: StudioViewModel, cloud: StudioCloud) {
    val counts by viewModel.counts.collectAsState()
    val status by viewModel.status.collectAsState()
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Overview", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Data source: ${cloud.environmentLabel}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.tertiary,
        )

        BackendCard(status)

        Text("Orders", style = MaterialTheme.typography.titleLarge)
        when (val c = counts) {
            Loadable.Loading -> Loading("Loading orders")
            is Loadable.Failed -> ErrorBox("Couldn't load orders", c.message, onRetry = viewModel::refresh)
            is Loadable.Loaded -> if (c.value.total == 0L) {
                EmptyBox("No orders yet", "New manufacturing requests from customers will appear here.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Stat("Pending requests", c.value.pending, Modifier.weight(1f))
                        Stat("In production", c.value.inProduction, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Stat("Ready or shipped", c.value.readyOrShipped, Modifier.weight(1f))
                        Stat("Completed", c.value.completed, Modifier.weight(1f))
                    }
                }
            }
        }

        Text("Other areas", style = MaterialTheme.typography.titleLarge)
        EmptyBox(
            "Not connected yet",
            "Diagnostics, bug reports, feedback, announcements, registered products and Firebase usage will appear here as they're built. Until then nothing is shown for them, rather than guessed numbers.",
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = viewModel::refresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Refresh")
            }
        }
    }
}

@Composable
private fun BackendCard(status: Loadable<BackendStatus>) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            when (status) {
                Loadable.Loading -> {
                    CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Checking the backend" })
                    Text("Checking the backend…")
                }
                is Loadable.Failed -> Text("Couldn't check the backend: ${status.message}")
                is Loadable.Loaded -> {
                    val s = status.value
                    Icon(
                        if (s.reachable) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (s.reachable) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    )
                    Column {
                        Text(if (s.reachable) "Backend connected" else "Backend not reachable", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (s.reachable) "${s.detail} ${s.latencyMs} ms." else s.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: Long, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)) {
        Column(Modifier.padding(16.dp).semantics(mergeDescendants = true) { contentDescription = "$label: $value" }) {
            Text(value.toString(), style = MaterialTheme.typography.displaySmall)
            Text(label, style = MaterialTheme.typography.labelLarge)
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
        Text(section.label, style = MaterialTheme.typography.headlineMedium)
        EmptyBox(
            "Not built yet",
            "This area is planned for phase ${section.phase}. Nothing is stored or shown for it yet.",
        )
    }
}

/** The "More" screen: the areas that don't fit in the bottom bar, plus Studio's display settings and sign-out. */
@Composable
fun MoreScreen(
    email: String?,
    settings: StudioSettings,
    wide: Boolean,
    onOpen: (StudioSection) -> Unit,
    onSignOut: () -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (wide) "Settings" else "More", style = MaterialTheme.typography.headlineMedium)
        if (!wide) {
            StudioSection.entries.filter { it !in setOf(StudioSection.Overview, StudioSection.Orders, StudioSection.Products) }.forEach { s ->
                Card(onClick = { onOpen(s) }, modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text(s.label) },
                        supportingContent = { Text(if (s.phase == null) "Ready" else "Planned for phase ${s.phase}") },
                        leadingContent = { Icon(s.icon, contentDescription = null) },
                    )
                }
            }
        }
        Text("Display", style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Theme", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeChoice.entries.forEach { choice ->
                        if (settings.theme == choice) {
                            FilledTonalButton(onClick = { settings.chooseTheme(choice) }) { Text(choice.label) }
                        } else {
                            OutlinedButton(onClick = { settings.chooseTheme(choice) }) { Text(choice.label) }
                        }
                    }
                }
                SettingRow("Dynamic colours", "Use your wallpaper's colours (Android 12 and newer)", settings.dynamicColour, settings::chooseDynamicColour)
                SettingRow("Reduce motion", "Instant changes instead of springy animations", settings.reduceMotion, settings::chooseReduceMotion)
            }
        }
        Text("Account", style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(email ?: "Signed in as staff", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onSignOut) { Text("Sign out") }
            }
        }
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
