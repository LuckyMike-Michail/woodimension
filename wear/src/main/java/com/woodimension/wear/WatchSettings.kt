package com.woodimension.wear

import android.content.Context
import com.woodimension.shared.watch.WatchAppearance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The watch's colour themes. [WatchFace] uses the watch face's colours (Wear OS 6 and newer). */
enum class WatchTheme(val label: String) {
    Woodimension("Woodimension"),
    WatchFace("Watch face colours"),
    Forest("Forest"),
    Ocean("Ocean"),
    Lavender("Lavender"),
    Rose("Rose"),
    Honey("Honey"),
    Slate("Slate"),
    /** Only from the phone (Match my phone): built from the phone's own main and accent colours. */
    Custom("Your phone's colours");

    companion object {
        fun from(name: String?): WatchTheme = entries.firstOrNull { it.name == name } ?: Woodimension
        /** What the watch offers when choosing by itself. */
        val choosable: List<WatchTheme> = entries.filter { it != Custom }
    }
}

enum class WatchTextSize(val label: String, val factor: Float) {
    Default("Default", 1f), Large("Large", 1.15f), Largest("Largest", 1.3f);

    companion object {
        fun closest(factor: Float): WatchTextSize = entries.minBy { kotlin.math.abs(it.factor - factor) }
    }
}

/** The watch's own appearance choices, and what the watch has shown the person already. */
data class WatchSettings(
    /** Follow the phone's appearance when it sends one. */
    val matchPhone: Boolean = true,
    val theme: WatchTheme = WatchTheme.Woodimension,
    val textSize: WatchTextSize = WatchTextSize.Default,
    val bold: Boolean = false,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val haptics: Boolean = true,
    /** The welcome tour has been seen (it's offered once, after the first pairing). */
    val tourSeen: Boolean = false,
)

/** What's actually shown: the phone's appearance (Match my phone) or the watch's own. */
data class EffectiveAppearance(
    val theme: WatchTheme,
    val customMain: Int,
    val customAccent: Int,
    val textSize: Float,
    val bold: Boolean,
    val highContrast: Boolean,
    val reduceMotion: Boolean,
    val haptics: Boolean,
    val fromPhone: Boolean,
    /** The phone's animation strength (0 softest .. 11 roughest, 5 usual) and navigation bar style, for the watch's springs. */
    val animationStrength: Int = 5,
    val motionStyle: String = "Jelly",
) {
    companion object {
        fun of(settings: WatchSettings, phone: WatchAppearance?): EffectiveAppearance =
            if (settings.matchPhone && phone != null) {
                EffectiveAppearance(
                    WatchTheme.from(phone.theme), phone.customMain, phone.customAccent, phone.textScale, phone.bold,
                    phone.highContrast, phone.reduceMotion, phone.haptics, fromPhone = true,
                    animationStrength = phone.animationStrength, motionStyle = phone.motionStyle,
                )
            } else {
                EffectiveAppearance(
                    settings.theme.takeIf { it != WatchTheme.Custom } ?: WatchTheme.Woodimension, 0, 0, settings.textSize.factor,
                    settings.bold, settings.highContrast, settings.reduceMotion, settings.haptics, fromPhone = false,
                )
            }
    }
}

/** Saved in the watch's own preferences; never sent anywhere. */
class WatchSettingsStore private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("watch_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<WatchSettings> = _settings.asStateFlow()

    fun update(change: (WatchSettings) -> WatchSettings) {
        val next = change(_settings.value)
        _settings.value = next
        prefs.edit()
            .putBoolean("match_phone", next.matchPhone).putString("theme", next.theme.name).putString("text_size", next.textSize.name)
            .putBoolean("bold", next.bold).putBoolean("high_contrast", next.highContrast).putBoolean("reduce_motion", next.reduceMotion)
            .putBoolean("haptics", next.haptics).putBoolean("tour_seen", next.tourSeen)
            .apply()
        // The tile is drawn in the app's colours too.
        refreshTile(context)
    }

    /** Forgetting the phone starts fresh: the tour is offered again after the next pairing. */
    fun forgetTour() = update { it.copy(tourSeen = false) }

    private fun load() = WatchSettings(
        matchPhone = prefs.getBoolean("match_phone", true),
        theme = WatchTheme.from(prefs.getString("theme", null)),
        textSize = WatchTextSize.entries.firstOrNull { it.name == prefs.getString("text_size", null) } ?: WatchTextSize.Default,
        bold = prefs.getBoolean("bold", false),
        highContrast = prefs.getBoolean("high_contrast", false),
        reduceMotion = prefs.getBoolean("reduce_motion", false),
        haptics = prefs.getBoolean("haptics", true),
        tourSeen = prefs.getBoolean("tour_seen", false),
    )

    companion object {
        @Volatile private var instance: WatchSettingsStore? = null
        fun get(context: Context): WatchSettingsStore = instance ?: synchronized(this) {
            instance ?: WatchSettingsStore(context.applicationContext).also { instance = it }
        }
    }
}
