package com.woodimension.studio.ui

import android.content.Context
import androidx.compose.runtime.getValue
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

    fun choosePureBlack(on: Boolean) { pureBlack = on; prefs.edit().putBoolean("pure_black", on).apply() }
    fun chooseTextSize(size: TextSize) { textSize = size; prefs.edit().putString("text_size", size.name).apply() }
    fun chooseFont(choice: StudioFont) { font = choice; prefs.edit().putString("font", choice.name).apply() }
    fun choosePerformance(mode: StudioPerformance) { performance = mode; prefs.edit().putString("performance", mode.name).apply() }
    fun chooseTheme(choice: ThemeChoice) { theme = choice; prefs.edit().putString("theme", choice.name).apply() }
    fun chooseDynamicColour(on: Boolean) { dynamicColour = on; prefs.edit().putBoolean("dynamic_colour", on).apply() }
    fun chooseReduceMotion(on: Boolean) { reduceMotion = on; prefs.edit().putBoolean("reduce_motion", on).apply() }
}
