package com.woodimension.studio.ui

import android.content.Context
import androidx.compose.runtime.getValue
import com.woodimension.studio.ui.theme.StudioPageTransition
import com.woodimension.studio.ui.theme.MAX_ANIMATION_STRENGTH
import com.woodimension.studio.ui.theme.DEFAULT_ANIMATION_STRENGTH
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.woodimension.studio.ui.theme.StudioFont
import com.woodimension.studio.ui.theme.StudioPerformance
import com.woodimension.studio.ui.theme.TextSize
import com.woodimension.studio.ui.theme.ThemeChoice

/** Studio's own display settings, kept on this phone only. */
class StudioSettings(context: Context) {
    private val prefs = context.getSharedPreferences("studio_settings", Context.MODE_PRIVATE)

    var theme by mutableStateOf(ThemeChoice.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeChoice.System)
        private set
    var dynamicColour by mutableStateOf(prefs.getBoolean("dynamic_colour", false))
        private set
    var reduceMotion by mutableStateOf(prefs.getBoolean("reduce_motion", false))
        private set

    var pureBlack by mutableStateOf(prefs.getBoolean("pure_black", false))
        private set
    var textSize by mutableStateOf(TextSize.entries.firstOrNull { it.name == prefs.getString("text_size", null) } ?: TextSize.Default)
        private set
    var font by mutableStateOf(StudioFont.entries.firstOrNull { it.name == prefs.getString("font", null) } ?: StudioFont.Rounded)
        private set
    var performance by mutableStateOf(StudioPerformance.entries.firstOrNull { it.name == prefs.getString("performance", null) } ?: StudioPerformance.Balanced)
        private set

    var boldText by mutableStateOf(prefs.getBoolean("bold_text", false))
        private set
    fun chooseBoldText(on: Boolean) { boldText = on; prefs.edit().putBoolean("bold_text", on).apply() }

    var pageTransition by mutableStateOf(StudioPageTransition.entries.firstOrNull { it.name == prefs.getString("page_transition", null) } ?: StudioPageTransition.Fade)
        private set
    var animationStrength by mutableStateOf(prefs.getInt("animation_strength", DEFAULT_ANIMATION_STRENGTH).coerceIn(0, MAX_ANIMATION_STRENGTH))
        private set
    fun choosePageTransition(choice: StudioPageTransition) { pageTransition = choice; prefs.edit().putString("page_transition", choice.name).apply() }
    fun chooseAnimationStrength(step: Int) { animationStrength = step.coerceIn(0, MAX_ANIMATION_STRENGTH); prefs.edit().putInt("animation_strength", animationStrength).apply() }

    fun choosePureBlack(on: Boolean) { pureBlack = on; prefs.edit().putBoolean("pure_black", on).apply() }
    fun chooseTextSize(size: TextSize) { textSize = size; prefs.edit().putString("text_size", size.name).apply() }
    fun chooseFont(choice: StudioFont) { font = choice; prefs.edit().putString("font", choice.name).apply() }
    fun choosePerformance(mode: StudioPerformance) { performance = mode; prefs.edit().putString("performance", mode.name).apply() }
    fun chooseTheme(choice: ThemeChoice) { theme = choice; prefs.edit().putString("theme", choice.name).apply() }
    fun chooseDynamicColour(on: Boolean) { dynamicColour = on; prefs.edit().putBoolean("dynamic_colour", on).apply() }
    fun chooseReduceMotion(on: Boolean) { reduceMotion = on; prefs.edit().putBoolean("reduce_motion", on).apply() }
}
