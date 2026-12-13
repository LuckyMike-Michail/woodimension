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

/** How the ring's bubble moves between tabs: the phone's navigation bar styles, on the ring. */
enum class RingStyle(val label: String, val description: String) {
    Calm("Calm", "Glides to the new tab with no bounce."),
    Bouncy("Bouncy", "A small bounce as it arrives."),
    Jelly("Jelly", "Stretches along the ring as it moves, and the icon pops."),
    Liquid("Liquid", "Flows like a drop: the front races ahead, the back follows."),
    Hop("Hop", "Hops over the ring to the new tab and lands with a squash."),
    Magnet("Magnet", "Glides and snaps into place. Drag along the ring to flick it.");

    companion object {
        fun from(name: String?): RingStyle = entries.firstOrNull { it.name == name } ?: Jelly
    }
}

/** How the content changes when you switch tabs (the phone's page transitions). */
enum class WatchTransition(val label: String, val description: String) {
    Slide("Slide", "Slides a little towards the new tab."),
    Fade("Fade", "Fades from one to the next."),
    Zoom("Zoom", "Grows in from slightly smaller."),
    CardSwipe("Card swipe", "The old page is pulled off like a card."),
    DepthStack("Depth stack", "Slides over while the old one sinks back."),
    Expand("Expand", "Grows out of the tab you tapped."),
    Living("Living", "Drops in with a bounce.");

    companion object {
        fun from(name: String?): WatchTransition = entries.firstOrNull { it.name == name } ?: Slide
    }
}

enum class WatchFont(val label: String) {
    Rounded("Google Sans Flex Rounded"), Flex("Google Sans Flex"), System("Watch font"), Serif("Serif");

    companion object {
        fun from(name: String?): WatchFont = entries.firstOrNull { it.name == name } ?: Rounded
    }
}

/** How you move between the five main screens. Watch only: the phone has no ring. */
enum class WatchNavStyle(val label: String, val description: String) {
    Ring("Ring", "Tap the half ring at the bottom of the screen."),
    Swipe("Swipe between screens", "Swipe left and right between the screens. The page follows your finger.");

    companion object {
        fun from(name: String?): WatchNavStyle = entries.firstOrNull { it.name == name } ?: Ring
    }
}

/** Names match the phone's PerformanceMode. */
enum class WatchPerformance(val label: String, val description: String) {
    HighQuality("Quality", "Every effect."),
    Default("Balanced", "Lively motion with less work."),
    Performance("Performance", "Quick and light: simple motion, easiest on the battery.");

    companion object {
        fun from(name: String?): WatchPerformance = entries.firstOrNull { it.name == name } ?: Default
    }
}

/** How My collection shows your pieces (the phone's Grid, List and Shelf). */
enum class CollectionView(val label: String) { Grid("Grid"), List("List"), Shelf("Shelf") }

/** The Christmas banner's time of day: Live follows the clock; the others pin it (the banner's clock button). */
enum class BannerTime(val label: String, val hour: Float?) {
    Live("Live", null), Sunrise("Sunrise", 7.2f), Day("Day", 12f), Sunset("Sunset", 16.6f), Night("Night", 21f);

    fun next(): BannerTime = entries[(ordinal + 1) % entries.size]

