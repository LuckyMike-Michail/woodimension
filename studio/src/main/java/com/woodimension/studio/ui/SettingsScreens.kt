package com.woodimension.studio.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.woodimension.studio.data.StudioReleaseHistory
import com.woodimension.studio.data.StudioUpdateChecker
import com.woodimension.studio.data.StudioUpdateResult
import com.woodimension.studio.data.StudioVersion
import com.woodimension.studio.ui.components.ListCard
import com.woodimension.studio.ui.components.OrganicBadge
import com.woodimension.studio.ui.components.OrganicShapes
import com.woodimension.studio.ui.components.SectionTitle
import com.woodimension.studio.ui.theme.StudioFont
import com.woodimension.studio.ui.theme.StudioPerformance
import com.woodimension.studio.ui.theme.TextSize
import com.woodimension.studio.ui.theme.ThemeChoice
import com.woodimension.studio.ui.theme.rememberStudioFontFamily
import kotlinx.coroutines.launch

/** The Settings pages, reached from More (or Settings on a wide screen). */
enum class SettingsPage(val label: String, val subtitle: String, val icon: ImageVector) {
    Appearance("Appearance", "Theme, colours, text size, font and motion", Icons.Rounded.Palette),
    Performance("Performance", "Frame rate and how much motion", Icons.Rounded.Speed),
    Updates("Check for updates", "Find a newer version of Studio", Icons.Rounded.SystemUpdate),
    WhatsNew("What's new", "What changed in each version", Icons.Rounded.NewReleases),
}

/** The installed Studio version, like "0.1.1" (or "0.1.1-debug" in a test build). */
@Composable
fun rememberStudioVersion(): String {
    val context = LocalContext.current
    return remember(context) { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
}

@Composable
fun SettingsPageScreen(page: SettingsPage, settings: StudioSettings, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to settings") }
            Text(page.label, style = MaterialTheme.typography.headlineMedium)
        }
        when (page) {
            SettingsPage.Appearance -> AppearanceSettings(settings)
            SettingsPage.Performance -> PerformanceSettings(settings)
            SettingsPage.Updates -> UpdateSettings()
            SettingsPage.WhatsNew -> WhatsNewSettings()
        }
    }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun <T> RadioRow(selected: Boolean, label: String, description: String, family: androidx.compose.ui.text.font.FontFamily? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Column {
            val title = MaterialTheme.typography.titleMedium
            val body = MaterialTheme.typography.bodySmall
            Text(label, style = if (family != null) title.copy(fontFamily = family) else title)
            Text(description, style = if (family != null) body.copy(fontFamily = family) else body, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AppearanceSettings(settings: StudioSettings) {
    SectionTitle("Theme and colours")
    Panel {
        Text("App theme", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeChoice.entries.forEach { choice ->
                if (settings.theme == choice) FilledTonalButton(onClick = { settings.chooseTheme(choice) }) { Text(choice.label) }
                else OutlinedButton(onClick = { settings.chooseTheme(choice) }) { Text(choice.label) }
            }
        }
        SwitchRow("Dynamic colours", "Use your wallpaper's colours (Android 12 and newer)", settings.dynamicColour, settings::chooseDynamicColour)
        SwitchRow("Pure black", "True black backgrounds in dark theme, easier on OLED screens", settings.pureBlack, settings::choosePureBlack)
    }
    SectionTitle("Text")
    Panel {
        Text("Text size", style = MaterialTheme.typography.titleMedium)
        Text("On top of your phone's own size.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextSize.entries.forEach { size -> FilterChip(selected = settings.textSize == size, onClick = { settings.chooseTextSize(size) }, label = { Text(size.label) }) }
        }
        Text("Font", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        StudioFont.entries.forEach { option ->
            RadioRow<StudioFont>(settings.font == option, option.label, option.description, rememberStudioFontFamily(option)) { settings.chooseFont(option) }
        }
        Text("The quick brown fox jumps over the lazy dog 0123456789", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
    }
    SectionTitle("Motion")
    Panel {
        SwitchRow("Reduce motion", "Instant changes instead of springy animations", settings.reduceMotion, settings::chooseReduceMotion)
    }
}

@Composable
private fun PerformanceSettings(settings: StudioSettings) {
    Panel {
        Text("How much work Studio does to draw its screens.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StudioPerformance.entries.forEach { mode ->
            RadioRow<StudioPerformance>(settings.performance == mode, mode.label, mode.description) { settings.choosePerformance(mode) }
        }
        Text(
            "Your phone's own battery saver and motion settings can lower the rate further.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun UpdateSettings() {
    val context = LocalContext.current
    val installed = rememberStudioVersion()
    val scope = rememberCoroutineScope()
    val checker = remember { StudioUpdateChecker() }
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<StudioUpdateResult?>(null) }
    Panel {
        Text("Installed version", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Woodimension-Studio $installed", style = MaterialTheme.typography.titleLarge)
        Text(
            "Studio looks for new versions on GitHub, only when you tap the button, and sends nothing about you.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            enabled = !checking, modifier = Modifier.fillMaxWidth(),
            onClick = { checking = true; scope.launch { result = checker.check(installed); checking = false } },
        ) {
            if (checking) CircularProgressIndicator(Modifier.size(18.dp).semantics { contentDescription = "Checking for updates" }, strokeWidth = 2.dp)
            else Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("  Check for updates")
        }
    }
    when (val r = result) {
        is StudioUpdateResult.UpToDate -> Panel {
            Text("You're up to date", style = MaterialTheme.typography.titleMedium)
            Text("Version ${r.version} is the newest Studio.", style = MaterialTheme.typography.bodyMedium)
        }
        is StudioUpdateResult.Failed -> Panel {
            Text("Couldn't check", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            Text(r.message, style = MaterialTheme.typography.bodyMedium)
        }
        is StudioUpdateResult.Available -> Panel {
            Text("Studio ${r.release.version} is available", style = MaterialTheme.typography.titleMedium)
            if (r.release.notes.isNotBlank()) Text(r.release.notes, style = MaterialTheme.typography.bodyMedium)
            r.release.apkUrl?.let { url ->
                Button(modifier = Modifier.fillMaxWidth(), onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Download ${r.release.version}")
                }
                Text("Open the downloaded file to install it over this version. Your sign-in and settings are kept.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } ?: OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.release.pageUrl))) }) { Text("Open the release page") }
        }
        null -> Unit
    }
}

@Composable
private fun WhatsNewSettings() {
    val installed = rememberStudioVersion()
    StudioReleaseHistory.forEach { release ->
        val current = StudioVersion.compare(release.version, installed) == 0
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OrganicBadge(Icons.Rounded.NewReleases, size = 44.dp, polygon = OrganicShapes.Flower)
                Column {
                    Text("Studio ${release.version}${if (current) " (installed)" else ""}", style = MaterialTheme.typography.titleMedium)
                    Text(release.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(release.summary, style = MaterialTheme.typography.bodyMedium)
            release.changes.forEach { change ->
                Column {
                    Text(change.title, style = MaterialTheme.typography.titleSmall)
                    Text(change.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** The four Settings rows shown on the More screen. */
@Composable
fun SettingsList(onOpen: (SettingsPage) -> Unit) {
    SectionTitle("Settings")
    SettingsPage.entries.forEachIndexed { i, page ->
        ListCard(page.icon, seed = i + 10, onClick = { onOpen(page) }) {
            Column(Modifier.padding(16.dp)) {
                Text(page.label, style = MaterialTheme.typography.titleMedium)
                Text(page.subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
