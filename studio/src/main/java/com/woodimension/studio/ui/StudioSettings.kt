package com.woodimension.studio.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

    fun chooseTheme(choice: ThemeChoice) { theme = choice; prefs.edit().putString("theme", choice.name).apply() }
    fun chooseDynamicColour(on: Boolean) { dynamicColour = on; prefs.edit().putBoolean("dynamic_colour", on).apply() }
    fun chooseReduceMotion(on: Boolean) { reduceMotion = on; prefs.edit().putBoolean("reduce_motion", on).apply() }
}