    companion object {
        fun from(name: String?): BannerTime = entries.firstOrNull { it.name == name } ?: Live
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
    val ringStyle: RingStyle = RingStyle.Jelly,
    val transition: WatchTransition = WatchTransition.Slide,
    /** 0 (softer) to 11 (rougher); 5 is the usual feel. */
    val strength: Int = 5,
    val font: WatchFont = WatchFont.Rounded,
    val borders: Boolean = false,
    /** 0..4 */
    val borderLevel: Int = 1,
    /** 0..4 */
    val highlight: Int = 2,
    val performance: WatchPerformance = WatchPerformance.Default,
    /** Watch only (not from the phone): a bubble with the screen's name shows in the clock's place for a moment. */
    val screenName: Boolean = true,
    /** Watch only: the ring, or swiping between screens. */
    val navStyle: WatchNavStyle = WatchNavStyle.Ring,
    /** Home's parts, in order (Customise Home). */
    val homeLayout: List<com.woodimension.app.data.model.HomeWidget> = com.woodimension.app.data.model.HomeWidget.defaults,
    val collectionView: CollectionView = CollectionView.List,
    /** Shelf lighting: the lamp over the shelf, with dust in its light. */
    val shelfLamp: Boolean = true,
    val bannerTime: BannerTime = BannerTime.Live,
    /** The guided tour of the new Home has been offered (once, after updating or the welcome tour). */
    val appTourOffered: Boolean = false,
    /** Watch only (also while matching the phone): light backgrounds with dark text instead of the usual black. */
    val light: Boolean = false,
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
    /** Animation strength (0 softest .. 11 roughest, 5 usual), for the watch's springs. */
    val animationStrength: Int = 5,
    val ringStyle: RingStyle = RingStyle.Jelly,
    val transition: WatchTransition = WatchTransition.Slide,
    val font: WatchFont = WatchFont.Rounded,
    val borders: Boolean = false,
    val borderLevel: Int = 1,
    val highlight: Int = 2,
    val performance: WatchPerformance = WatchPerformance.Default,
    /** Light mode: the phone's dark mode while matching a phone that sends it, otherwise the watch's own setting. */
    val light: Boolean = false,
    /** [light] comes from the phone (Match my phone, phone app 1.6.2 or newer). */
    val lightFromPhone: Boolean = false,
) {
    companion object {
        fun of(settings: WatchSettings, phone: WatchAppearance?): EffectiveAppearance =
            if (settings.matchPhone && phone != null) {
                EffectiveAppearance(
                    WatchTheme.from(phone.theme), phone.customMain, phone.customAccent, phone.textScale, phone.bold,
                    phone.highContrast, phone.reduceMotion, phone.haptics, fromPhone = true,
                    animationStrength = phone.animationStrength, ringStyle = RingStyle.from(phone.motionStyle),
                    transition = WatchTransition.from(phone.pageTransition), font = WatchFont.from(phone.font),
                    borders = phone.borders, borderLevel = phone.borderLevel, highlight = phone.highlight,
                    performance = WatchPerformance.from(phone.performance),
                    light = phone.dark?.let { !it } ?: settings.light, lightFromPhone = phone.dark != null,
                )
            } else {
                EffectiveAppearance(
                    settings.theme.takeIf { it != WatchTheme.Custom } ?: WatchTheme.Woodimension, 0, 0, settings.textSize.factor,
                    settings.bold, settings.highContrast, settings.reduceMotion, settings.haptics, fromPhone = false,
                    animationStrength = settings.strength, ringStyle = settings.ringStyle, transition = settings.transition,
                    font = settings.font, borders = settings.borders, borderLevel = settings.borderLevel, highlight = settings.highlight,
                    performance = settings.performance, light = settings.light,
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
        val before = _settings.value
        val next = change(before)
        _settings.value = next
        prefs.edit()
            .putBoolean("match_phone", next.matchPhone).putString("theme", next.theme.name).putString("text_size", next.textSize.name)
            .putBoolean("bold", next.bold).putBoolean("high_contrast", next.highContrast).putBoolean("reduce_motion", next.reduceMotion)
            .putBoolean("haptics", next.haptics).putBoolean("tour_seen", next.tourSeen)
            .putString("ring_style", next.ringStyle.name).putString("transition", next.transition.name).putInt("strength", next.strength)
            .putString("font", next.font.name).putBoolean("borders", next.borders).putInt("border_level", next.borderLevel)
            .putInt("highlight", next.highlight).putString("performance", next.performance.name).putBoolean("screen_name", next.screenName)
            .putString("nav_style", next.navStyle.name)
            .putString("home_layout", com.woodimension.app.data.model.HomeWidget.encode(next.homeLayout))
            .putString("collection_view", next.collectionView.name).putBoolean("shelf_lamp", next.shelfLamp)
            .putString("banner_time", next.bannerTime.name).putBoolean("app_tour_offered", next.appTourOffered)
            .putBoolean("light", next.light)
            .apply()
        // The tile is drawn in the app's colours too: redraw it only when they change (not for, say, the
        // collection view or the banner's time of day).
        if (tileLook(before) != tileLook(next)) refreshTile(context)
    }

    /** The settings the tile's colours come from. */
    private fun tileLook(s: WatchSettings) = listOf(s.matchPhone, s.theme, s.highContrast, s.highlight)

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
        ringStyle = RingStyle.from(prefs.getString("ring_style", null)),
        transition = WatchTransition.from(prefs.getString("transition", null)),
        strength = prefs.getInt("strength", 5).coerceIn(0, 11),
        font = WatchFont.from(prefs.getString("font", null)),
        borders = prefs.getBoolean("borders", false),
        borderLevel = prefs.getInt("border_level", 1).coerceIn(0, 4),
        highlight = prefs.getInt("highlight", 2).coerceIn(0, 4),
        performance = WatchPerformance.from(prefs.getString("performance", null)),
        screenName = prefs.getBoolean("screen_name", true),
        navStyle = WatchNavStyle.from(prefs.getString("nav_style", null)),
        homeLayout = com.woodimension.app.data.model.HomeWidget.parse(prefs.getString("home_layout", null)),
        collectionView = CollectionView.entries.firstOrNull { it.name == prefs.getString("collection_view", null) } ?: CollectionView.List,
        shelfLamp = prefs.getBoolean("shelf_lamp", true),
        bannerTime = BannerTime.from(prefs.getString("banner_time", null)),
        appTourOffered = prefs.getBoolean("app_tour_offered", false),
        light = prefs.getBoolean("light", false),
    )

    companion object {
        @Volatile private var instance: WatchSettingsStore? = null
        fun get(context: Context): WatchSettingsStore = instance ?: synchronized(this) {
            instance ?: WatchSettingsStore(context.applicationContext).also { instance = it }
        }
    }
}
