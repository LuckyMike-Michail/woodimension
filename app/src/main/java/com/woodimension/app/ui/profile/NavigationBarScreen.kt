package com.woodimension.app.ui.profile

import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CallToAction
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.LandscapeNavPosition
import com.woodimension.app.data.model.SidePillEnd
import androidx.compose.animation.AnimatedVisibility
import com.woodimension.app.data.model.NavBarStyle
import com.woodimension.app.data.model.PillAnimation
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.woodimension.app.designsystem.theme.LocalPillAnimation
import com.woodimension.app.ui.FloatingNavigationBar
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.designsystem.component.SectionHeader
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.ui.AppViewModelProvider

/** Appearance › Navigation bar: bar style (classic or pill), tab labels and where the bar sits in landscape. */
@Composable
fun NavigationBarScreen(
    onBack: () -> Unit,
    onOpenAnimations: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val haptics = rememberWoodHaptics()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val fade = rememberScreenFade()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                LargeTopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Navigation bar", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp)) },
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
                verticalArrangement = Arrangement.Top,
            ) {
                SettingsSectionHeader("Style")
                SettingsGroup {
                    tile {
                        // Switches straight away; saved with the other settings.
                        SettingControl(
                            Icons.Rounded.CallToAction, IconTone.Blue, "Bar style",
                            when (prefs.navBarStyle) {
                                NavBarStyle.Classic -> "Classic: full-width bar along the bottom"
                                NavBarStyle.Pill -> "Pill: rounded bar floating above the screen"
                            },
                        ) {
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                NavBarStyle.entries.forEachIndexed { index, style ->
                                    SegmentedButton(
                                        selected = prefs.navBarStyle == style,
                                        onClick = {
                                            haptics.tick()
                                            viewModel.setNavBarStyle(style)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index, NavBarStyle.entries.size),
                                    ) { Text(style.label) }
                                }
                            }
                        }
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.AutoMirrored.Rounded.Label,
                            tone = IconTone.Lavender,
                            title = "Show tab labels",
                            subtitle = when {
                                !prefs.navLabels -> "Icons only"
                                prefs.navBarStyle == NavBarStyle.Pill -> "Name shown in the selected tab"
                                else -> "Names under the icons"
                            },
                            checked = prefs.navLabels,
                            onCheckedChange = viewModel::setNavLabels,
                        )
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.Swipe,
                            tone = IconTone.Teal,
                            title = "Swipe between tabs",
                            subtitle = "Swipe sideways on a tab to move to the next one. The page follows your finger and only changes when you let go.",
                            checked = prefs.swipeTabs,
                            onCheckedChange = viewModel::setSwipeTabs,
                        )
                    }
                }

                SettingsSectionHeader("Animation")
                SettingsGroup {
                    tile {
                        SettingControl(
                            Icons.Rounded.Animation, IconTone.Peach, "Pill animation",
                            prefs.pillAnimation.description,
                        ) {
                            Column {
                                androidx.compose.material3.FilledTonalButton(
                                    onClick = { haptics.click(); onOpenAnimations() },
                                    modifier = Modifier.padding(top = 8.dp),
                                ) { Text("${prefs.pillAnimation.label} · see them all") }
                                PillAnimationPreview(prefs.pillAnimation, prefs.navLabels)
                            }
                        }
                    }
                }
                Text(
                    "Tap the sample bar to try the motion. It applies to the pill on phones and in landscape. " +
                        "Performance mode and Reduce motion keep their own quicker, calmer motion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 12.dp),
                )

                SettingsSectionHeader("Landscape")
                SettingsGroup {
                    tile {
                        SettingControl(
                            Icons.Rounded.ScreenRotation, IconTone.Cyan, "Position when sideways",
                            when {
                                prefs.landscapeNavPosition != LandscapeNavPosition.Side -> "Bottom"
                                prefs.sidePillEnd == SidePillEnd.Top -> "Side, at the top of the phone (by the camera)"
                                else -> "Side, at the bottom of the phone (away from the camera)"
                            },
                        ) {
                            Column {
                                LandscapePreview(
                                    position = prefs.landscapeNavPosition,
                                    end = prefs.sidePillEnd,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                    LandscapeNavPosition.entries.forEachIndexed { index, position ->
                                        SegmentedButton(
                                            selected = prefs.landscapeNavPosition == position,
                                            onClick = {
                                                haptics.tick()
                                                viewModel.setLandscapeNavPosition(position)
                                            },
                                            shape = SegmentedButtonDefaults.itemShape(index, LandscapeNavPosition.entries.size),
                                        ) { Text(position.label) }
                                    }
                                }
                                // Which end of the sideways phone the side bar sits at.
                                AnimatedVisibility(visible = prefs.landscapeNavPosition == LandscapeNavPosition.Side) {
                                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                        SidePillEnd.entries.forEachIndexed { index, end ->
                                            SegmentedButton(
                                                selected = prefs.sidePillEnd == end,
                                                onClick = {
                                                    haptics.tick()
                                                    viewModel.setSidePillEnd(end)
                                                },
                                                shape = SegmentedButtonDefaults.itemShape(index, SidePillEnd.entries.size),
                                            ) { Text(end.label) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    "Side stands the bar upright at one end of your sideways phone: Top keeps it by the camera, Bottom " +
                        "at the other end, away from it. It follows the phone as you turn it. On a tablet, the floating bar follows this too; the Classic style uses the side rail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 12.dp),
                )
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

/** The real pill, as a sample you can tap, moving the way the chosen animation preset says. */
@Composable
private fun PillAnimationPreview(animation: PillAnimation, showLabels: Boolean) {
    var selected by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalPillAnimation provides animation) {
            FloatingNavigationBar(
                currentIndex = selected,
                onNavigate = { selected = it.ordinal },
                showLabels = showLabels,
                preview = true,
                // Three tabs, so the selected name has room even with a large font.
                destinations = TopLevelDestination.entries.take(3),
            )
        }
    }
}

/** A small sideways phone showing where the bar will sit; the bar glides between the two spots. */
@Composable
private fun LandscapePreview(position: LandscapeNavPosition, end: SidePillEnd, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val side = position == LandscapeNavPosition.Side
    val reduced = LocalReducedMotion.current
    val spec = spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.7f, stiffness = 400f)
    // Bar size and position inside a 240 x 120 dp phone.
    val barWidth by animateDpAsState(if (side) 18.dp else 120.dp, if (reduced) spring(1f, 10_000f) else spec, label = "previewW")
    val barHeight by animateDpAsState(if (side) 76.dp else 18.dp, if (reduced) spring(1f, 10_000f) else spec, label = "previewH")
    // Side: just inside the camera (the dot on the left edge of the sketch), or at the far end.
    val sideX = if (end == SidePillEnd.Top) 22.dp else 200.dp
    val barX by animateDpAsState(if (side) sideX else 60.dp, if (reduced) spring(1f, 10_000f) else spec, label = "previewX")
    val barY by animateDpAsState(if (side) 22.dp else 94.dp, if (reduced) spring(1f, 10_000f) else spec, label = "previewY")

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier
                .size(width = 240.dp, height = 120.dp)
                .aspectRatio(2f)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surfaceContainerHighest),
        ) {
            // Camera cutout, so the sketch shows the bar sitting next to it.
            Box(
                Modifier
                    .offset(x = 7.dp, y = 55.dp)
                    .size(10.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(colors.onSurfaceVariant.copy(alpha = 0.6f)),
            )
            Box(
                Modifier
                    .offset { IntOffset(barX.roundToPx(), barY.roundToPx()) }
                    .size(width = barWidth, height = barHeight)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(colors.primary),
            )
        }
    }
}
