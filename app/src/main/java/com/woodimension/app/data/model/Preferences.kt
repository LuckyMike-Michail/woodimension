package com.woodimension.app.data.model

enum class ThemeMode(val label: String) { System("System"), Light("Light"), Dark("Dark") }

enum class TextScale(val label: String, val factor: Float) {
    Default("Default", 1f),
    Large("Large", 1.15f),
    Largest("Largest", 1.3f),
}

/** Highest button border thickness step (five steps: 0 to 4). */
const val MAX_BORDER_LEVEL = 4

/** Highest highlight strength step (five steps: 0 to 4). */
const val MAX_HIGHLIGHT_LEVEL = 4

/** Where the navigation bar sits when a phone is turned sideways. */
enum class LandscapeNavPosition(val label: String) {
    Bottom("Bottom"),
    /** Upright beside the camera: left when the phone is turned left, right when turned right. */
    Side("Side"),
}

/** With the bar on the side: which end of the sideways phone it sits at. */
enum class SidePillEnd(val label: String) {
    /** The top of the phone, beside the camera. */
    Top("Top of phone"),
    /** The bottom of the phone, away from the camera. */
    Bottom("Bottom of phone"),
}

/** The app's colours: Woodimension's own, your wallpaper's (Material You), a ready-made theme, or your own. */
enum class ColorTheme(val label: String) {
    Woodimension("Woodimension"),
    /** Material You: colours from the wallpaper (Android 12 and newer). */
    Wallpaper("Wallpaper"),
    Forest("Forest"),
    Ocean("Ocean"),
    Lavender("Lavender"),
    Rose("Rose"),
    Honey("Honey"),
    Slate("Slate"),
    /** Built from the user's own main and accent colours. */
    Custom("Custom"),
}

/** Default colours for the Custom theme (ARGB): terracotta main, forest green accent. */
const val DEFAULT_CUSTOM_MAIN: Int = 0xFFB5651D.toInt()
const val DEFAULT_CUSTOM_ACCENT: Int = 0xFF3D6B35.toInt()

/** How the app balances visual quality against speed (Profile › Settings › Performance). */
enum class PerformanceMode(val label: String) {
    /** Every effect: cross-fading pages, soft-focus title changes, springy bars, living shapes. */
    HighQuality("Quality"),
    /** A balanced middle ground: expressive motion remains, with less visual work. */
    Default("Balanced"),
    /** Lighter and snappier: pages slide without fading, quicker springs, no background animations. */
    Performance("Performance"),
}

/** Look of the bottom navigation bar on phones. */
enum class NavBarStyle(val label: String) {
    /** Full-width bar along the bottom, with a bubble that slides between tabs. */
    Classic("Classic"),
    /** Rounded bar floating above the screen edge, with a growing capsule. */
    Pill("Pill"),
}

/** How My collection shows registered products. */
enum class CollectionViewMode(val label: String) { Grid("Grid"), List("List"), Shelf("Shelf") }

/** The wood the virtual display shelf is made of (woods Woodimension works with). */
enum class ShelfAppearance(val label: String) { Birch("Birch"), Spruce("Spruce") }

/**
 * Experimental features (Settings › Experimental features). All off by default, clearly
 * marked as unfinished, and resettable without touching products, designs or orders.
 */
data class ExperimentalSettings(
    val enabled: Boolean = false,
    /** A soft, moving light across the virtual shelf. */
    val shelfLighting: Boolean = false,
    /** Early previews of features still being designed, in Woodimension Labs. */
    val featurePreviews: Boolean = false,
    /** Fading interfaces: content blurs and fades into the tab title bar as it scrolls under it. */
    val fadingBars: Boolean = false,
) {
    val shelfLightingOn: Boolean get() = enabled && shelfLighting
    val featurePreviewsOn: Boolean get() = enabled && featurePreviews
    val fadingBarsOn: Boolean get() = enabled && fadingBars
}

data class UserPreferences(
    val displayName: String = "",
    val themeMode: ThemeMode = ThemeMode.System,
    /** Colour theme; Wallpaper replaces the old "Material You colours" switch. */
    val colorTheme: ColorTheme = ColorTheme.Woodimension,
    /** Custom theme: main colour (ARGB). */
    val customMainColor: Int = DEFAULT_CUSTOM_MAIN,
    /** Custom theme: accent colour (ARGB). */
    val customAccentColor: Int = DEFAULT_CUSTOM_ACCENT,
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val textScale: TextScale = TextScale.Default,
    val highContrast: Boolean = false,
    /** Quality, Balanced (Default) or Performance. Balanced on a fresh install. */
    val performanceMode: PerformanceMode = PerformanceMode.Default,
    /** Bottom navigation style on phones: the classic full-width bar, or the floating pill. */
    val navBarStyle: NavBarStyle = NavBarStyle.Classic,
    /** Show tab names: under the icons (classic bar, rail) or in the selected capsule (pill). */
    val navLabels: Boolean = true,
    /** Landscape on phones only; tablets always use the side rail. */
    val landscapeNavPosition: LandscapeNavPosition = LandscapeNavPosition.Bottom,
    /** With [LandscapeNavPosition.Side]: next to the camera (Top) or at the other end (Bottom). */
    val sidePillEnd: SidePillEnd = SidePillEnd.Top,
    /** Pure black backgrounds while the dark theme is showing (for OLED screens). */
    val oledBlack: Boolean = false,
    /**
     * How strongly cards, rows and the pill are tinted with the accent colour while Material
     * You or pure black is on: 0 (subtle) to [MAX_HIGHLIGHT_LEVEL] (strong).
     */
    val highlightLevel: Int = 2,
    /** Borders around large clickable cards, rows and the navigation pill. */
    val buttonBorders: Boolean = false,
    /** Border thickness step, 0 (thinnest) to [MAX_BORDER_LEVEL] (thickest). */
    val buttonBorderLevel: Int = 1,
    /** When diagnostics were last sent (epoch millis), for the short anti-duplicate cooldown. */
    val lastDiagnosticsSentAt: Long = 0L,
    /** Wood Library entries the user has opened (Wood Explorer progress). */
    val exploredWoods: Set<String> = emptySet(),
    /** Completed care guide steps, stored as "guideId:stepIndex". */
    val completedCareSteps: Set<String> = emptySet(),
    /** Home announcements the user dismissed (by id). They stay listed in Woodimension Labs. */
    val dismissedAnnouncements: Set<String> = emptySet(),
    /**
     * The first-launch introduction has been finished or skipped. Null when never recorded:
     * the app then decides from whether this is a fresh install or an update (see AppViewModel).
     */
    val onboardingCompleted: Boolean? = null,
    val notifications: NotificationPreferences = NotificationPreferences(),
    val experimental: ExperimentalSettings = ExperimentalSettings(),
    val collectionViewMode: CollectionViewMode = CollectionViewMode.Grid,
    val shelfAppearance: ShelfAppearance = ShelfAppearance.Birch,
    /** Virtual shelf arrangement: registered product id to slot number. */
    val shelfSlots: Map<Long, Int> = emptyMap(),
)
