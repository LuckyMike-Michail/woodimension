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

/** How the floating navigation pill moves when you press and switch tabs (Navigation bar › Animation). */
enum class PillAnimation(val label: String, val description: String) {
    /** Smooth and settled: a gentle glide, no bounce. */
    Calm("Calm", "Smooth and settled: the capsule glides to the new tab with no bounce, and a press is a light dip."),
    /** The pill's original feel: a small bounce as the capsule opens, and a press that shrinks and springs back. */
    Bouncy("Bouncy", "The capsule opens with a small bounce, and a press shrinks the tab and springs it back."),
    /** The most playful: tabs squish when pressed, the capsule stretches as it moves, and the icon pops. */
    Jelly("Jelly", "Tabs squish like jelly when pressed, the capsule stretches as it moves and the icon pops."),
    /** A drop of liquid: the front races ahead, the back follows, a thin neck between, then a round settle. */
    Liquid("Liquid", "The capsule flows like a drop of liquid: its front races ahead, its back follows through a thin neck, and it settles with a wobble."),
    /** The capsule hops to the new tab in an arc under gravity and lands with a squash. */
    Hop("Hop", "The capsule hops to the new tab in a little arc, carrying its icon, and lands with a squash."),
    /** Swipe along the bar to flick the capsule; it glides with friction and a magnet snaps it into a tab. */
    Magnet("Magnet", "Swipe along the bar to flick the capsule: it glides, slows with friction and a magnet snaps it into the nearest tab. Tabs lean towards your finger."),
}

/** The typeface the whole app is written in (Appearance › Font). */
enum class AppFont(val label: String, val description: String) {
    /** Google Sans Flex with its rounded axis fully on: the app's own look. */
    Rounded("Google Sans Flex Rounded", "Soft, round letter ends. The app's own look."),
    /** The same family with its standard, sharper letter ends. */
    Flex("Google Sans Flex", "The same family with standard, sharper letter ends."),
    /** Whatever font the phone itself uses. */
    System("System font", "Your phone's own font."),
    /** A classic serif, for a bookish feel. */
    Serif("Serif", "A classic, bookish look."),
}

/** How screens change when you open them or switch tabs (Appearance › Page transitions). */
enum class PageTransition(val label: String, val description: String) {
    /** The app's own: the new screen slides in (and fades in) while the old one drifts away. */
    Slide("Slide", "The new screen slides in while the old one drifts away."),
    /** One screen fades out as the next fades in. */
    Fade("Fade", "One screen fades into the next, with no movement."),
    /** The new screen grows in from slightly smaller while the old one fades away. */
    Zoom("Zoom", "The new screen grows in from slightly smaller while the old one fades away."),
    /** A deck of cards: tab changes pull the top card off sideways; deeper screens come in over it from the left. */
    CardSwipe("Card swipe", "Screens are a deck of cards: changing tabs pulls the top card off to that side, tilting as it goes, and deeper screens come in over it from the left."),
    /** Cards stacking: the new one slides over on a spring while the one below sinks back. */
    DepthStack("Depth stack", "Screens stack like cards: the new one slides over on a spring while the one underneath sinks back, smaller and dimmer."),
    /** The new screen grows out of the spot you tapped, and shrinks back into it. */
    Expand("Expand", "The new screen grows out of the spot you tapped, rounded at first, and shrinks back into it when you go back."),
    /** Springy pages that build in band by band, and lean a little when you scroll fast. */
    Living("Living", "Pages drop in with a bounce and build from the top down, and lean a little when you scroll fast, then settle."),
}

/** Steps on the animation strength slider: positions 0 (Softer) to [MAX_ANIMATION_STRENGTH] (Rougher). */
const val MAX_ANIMATION_STRENGTH: Int = 11

/** The step that keeps the app's springs exactly as they have always been. */
const val DEFAULT_ANIMATION_STRENGTH: Int = 5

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
    /** Switching theme: the content zooms out and blurs, then a glowing wave crosses the screen (up to light, down to dark). */
    val themeShockwave: Boolean = false,
) {
    val shelfLightingOn: Boolean get() = enabled && shelfLighting
    val featurePreviewsOn: Boolean get() = enabled && featurePreviews
    val fadingBarsOn: Boolean get() = enabled && fadingBars
    val themeShockwaveOn: Boolean get() = enabled && themeShockwave
}

data class UserPreferences(
    val displayName: String = "",
    /** Home's widgets, in order (Customise Home). */
    val homeLayout: List<HomeWidget> = HomeWidget.defaults,
    /** The seasonal banner's time of day (0 to 24), or null to follow the clock (Live). */
    val bannerHour: Float? = null,
    /** The guided tour of Home is waiting to be offered (set when someone has just finished the welcome tour). */
    val homeTourPending: Boolean = false,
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
    /** How the floating pill moves (Navigation bar › Animation). */
    val pillAnimation: PillAnimation = PillAnimation.Jelly,
    /** How strong the app's springs are, from 0 (Softer) to [MAX_ANIMATION_STRENGTH] (Rougher). */
    val animationStrength: Int = DEFAULT_ANIMATION_STRENGTH,
    /** How screens change (Appearance › Page transitions). */
    val pageTransition: PageTransition = PageTransition.Slide,
    /** The typeface used across the app (Appearance › Font). */
    val appFont: AppFont = AppFont.Rounded,
    /** Every text weight is stepped up two levels (Appearance › Font › Bold text). */
    val boldText: Boolean = false,
    /** Bottom navigation style on phones: the classic full-width bar, or the floating pill. */
    val navBarStyle: NavBarStyle = NavBarStyle.Classic,
    /** Show tab names: under the icons (classic bar, rail) or in the selected capsule (pill). */
    val navLabels: Boolean = true,
    /** Swipe sideways on a tab's screen to move to the next tab, the page following your finger. */
    val swipeTabs: Boolean = false,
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
    /** Centimetres or inches, for sizes in Creative Studio and on product pages (Appearance › Measurements). */
    val measurementUnit: MeasurementUnit = MeasurementUnit.Centimetres,
    /** Update reminders (Check for updates). Off by default. */
    val updateReminder: com.woodimension.app.data.update.UpdateReminder = com.woodimension.app.data.update.UpdateReminder.Off,
    /** The last version a reminder was shown for (never repeated). Kept on this phone only. */
    val updateRemindedVersion: String = "",
)
