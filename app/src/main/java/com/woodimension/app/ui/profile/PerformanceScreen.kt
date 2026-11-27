package com.woodimension.app.ui.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CallToAction
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.PerformanceMode
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider

/** One-line description of a mode, for its tile and the Profile row. */
internal fun PerformanceMode.description(): String = when (this) {
    PerformanceMode.HighQuality -> "High quality: smoother animations and every effect"
    PerformanceMode.Performance -> "Performance: snappier and lighter on your phone"
}

/** What one part of the app does in each mode. */
private class Aspect(
    val icon: ImageVector,
    val tone: IconTone,
    val title: String,
    val highQuality: String,
    val performance: String,
)

private val Aspects = listOf(
    Aspect(
        Icons.Rounded.SwipeLeft, IconTone.Teal, "Screen changes",
        "Pages slide and cross-fade, settling with a slight bounce",
        "Pages slide straight across, quicker, without fading",
    ),
    Aspect(
        Icons.Rounded.BlurOn, IconTone.Lavender, "Title changes",
        "Titles soften, drift and scale as they cross",
        "A quick, plain fade",
    ),
    Aspect(
        Icons.Rounded.CallToAction, IconTone.Blue, "Navigation bar",
        "Springy capsule and bubble with a little overshoot",
        "Quick and precise, without overshoot",
    ),
    Aspect(
        Icons.Rounded.AutoAwesome, IconTone.Peach, "Background animations",
        "The logo and shapes turn and morph (they rest after 10 seconds without a touch)",
        "Kept still",
    ),
    Aspect(
        Icons.Rounded.Visibility, IconTone.Green, "Scroll fade-ins",
        "Content on Home and in Studio fades in as it scrolls into view",
        "Content appears straight away",
    ),
)

/**
 * Profile › Settings › Performance: choose between High quality (every effect, smoother
 * animations) and Performance (snappier, lighter). Applies straight away and is saved.
 */
@Composable
fun PerformanceScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val mode = state.preferences.performanceMode
    val haptics = rememberWoodHaptics()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Performance", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                SettingsSectionHeader("Mode")
                SettingsGroup {
                    tile {
                        SettingControl(Icons.Rounded.Speed, IconTone.Green, "How the app feels", mode.description()) {
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                PerformanceMode.entries.forEachIndexed { index, option ->
                                    SegmentedButton(
                                        selected = mode == option,
                                        onClick = {
                                            haptics.tick()
                                            viewModel.setPerformanceMode(option)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index, PerformanceMode.entries.size),
                                    ) { Text(option.label) }
                                }
                            }
                        }
                    }
                }

                SettingsSectionHeader("What you get now")
                SettingsGroup {
                    Aspects.forEach { aspect ->
                        tile {
                            AspectRow(
                                aspect = aspect,
                                now = if (mode == PerformanceMode.Performance) aspect.performance else aspect.highQuality,
                            )
                        }
                    }
                }
                Text(
                    "Performance keeps the app's animations, just lighter and quicker, so screens change faster and " +
                        "older or busier phones stay smooth. To turn most animations off entirely, use Reduce motion " +
                        "in Appearance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 12.dp),
                )
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun AspectRow(aspect: Aspect, now: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = GroupPadding, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingIcon(aspect.icon, aspect.tone)
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(aspect.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(now, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
