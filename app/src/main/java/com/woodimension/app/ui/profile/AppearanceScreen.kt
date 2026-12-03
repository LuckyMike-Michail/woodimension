package com.woodimension.app.ui.profile

import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.CallToAction
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.LineWeight
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.LandscapeNavPosition
import com.woodimension.app.data.model.SidePillEnd
import com.woodimension.app.data.model.DEFAULT_ANIMATION_STRENGTH
import com.woodimension.app.data.model.MAX_ANIMATION_STRENGTH
import com.woodimension.app.data.model.PageTransition
import com.woodimension.app.data.model.MeasurementUnit
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.woodimension.app.designsystem.theme.rememberAppFontFamily
import com.woodimension.app.data.model.AppFont
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.rounded.Waves
import com.woodimension.app.data.model.MAX_BORDER_LEVEL
import com.woodimension.app.data.model.NavBarStyle
import com.woodimension.app.data.model.MAX_HIGHLIGHT_LEVEL
import com.woodimension.app.data.model.TextScale
import com.woodimension.app.data.model.ThemeMode
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.ButtonBorderWidths
import com.woodimension.app.designsystem.theme.LocalDarkTheme
import com.woodimension.app.designsystem.theme.isAvailable
import com.woodimension.app.data.model.ColorTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.woodimension.app.ui.AppViewModelProvider

private val HighlightNames = listOf("Subtle", "Soft", "Medium", "Bold", "Strong")

