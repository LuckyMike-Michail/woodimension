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
    /** Colour theme. Studio 0.5 and older had a "Dynamic colours" switch: on becomes the Wallpaper theme. */
    var colorTheme by mutableStateOf(
        com.woodimension.studio.ui.theme.StudioColorTheme.entries.firstOrNull { it.name == prefs.getString("color_theme", null) }
            ?: if (prefs.getBoolean("dynamic_colour", false)) com.woodimension.studio.ui.theme.StudioColorTheme.Wallpaper else com.woodimension.studio.ui.theme.StudioColorTheme.Woodimension,
    )
        private set
    var customMain by mutableStateOf(prefs.getInt("custom_main", com.woodimension.studio.ui.theme.DEFAULT_CUSTOM_MAIN))
        private set
    var customAccent by mutableStateOf(prefs.getInt("custom_accent", com.woodimension.studio.ui.theme.DEFAULT_CUSTOM_ACCENT))
        private set
    var highContrast by mutableStateOf(prefs.getBoolean("high_contrast", false))
        private set
    /** Accent tint on cards and the pill, 0 (subtle) to 4 (strong). */
    var highlightLevel by mutableStateOf(prefs.getInt("highlight_level", 2).coerceIn(0, com.woodimension.studio.ui.theme.MAX_HIGHLIGHT_LEVEL))
        private set
    /** Button borders: -1 off, otherwise an index into ButtonBorderWidths. */
    var buttonBorder by mutableStateOf(prefs.getInt("button_border", -1).coerceIn(-1, com.woodimension.studio.ui.theme.ButtonBorderWidths.lastIndex))
        private set
    var haptics by mutableStateOf(prefs.getBoolean("haptics", true))
        private set
    var pillLabels by mutableStateOf(com.woodimension.studio.ui.theme.PillLabels.entries.firstOrNull { it.name == prefs.getString("pill_labels", null) } ?: com.woodimension.studio.ui.theme.PillLabels.Brief)
        private set
    /** The Overview's cards, in order (Customise overview). */
    var overview by mutableStateOf(OverviewCard.decode(prefs.getString("overview", null)))
        private set

    fun chooseColorTheme(theme: com.woodimension.studio.ui.theme.StudioColorTheme) { colorTheme = theme; prefs.edit().putString("color_theme", theme.name).apply() }
    fun chooseCustomColors(main: Int, accent: Int) { customMain = main; customAccent = accent; prefs.edit().putInt("custom_main", main).putInt("custom_accent", accent).apply() }
    fun chooseHighContrast(on: Boolean) { highContrast = on; prefs.edit().putBoolean("high_contrast", on).apply() }
    fun chooseHighlightLevel(level: Int) { highlightLevel = level.coerceIn(0, com.woodimension.studio.ui.theme.MAX_HIGHLIGHT_LEVEL); prefs.edit().putInt("highlight_level", highlightLevel).apply() }
    fun chooseButtonBorder(step: Int) { buttonBorder = step.coerceIn(-1, com.woodimension.studio.ui.theme.ButtonBorderWidths.lastIndex); prefs.edit().putInt("button_border", buttonBorder).apply() }
    fun chooseHaptics(on: Boolean) { haptics = on; prefs.edit().putBoolean("haptics", on).apply() }
    fun choosePillLabels(choice: com.woodimension.studio.ui.theme.PillLabels) { pillLabels = choice; prefs.edit().putString("pill_labels", choice.name).apply() }
    fun chooseOverview(cards: List<OverviewCardSetting>) { overview = cards; prefs.edit().putString("overview", OverviewCard.encode(cards)).apply() }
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
    fun chooseReduceMotion(on: Boolean) { reduceMotion = on; prefs.edit().putBoolean("reduce_motion", on).apply() }
}

/** The cards the Overview can show (Customise overview). */
enum class OverviewCard(val label: String, val description: String, val onByDefault: Boolean) {
    Orders("Orders", "Pending, in production, ready and completed", true),
    Handovers("Handovers", "Waiting for pickup and posted orders", true),
    QuickActions("Quick actions", "Shortcuts to products, news, polls and codes", true),
    Analytics("Analytics", "Time to finish and the weekly chart", false),
    Monitor("Cloud monitor", "Today's totals from the backend", false);

    companion object {
        val defaults: List<OverviewCardSetting> = entries.map { OverviewCardSetting(it, it.onByDefault) }

        /** "Orders:1,Analytics:0,…"; unknown names are dropped and new cards are added at the end. */
        fun decode(text: String?): List<OverviewCardSetting> {
            if (text.isNullOrBlank()) return defaults
            val read = text.split(',').mapNotNull { part ->
                val (name, on) = part.split(':').let { it.getOrNull(0) to it.getOrNull(1) }
                entries.firstOrNull { it.name == name }?.let { OverviewCardSetting(it, on == "1") }
            }.distinctBy { it.card }
            return read + entries.filter { e -> read.none { it.card == e } }.map { OverviewCardSetting(it, it.onByDefault) }
        }

        fun encode(cards: List<OverviewCardSetting>): String = cards.joinToString(",") { "${it.card.name}:${if (it.shown) 1 else 0}" }
    }
}

data class OverviewCardSetting(val card: OverviewCard, val shown: Boolean)

