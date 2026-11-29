package com.woodimension.app.ui.profile

import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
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
import androidx.compose.material.icons.rounded.Animation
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
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp

/** One-line description of a mode, for its tile and the Profile row. */
internal fun PerformanceMode.description(): String = when (this) {
    PerformanceMode.HighQuality -> "High quality: every effect at your screen's full frame rate"
    PerformanceMode.Default -> "Balanced: every effect at 60 fps, with calmer buttons and cards"
    PerformanceMode.Performance -> "Performance: lighter effects at 30 fps, easiest on your battery"
}

/** What one part of the app does in each mode. */
private class Aspect(
    val icon: ImageVector,
    val tone: IconTone,
    val title: String,
    val highQuality: String,
    val default: String,
    val performance: String,
)

private val Aspects = listOf(
    // Each line describes what that mode really does. Balanced (PerformanceMode.Default) differs from Quality only in the
    // frame rate and in the springs of buttons, cards and badges (WoodMotion in Motion.kt).
    Aspect(
        Icons.Rounded.Animation, IconTone.Periwinkle, "Frame rate",
        "Your screen's full rate: up to 120 or 90 fps on fast screens",
        "Up to 60 fps, saving battery on fast screens",
        "Up to 30 fps on Android 15 and newer (60 on older phones), the lightest on battery",
    ),
    Aspect(
        Icons.Rounded.TouchApp, IconTone.Purple, "Buttons and cards",
        "Bouncy springs as buttons press, cards open and badges appear",
        "Quicker springs with less bounce",
        "Quick and firm, almost no bounce",
    ),
    Aspect(
        Icons.Rounded.SwipeLeft, IconTone.Teal, "Screen changes",
        "Pages slide and cross-fade, settling with a slight bounce",
        "Same as Quality",
        "Pages slide straight across, quicker, without fading",
    ),
    Aspect(
        Icons.Rounded.BlurOn, IconTone.Lavender, "Title changes",
        "Titles soften, drift and scale as they cross",
        "Same as Quality",
        "A quick, plain fade",
    ),
    Aspect(
        Icons.Rounded.CallToAction, IconTone.Blue, "Navigation bar",
        "Springy capsule and bubble with a little overshoot",
        "Same as Quality",
        "Quick and precise, without overshoot",
    ),
    Aspect(
        Icons.Rounded.AutoAwesome, IconTone.Peach, "Background animations",
        "The logo and shapes turn and morph (they rest after 10 seconds without a touch)",
        "Same as Quality",
        "Kept still",
    ),
    Aspect(
        Icons.Rounded.Visibility, IconTone.Green, "Scroll fade-ins",
        "Content on Home and in Studio fades in as it scrolls into view",
        "Same as Quality",
        "Content appears straight away",
    ),
)

/**
 * Profile › Settings › Performance: choose Quality, Default or Performance. Applies straight
 * away and is saved.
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

    val fade = rememberScreenFade()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                LargeTopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Performance", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = {
                        CircleBackButton(onBack)
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    // Starts below the bar, but scrolls up under it.
                    .padding(top = padding.calculateTopPadding()),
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
                                        // No tick: with it, "Performance" didn't fit and wrapped onto two
                                        // lines, making that button twice as tall as the others. The fill
                                        // shows the choice (and screen readers announce it as selected).
                                        icon = {},
                                    ) {
                                        // One line, same size for all three; shrinks a little with large text.
                                        Text(
                                            option.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            autoSize = TextAutoSize.StepBased(
                                                minFontSize = 10.sp,
                                                maxFontSize = MaterialTheme.typography.labelLarge.fontSize,
                                            ),
                                        )
                                    }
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
                                now = when (mode) {
                                    PerformanceMode.HighQuality -> aspect.highQuality
                                    PerformanceMode.Default -> aspect.default
                                    PerformanceMode.Performance -> aspect.performance
                                },
                            )
                        }
                    }
                }
                Text(
                    "Performance keeps the app's animations, just lighter and quicker, so screens change faster and " +
                        "older or busier phones stay smooth. To turn most animations off entirely, use Reduce motion " +
                        "in Appearance. Your phone's power saving mode and Motion smoothness setting can lower the " +
                        "frame rate further.",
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