/** Appearance settings: theme, colours, layout, buttons, motion and accessibility. Opened from Profile. */
@Composable
fun AppearanceScreen(
    onBack: () -> Unit,
    onOpenNavigationBar: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val haptics = rememberWoodHaptics()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    // The accent tint applies to every colour theme except Woodimension's own, and to pure black.
    val dark = LocalDarkTheme.current
    val tintActive = (prefs.colorTheme != ColorTheme.Woodimension && prefs.colorTheme.isAvailable()) ||
        (prefs.oledBlack && dark)

    val fade = rememberScreenFade()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                LargeTopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Appearance", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp)) },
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
                SettingsSectionHeader("Theme and colours")
                SettingsGroup {
                    tile {
                        SettingControl(Icons.Rounded.Contrast, IconTone.Lavender, "App theme", prefs.themeMode.label) {
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                ThemeMode.entries.forEachIndexed { index, mode ->
                                    SegmentedButton(
                                        selected = prefs.themeMode == mode,
                                        onClick = {
                                            haptics.tick()
                                            viewModel.setThemeMode(mode)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                                    ) { Text(mode.label) }
                                }
                            }
                        }
                    }
                    tile {
                        // Woodimension, Wallpaper (Material You), ready-made themes or Custom.
                        SettingControl(Icons.Rounded.ColorLens, IconTone.Purple, "Colour theme", prefs.colorTheme.description()) {
                            ColorThemeSettings(
                                selected = prefs.colorTheme,
                                customMain = Color(prefs.customMainColor),
                                customAccent = Color(prefs.customAccentColor),
                                onSelect = { theme ->
                                    haptics.tick()
                                    viewModel.setColorTheme(theme)
                                },
                                onCustomColorsChange = { main, accent ->
                                    viewModel.setCustomColors(main.toArgb(), accent.toArgb())
                                },
                            )
                        }
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.DarkMode,
                            tone = IconTone.Periwinkle,
                            title = "Pure black (OLED)",
                            subtitle = if (dark) "True black in dark theme, saves battery" else "Applies when the dark theme shows",
                            checked = prefs.oledBlack,
                            onCheckedChange = viewModel::setOledBlack,
                        )
                    }
                }

                SettingsSectionHeader("Layout")
                SettingsGroup {
                    tile {
                        NavigationRow(
                            title = "Navigation bar",
                            subtitle = buildString {
                                append(if (prefs.navBarStyle == NavBarStyle.Pill) "Pill" else "Classic")
                                if (!prefs.navLabels) append(", icons only")
                                append(" · landscape ")
                                append(
                                    when {
                                        prefs.landscapeNavPosition != LandscapeNavPosition.Side -> "bottom"
                                        prefs.sidePillEnd == SidePillEnd.Top -> "side, top"
                                        else -> "side, bottom"
                                    },
                                )
                            },
                            onClick = {
                                haptics.click()
                                onOpenNavigationBar()
                            },
                            leading = { SettingIcon(Icons.Rounded.CallToAction, IconTone.Blue) },
                        )
                    }
                }

                SettingsSectionHeader("Measurements")
                SettingsGroup {
                    tile {
                        SettingControl(
                            Icons.Rounded.Straighten, IconTone.Teal, "Sizes",
                            "${prefs.measurementUnit.description}, in Creative Studio and on product pages",
                        ) {
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                MeasurementUnit.entries.forEachIndexed { index, option ->
                                    SegmentedButton(
                                        selected = prefs.measurementUnit == option,
                                        onClick = {
                                            haptics.tick()
                                            viewModel.setMeasurementUnit(option)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index, MeasurementUnit.entries.size),
                                        icon = {},
                                    ) { Text(if (option == MeasurementUnit.Centimetres) "Centimetres" else "Inches", maxLines = 1, softWrap = false) }
                                }
                            }
                        }
                    }
                }

                SettingsSectionHeader("Font")
                SettingsGroup {
                    tile {
                        SettingControl(Icons.Rounded.TextFields, IconTone.Purple, "App font", prefs.appFont.label) {
                            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                AppFont.entries.forEach { option ->
                                    val family = rememberAppFontFamily(option)
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .selectable(
                                                selected = prefs.appFont == option,
                                                role = Role.RadioButton,
                                                onClick = { haptics.tick(); viewModel.setAppFont(option) },
                                            )
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        RadioButton(selected = prefs.appFont == option, onClick = null)
                                        Column {
                                            Text(option.label, style = MaterialTheme.typography.titleMedium.copy(fontFamily = family))
                                            Text(
                                                option.description,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = family),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "The quick brown fox jumps over the lazy dog 0123456789",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = rememberAppFontFamily(prefs.appFont)),
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.FormatBold, tone = IconTone.Purple, title = "Bold text",
                            subtitle = "Step every text weight up for a heavier, punchier look",
                            checked = prefs.boldText, onCheckedChange = { haptics.tick(); viewModel.setBoldText(it) },
                        )
                    }
                }

                SettingsSectionHeader("Buttons")
                SettingsGroup {
                    tile {
                        SettingControl(
                            Icons.Rounded.AutoAwesome, IconTone.Peach, "Highlight strength",
                            if (tintActive) HighlightNames[prefs.highlightLevel] else "Pick a colour theme or turn on Pure black to use",
                        ) {
                            StepSlider(
                                level = prefs.highlightLevel,
                                maxLevel = MAX_HIGHLIGHT_LEVEL,
                                onLevelChange = { level ->
                                    haptics.tick()
                                    viewModel.setHighlightLevel(level)
                                },
                                startLabel = "Subtle",
                                endLabel = "Strong",
                                contentDescription = "Highlight strength",
                                enabled = tintActive,
                            )
                        }
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.BorderStyle,
                            tone = IconTone.Cyan,
                            title = "Button borders",
                            subtitle = "Outline cards, settings and the navigation bar",
                            checked = prefs.buttonBorders,
                            onCheckedChange = viewModel::setButtonBorders,
                        )
                    }
                    tile {
                        val width = ButtonBorderWidths[prefs.buttonBorderLevel].value
                        val widthLabel = if (width % 1f == 0f) "${width.toInt()} dp" else "$width dp"
                        SettingControl(
                            Icons.Rounded.LineWeight, IconTone.Teal, "Border thickness",
                            if (prefs.buttonBorders) widthLabel else "Turn on Button borders to use",
                        ) {
                            StepSlider(
                                level = prefs.buttonBorderLevel,
                                maxLevel = MAX_BORDER_LEVEL,
                                onLevelChange = { level ->
                                    haptics.tick()
                                    viewModel.setButtonBorderLevel(level)
                                },
                                startLabel = "Thinner",
                                endLabel = "Thicker",
                                contentDescription = "Border thickness",
                                enabled = prefs.buttonBorders,
                            )
                        }
                    }
                }

                SettingsSectionHeader("Motion and feedback")
                SettingsGroup {
                    tile {
                        SettingControl(
                            Icons.Rounded.Animation, IconTone.Peach, "Page transitions",
                            prefs.pageTransition.description,
                        ) {
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                PageTransition.entries.forEachIndexed { index, option ->
                                    SegmentedButton(
                                        selected = prefs.pageTransition == option,
                                        onClick = {
                                            haptics.tick()
                                            viewModel.setPageTransition(option)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index, PageTransition.entries.size),
                                        icon = {},
                                    ) { Text(option.label, maxLines = 1, softWrap = false) }
                                }
                            }
                        }
                    }
                    tile {
                        SettingControl(
                            Icons.Rounded.Waves, IconTone.Teal, "Animation strength",
                            when {
                                prefs.animationStrength == DEFAULT_ANIMATION_STRENGTH -> "Step ${prefs.animationStrength + 1} of ${MAX_ANIMATION_STRENGTH + 1} (the app's usual feel)"
                                prefs.animationStrength < DEFAULT_ANIMATION_STRENGTH -> "Step ${prefs.animationStrength + 1} of ${MAX_ANIMATION_STRENGTH + 1} (softer than usual)"
                                else -> "Step ${prefs.animationStrength + 1} of ${MAX_ANIMATION_STRENGTH + 1} (rougher than usual)"
                            },
                        ) {
                            StepSlider(
                                level = prefs.animationStrength,
                                maxLevel = MAX_ANIMATION_STRENGTH,
                                onLevelChange = { level ->
                                    haptics.tick()
                                    viewModel.setAnimationStrength(level)
                                },
                                startLabel = "Softer",
                                endLabel = "Rougher",
                                contentDescription = "Animation strength",
                            )
                        }
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.SlowMotionVideo,
                            tone = IconTone.Green,
                            title = "Reduce motion",
                            subtitle = "Instant changes instead of springy animations",
                            checked = prefs.reducedMotion,
                            onCheckedChange = viewModel::setReducedMotion,
                        )
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.Vibration,
                            tone = IconTone.Pink,
                            title = "Haptic feedback",
                            subtitle = "Subtle vibrations for taps and toggles",
                            checked = prefs.hapticsEnabled,
                            onCheckedChange = viewModel::setHaptics,
                        )
                    }
                }

                SettingsSectionHeader("Accessibility")
                SettingsGroup {
                    tile {
                        SettingControl(Icons.Rounded.FormatSize, IconTone.Blue, "Text size", "${prefs.textScale.label} · on top of your system size") {
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                TextScale.entries.forEachIndexed { index, scale ->
                                    SegmentedButton(
                                        selected = prefs.textScale == scale,
                                        onClick = {
                                            haptics.tick()
                                            viewModel.setTextScale(scale)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index, TextScale.entries.size),
                                    ) { Text(scale.label) }
                                }
                            }
                        }
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.Tonality,
                            tone = IconTone.Red,
                            title = "High contrast",
                            subtitle = "Stronger text and outlines",
                            checked = prefs.highContrast,
                            onCheckedChange = viewModel::setHighContrast,
                        )
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}
