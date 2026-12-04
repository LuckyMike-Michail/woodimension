package com.woodimension.studio.ui

import com.woodimension.studio.ui.theme.StudioDarkScheme
import com.woodimension.studio.ui.theme.StudioLightScheme
import com.woodimension.studio.ui.theme.studioSchemeFor
import com.woodimension.studio.ui.theme.StudioColorTheme
import com.woodimension.studio.ui.theme.PillLabels
import com.woodimension.studio.ui.theme.MAX_HIGHLIGHT_LEVEL
import com.woodimension.studio.ui.theme.ButtonBorderWidths
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import com.woodimension.studio.ui.components.RoundBackButton
import com.woodimension.studio.ui.components.SectionBack
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.ui.semantics.heading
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
import com.woodimension.studio.ui.theme.MAX_ANIMATION_STRENGTH
import com.woodimension.studio.ui.theme.StudioPageTransition
import kotlin.math.roundToInt
import androidx.compose.material3.Slider
import com.woodimension.studio.ui.components.rememberFreshShape
import com.woodimension.studio.ui.theme.LocalReducedMotion
import com.woodimension.studio.ui.components.ShapeShuffleIndicator
import com.woodimension.studio.ui.components.BrandMark
import com.woodimension.studio.data.StudioUpdateConfig
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.ui.unit.sp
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
    Lock("App lock", "Fingerprint to open Studio (optional)", Icons.Rounded.Fingerprint),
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
fun SettingsPageScreen(page: SettingsPage, settings: StudioSettings, lock: com.woodimension.studio.lock.AppLock, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBackButton(onClick = onBack, label = "Back to settings")
            Spacer(Modifier.width(10.dp))
            Text(page.label, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        when (page) {
            SettingsPage.Appearance -> AppearanceSettings(settings)
            SettingsPage.Performance -> PerformanceSettings(settings)
            SettingsPage.Lock -> AppLockSettings(lock)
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

/** Options as a grid of chips, [columns] to a row, so longer names like "Larger" never get squeezed letter by letter. */
@Composable
private fun <T> ChoiceGrid(options: List<T>, selected: T, label: (T) -> String, columns: Int = 2, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { option ->
                    FilterChip(
                        selected = option == selected, onClick = { onSelect(option) },
                        label = { Text(label(option), maxLines = 1, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun AppearanceSettings(settings: StudioSettings) {
    val accented = settings.colorTheme != StudioColorTheme.Woodimension || settings.pureBlack
    SectionTitle("Theme and colours")
    Panel {
        Text("App theme", style = MaterialTheme.typography.titleMedium)
        ChoiceGrid(ThemeChoice.entries, settings.theme, { it.label }, columns = 3, onSelect = settings::chooseTheme)
        Text("Colour theme", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Text(settings.colorTheme.description(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ColorThemePicker(settings)
        SwitchRow("Pure black", "True black backgrounds in dark theme, easier on OLED screens", settings.pureBlack, settings::choosePureBlack)
        if (accented) {
            Text("Highlight strength", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            Text("How strongly cards and the pill are tinted with the theme's colour.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
                value = settings.highlightLevel.toFloat(), onValueChange = { settings.chooseHighlightLevel(it.roundToInt()) },
                valueRange = 0f..MAX_HIGHLIGHT_LEVEL.toFloat(), steps = MAX_HIGHLIGHT_LEVEL - 1,
                modifier = Modifier.semantics { contentDescription = "Highlight strength" },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Subtle", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Strong", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    SectionTitle("Layout")
    Panel {
        Text("Navigation bar", style = MaterialTheme.typography.titleMedium)
        Text("When the floating pill shows the chosen tab's name.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PillLabels.entries.forEach { option ->
            RadioRow<PillLabels>(settings.pillLabels == option, option.label, option.description) { settings.choosePillLabels(option) }
        }
    }
    SectionTitle("Text")
    Panel {
        Text("Text size", style = MaterialTheme.typography.titleMedium)
        Text("On top of your phone's own size.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceGrid(TextSize.entries, settings.textSize, { it.label }, onSelect = settings::chooseTextSize)
        Text("Font", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        StudioFont.entries.forEach { option ->
            RadioRow<StudioFont>(settings.font == option, option.label, option.description, rememberStudioFontFamily(option)) { settings.chooseFont(option) }
        }
        SwitchRow("Bold text", "Step every text weight up for a heavier, punchier look", settings.boldText, settings::chooseBoldText)
        Text("The quick brown fox jumps over the lazy dog 0123456789", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
    }
    SectionTitle("Buttons")
    Panel {
        SwitchRow("Button borders", "Outline cards, tiles and the navigation pill", settings.buttonBorder >= 0) { on -> settings.chooseButtonBorder(if (on) 1 else -1) }
        if (settings.buttonBorder >= 0) {
            Text("Border thickness", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = settings.buttonBorder.toFloat(), onValueChange = { settings.chooseButtonBorder(it.roundToInt()) },
                valueRange = 0f..ButtonBorderWidths.lastIndex.toFloat(), steps = ButtonBorderWidths.size - 2,
                modifier = Modifier.semantics { contentDescription = "Border thickness" },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Thin", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Thick", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    SectionTitle("Motion and feedback")
    Panel {
        SwitchRow("Reduce motion", "Instant changes instead of springy animations", settings.reduceMotion, settings::chooseReduceMotion)
        SwitchRow("Haptic feedback", "Subtle vibrations for taps and toggles", settings.haptics, settings::chooseHaptics)
        Text("Page transitions", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Text(settings.pageTransition.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceGrid(StudioPageTransition.entries, settings.pageTransition, { it.label }, onSelect = settings::choosePageTransition)
        Text("Animation strength", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Text(
            "How springy Studio's animations are, from Softer (no overshoot) to Rougher (more wobble). The middle keeps them as designed.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = settings.animationStrength.toFloat(),
            onValueChange = { settings.chooseAnimationStrength(it.roundToInt()) },
            valueRange = 0f..MAX_ANIMATION_STRENGTH.toFloat(), steps = MAX_ANIMATION_STRENGTH - 1,
            modifier = Modifier.semantics { contentDescription = "Animation strength" },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Softer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Rougher", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    SectionTitle("Accessibility")
    Panel {
        SwitchRow("High contrast", "Stronger text and outlines", settings.highContrast, settings::chooseHighContrast)
    }
}

/** Quick picks for Custom colours (the customer app's). */
private val QuickColors = listOf(
    0xFFB5651D, 0xFFC0392B, 0xFFC2185B, 0xFF7B1FA2, 0xFF3949AB, 0xFF1E88E5, 0xFF00897B,
    0xFF43A047, 0xFF827717, 0xFFFFA000, 0xFFF4511E, 0xFF6D4C41, 0xFF546E7A,
).map { it.toInt() }

/** The colour themes as round swatches (main, accent and secondary colours), and for Custom, your own two colours. */
@Composable
private fun ColorThemePicker(settings: StudioSettings) {
    val context = LocalContext.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioColorTheme.entries.forEach { theme ->
            val scheme = remember(theme, dark, settings.customMain, settings.customAccent) {
                studioSchemeFor(theme, dark, Color(settings.customMain), Color(settings.customAccent), context, StudioLightScheme, StudioDarkScheme)
            }
            val selected = settings.colorTheme == theme
            Column(
                Modifier.width(80.dp).alpha(if (theme.available) 1f else 0.38f)
                    .selectable(selected = selected, enabled = theme.available, role = Role.RadioButton) { settings.chooseColorTheme(theme) }
                    .padding(vertical = 4.dp)
                    .semantics { contentDescription = "${theme.label} colour theme" },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(56.dp).then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier).padding(5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize().clip(CircleShape)) {
                        drawArc(scheme.primary, 90f, 180f, useCenter = true)
                        drawArc(scheme.tertiary, 270f, 90f, useCenter = true)
                        drawArc(scheme.secondaryContainer, 0f, 90f, useCenter = true)
                    }
                    if (selected) Box(Modifier.size(22.dp).clip(CircleShape).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(14.dp))
                    }
                }
                // Long names like "Woodimension" shrink slightly to fit instead of being cut off.
                val labelStyle = MaterialTheme.typography.labelMedium
                androidx.compose.foundation.text.BasicText(
                    theme.label,
                    style = labelStyle.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                    maxLines = 1,
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = labelStyle.fontSize),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                )
            }
        }
    }
    if (settings.colorTheme == StudioColorTheme.Custom) {
        CustomColorRow("Main colour", settings.customMain) { settings.chooseCustomColors(it, settings.customAccent) }
        CustomColorRow("Accent colour", settings.customAccent) { settings.chooseCustomColors(settings.customMain, it) }
    }
}

@Composable
private fun CustomColorRow(title: String, current: Int, onPick: (Int) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickColors.forEach { c ->
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                    .then(if (c == current) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                    .clickable(role = Role.Button, onClickLabel = "Use this colour") { onPick(c) },
            )
        }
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

/**
 * Check for updates, in the customer app's style: the mark, "You have" and the installed version in a big number, a wavy
 * line that slides along while GitHub is asked, one line saying what was found, and a button whose icon is a shape that
 * keeps morphing into another while it checks.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdateSettings() {
    val context = LocalContext.current
    val installed = rememberStudioVersion()
    val scope = rememberCoroutineScope()
    val checker = remember { StudioUpdateChecker() }
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<StudioUpdateResult?>(null) }
    var showNotes by remember { mutableStateOf(false) }
    val reduced = LocalReducedMotion.current

    fun check() {
        if (checking) return
        checking = true; showNotes = false; result = null
        scope.launch { result = checker.check(installed); checking = false }
    }

    // The line slides most of the way across while checking, then to the end when done.
    val progress = remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(checking, reduced) {
        if (reduced) progress.snapTo(1f)
        else if (checking) {
            progress.snapTo(0.02f)
            progress.animateTo(0.85f, androidx.compose.animation.core.tween(1_400, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        } else progress.animateTo(1f, androidx.compose.animation.core.tween(650, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }

    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(36.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(size = 64.dp, polygon = rememberFreshShape("update-mark", OrganicShapes.Spinnable))
            Spacer(Modifier.height(16.dp))
            Text("You have", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(StudioVersion.clean(installed).ifBlank { "—" }, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
            Text("Woodimension Studio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

            val failed = result is StudioUpdateResult.Failed
            val line = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 20.dp)
            val lineColor = if (failed) MaterialTheme.colorScheme.error else androidx.compose.material3.ProgressIndicatorDefaults.linearColor
            if (reduced) {
                androidx.compose.material3.LinearProgressIndicator(progress = { progress.value }, modifier = line, color = lineColor)
            } else {
                androidx.compose.material3.LinearWavyProgressIndicator(
                    progress = { progress.value }, modifier = line, color = lineColor,
                    // Stays wavy when full, so it reads as a squiggle.
                    amplitude = { p -> if (p <= 0f) 0f else 1f },
                )
            }

            AnimatedContent(
                targetState = Pair(checking, result), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "updateStatus",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) { (isChecking, r) ->
                val (text, emphasis) = when {
                    isChecking -> "Checking GitHub for updates…" to false
                    r is StudioUpdateResult.UpToDate -> "You're up to date. The latest version is ${r.version}." to false
                    r is StudioUpdateResult.Available -> "Version ${r.release.version} is available!" to true
                    r is StudioUpdateResult.Failed -> r.message to false
                    else -> "Tap the button to look for a newer Studio." to false
                }
                Text(
                    text,
                    style = if (emphasis) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                    fontWeight = if (emphasis) FontWeight.Bold else null,
                    color = when (r) {
                        is StudioUpdateResult.Available -> MaterialTheme.colorScheme.primary
                        is StudioUpdateResult.Failed -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(20.dp))

            val available = (result as? StudioUpdateResult.Available)?.release
            if (available != null) {
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(available.apkUrl ?: available.pageUrl))) },
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("  Download ${available.version}")
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), onClick = { showNotes = !showNotes }) {
                    Icon(Icons.Rounded.NewReleases, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("  What's new in ${available.version}")
                }
                AnimatedVisibility(visible = showNotes) {
                    Text(available.notes.ifBlank { "No notes were published for this version." }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
                }
                TextButton(onClick = { check() }) { Text("Check again") }
            } else {
                Button(
                    onClick = { check() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics { if (checking) stateDescription = "Checking for updates" },
                ) {
                    ShapeShuffleIndicator(active = checking)
                    Text(if (checking) "  Checking…" else "  Check for updates")
                }
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(StudioUpdateConfig.RELEASES_PAGE))) }) { Text("See all releases") }
            }
        }
    }
    Text(
        "Updates come from Woodimension's page on GitHub, from releases named Studio. Studio only connects when you tap the button, and sends nothing about you. Downloading opens your browser, and Android asks before installing. Your sign-in and settings are kept.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    )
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
