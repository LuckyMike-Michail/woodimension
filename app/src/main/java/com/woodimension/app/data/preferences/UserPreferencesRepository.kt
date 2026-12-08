package com.woodimension.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.woodimension.app.data.model.MAX_BORDER_LEVEL
import com.woodimension.app.data.model.MAX_HIGHLIGHT_LEVEL
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.woodimension.app.data.model.ColorTheme
import com.woodimension.app.data.model.CollectionViewMode
import com.woodimension.app.data.model.ExperimentalSettings
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.data.model.NotificationPreferences
import com.woodimension.app.data.model.ShelfAppearance
import com.woodimension.app.data.model.DEFAULT_CUSTOM_ACCENT
import com.woodimension.app.data.model.DEFAULT_CUSTOM_MAIN
import com.woodimension.app.data.model.LandscapeNavPosition
import com.woodimension.app.data.model.SidePillEnd
import com.woodimension.app.data.model.NavBarStyle
import com.woodimension.app.data.model.PerformanceMode
import com.woodimension.app.data.model.PillAnimation
import com.woodimension.app.data.model.DEFAULT_ANIMATION_STRENGTH
import com.woodimension.app.data.model.MAX_ANIMATION_STRENGTH
import com.woodimension.app.data.model.AppFont
import com.woodimension.app.data.model.PageTransition
import com.woodimension.app.data.model.TextScale
import com.woodimension.app.data.model.ThemeMode
import com.woodimension.app.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.woodimensionDataStore: DataStore<Preferences> by preferencesDataStore(name = "woodimension_preferences")

/** Device-local settings and lightweight learning progress. Nothing here leaves the device. */
class UserPreferencesRepository(context: Context) {

    private val store = context.woodimensionDataStore

    private object Keys {
        val DisplayName = stringPreferencesKey("display_name")
        val ThemeMode = stringPreferencesKey("theme_mode")
        /** Old "Material You colours" switch; only read to carry it over to [ColorTheme]. */
        val DynamicColor = booleanPreferencesKey("dynamic_color")
        val ColorTheme = stringPreferencesKey("color_theme")
        val CustomMainColor = intPreferencesKey("custom_main_color")
        val CustomAccentColor = intPreferencesKey("custom_accent_color")
        val ReducedMotion = booleanPreferencesKey("reduced_motion")
        val Haptics = booleanPreferencesKey("haptics")
        val TextScale = stringPreferencesKey("text_scale")
        val HighContrast = booleanPreferencesKey("high_contrast")
        // Replaces the old "floating_nav_bar" switch, so everyone starts on the classic bar.
        val NavBarStyle = stringPreferencesKey("nav_bar_style")
        val PerformanceMode = stringPreferencesKey("performance_mode")
        val PillAnimation = stringPreferencesKey("pill_animation")
        val AnimationStrength = intPreferencesKey("animation_strength")
        val PageTransition = stringPreferencesKey("page_transition")
        val AppFont = stringPreferencesKey("app_font")
        val BoldText = booleanPreferencesKey("bold_text")
        val OledBlack = booleanPreferencesKey("oled_black")
        val ButtonBorders = booleanPreferencesKey("button_borders")
        val HighlightLevel = intPreferencesKey("highlight_level")
        val ButtonBorderLevel = intPreferencesKey("button_border_level")
        val LandscapeNavPosition = stringPreferencesKey("landscape_nav_position")
        val SidePillEnd = stringPreferencesKey("side_pill_end")
        val NavLabels = booleanPreferencesKey("nav_labels")
        val SwipeTabs = booleanPreferencesKey("swipe_tabs")
        val LastDiagnosticsSentAt = longPreferencesKey("last_diagnostics_sent_at")
        val ExploredWoods = stringSetPreferencesKey("explored_woods")
        val CareSteps = stringSetPreferencesKey("care_steps")
        val DismissedAnnouncements = stringSetPreferencesKey("dismissed_announcements")
        val OnboardingCompleted = booleanPreferencesKey("onboarding_completed")
        val NotificationsEnabled = stringSetPreferencesKey("notifications_enabled")
        val NotificationPermissionAsked = booleanPreferencesKey("notification_permission_asked")
        val Experimental = booleanPreferencesKey("experimental_enabled")
        val ExperimentalShelfLighting = booleanPreferencesKey("experimental_shelf_lighting")
        val ExperimentalFeaturePreviews = booleanPreferencesKey("experimental_feature_previews")
        val ExperimentalFadingBars = booleanPreferencesKey("experimental_fading_bars")
        val ExperimentalThemeShockwave = booleanPreferencesKey("experimental_theme_shockwave")
        val CollectionViewMode = stringPreferencesKey("collection_view_mode")
        val HomeLayout = stringPreferencesKey("home_layout")
        val BannerHour = stringPreferencesKey("banner_hour")
        val HomeTourPending = booleanPreferencesKey("home_tour_pending")
        val ShelfAppearance = stringPreferencesKey("shelf_appearance")
        val ShelfSlots = stringSetPreferencesKey("shelf_slots")
        val MeasurementUnit = stringPreferencesKey("measurement_unit")
        val UpdateReminder = stringPreferencesKey("update_reminder")
        val UpdateRemindedVersion = stringPreferencesKey("update_reminded_version")
    }

    val preferences: Flow<UserPreferences> = store.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { p ->
            UserPreferences(
                displayName = p[Keys.DisplayName].orEmpty(),
                themeMode = p[Keys.ThemeMode]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.System,
                // Anyone who had Material You switched on keeps it, as the Wallpaper theme.
                colorTheme = p[Keys.ColorTheme]?.let { name -> ColorTheme.entries.firstOrNull { it.name == name } }
                    ?: if (p[Keys.DynamicColor] == true) ColorTheme.Wallpaper else ColorTheme.Woodimension,
                customMainColor = p[Keys.CustomMainColor] ?: DEFAULT_CUSTOM_MAIN,
                customAccentColor = p[Keys.CustomAccentColor] ?: DEFAULT_CUSTOM_ACCENT,
                reducedMotion = p[Keys.ReducedMotion] ?: false,
                hapticsEnabled = p[Keys.Haptics] ?: true,
                textScale = p[Keys.TextScale]?.let { name -> TextScale.entries.firstOrNull { it.name == name } } ?: TextScale.Default,
                highContrast = p[Keys.HighContrast] ?: false,
                navBarStyle = p[Keys.NavBarStyle]?.let { name -> NavBarStyle.entries.firstOrNull { it.name == name } }
                    ?: NavBarStyle.Classic,
                pillAnimation = p[Keys.PillAnimation]?.let { name -> PillAnimation.entries.firstOrNull { it.name == name } }
                    ?: PillAnimation.Jelly,
                animationStrength = (p[Keys.AnimationStrength] ?: DEFAULT_ANIMATION_STRENGTH).coerceIn(0, MAX_ANIMATION_STRENGTH),
                boldText = p[Keys.BoldText] ?: false,
                appFont = p[Keys.AppFont]?.let { name -> AppFont.entries.firstOrNull { it.name == name } } ?: AppFont.Rounded,
                pageTransition = p[Keys.PageTransition]?.let { name -> PageTransition.entries.firstOrNull { it.name == name } }
                    ?: PageTransition.Slide,
                performanceMode = p[Keys.PerformanceMode]?.let { name -> PerformanceMode.entries.firstOrNull { it.name == name } }
                    ?: PerformanceMode.Default,
                oledBlack = p[Keys.OledBlack] ?: false,
                navLabels = p[Keys.NavLabels] ?: true,
                swipeTabs = p[Keys.SwipeTabs] ?: false,
                buttonBorders = p[Keys.ButtonBorders] ?: false,
                highlightLevel = (p[Keys.HighlightLevel] ?: 2).coerceIn(0, MAX_HIGHLIGHT_LEVEL),
                buttonBorderLevel = (p[Keys.ButtonBorderLevel] ?: 1).coerceIn(0, MAX_BORDER_LEVEL),
                landscapeNavPosition = p[Keys.LandscapeNavPosition]
                    ?.let { name -> LandscapeNavPosition.entries.firstOrNull { it.name == name } }
                    ?: LandscapeNavPosition.Bottom,
                sidePillEnd = p[Keys.SidePillEnd]
                    ?.let { name -> SidePillEnd.entries.firstOrNull { it.name == name } }
                    ?: SidePillEnd.Top,
                lastDiagnosticsSentAt = p[Keys.LastDiagnosticsSentAt] ?: 0L,
                exploredWoods = p[Keys.ExploredWoods] ?: emptySet(),
                completedCareSteps = p[Keys.CareSteps] ?: emptySet(),
                dismissedAnnouncements = p[Keys.DismissedAnnouncements] ?: emptySet(),
                homeLayout = com.woodimension.app.data.model.HomeWidget.parse(p[Keys.HomeLayout]),
                bannerHour = p[Keys.BannerHour]?.toFloatOrNull()?.takeIf { it in 0f..24f },
                homeTourPending = p[Keys.HomeTourPending] ?: false,
                onboardingCompleted = p[Keys.OnboardingCompleted],
                notifications = NotificationPreferences(
                    enabled = p[Keys.NotificationsEnabled]?.mapNotNull(NotificationCategory::fromKey)?.toSet()
                        ?: NotificationPreferences().enabled,
                    permissionAsked = p[Keys.NotificationPermissionAsked] ?: false,
                ),
                experimental = ExperimentalSettings(
                    enabled = p[Keys.Experimental] ?: false,
                    shelfLighting = p[Keys.ExperimentalShelfLighting] ?: false,
                    featurePreviews = p[Keys.ExperimentalFeaturePreviews] ?: false,
                    fadingBars = p[Keys.ExperimentalFadingBars] ?: false,
                    themeShockwave = p[Keys.ExperimentalThemeShockwave] ?: false,
                ),
                collectionViewMode = p[Keys.CollectionViewMode]
                    ?.let { name -> CollectionViewMode.entries.firstOrNull { it.name == name } } ?: CollectionViewMode.Grid,
                shelfAppearance = p[Keys.ShelfAppearance]
                    ?.let { name -> ShelfAppearance.entries.firstOrNull { it.name == name } } ?: ShelfAppearance.Birch,
                shelfSlots = ShelfArrangement.decode(p[Keys.ShelfSlots] ?: emptySet()),
                measurementUnit = p[Keys.MeasurementUnit]
                    ?.let { name -> com.woodimension.app.data.model.MeasurementUnit.entries.firstOrNull { it.name == name } }
                    ?: com.woodimension.app.data.model.MeasurementUnit.Centimetres,
                updateReminder = p[Keys.UpdateReminder]
                    ?.let { name -> com.woodimension.app.data.update.UpdateReminder.entries.firstOrNull { it.name == name } }
                    ?: com.woodimension.app.data.update.UpdateReminder.Off,
                updateRemindedVersion = p[Keys.UpdateRemindedVersion].orEmpty(),
            )
        }

    suspend fun setDisplayName(name: String) {
        store.edit { it[Keys.DisplayName] = name.trim().take(MAX_NAME_LENGTH) }
    }

    suspend fun setThemeMode(mode: ThemeMode) { store.edit { it[Keys.ThemeMode] = mode.name } }
    suspend fun setColorTheme(theme: ColorTheme) { store.edit { it[Keys.ColorTheme] = theme.name } }
    suspend fun setCustomColors(main: Int, accent: Int) {
        store.edit {
            it[Keys.CustomMainColor] = main
            it[Keys.CustomAccentColor] = accent
        }
    }
    suspend fun setReducedMotion(enabled: Boolean) { store.edit { it[Keys.ReducedMotion] = enabled } }
    suspend fun setHapticsEnabled(enabled: Boolean) { store.edit { it[Keys.Haptics] = enabled } }
    suspend fun setTextScale(scale: TextScale) { store.edit { it[Keys.TextScale] = scale.name } }
    suspend fun setHighContrast(enabled: Boolean) { store.edit { it[Keys.HighContrast] = enabled } }
    suspend fun setNavBarStyle(style: NavBarStyle) { store.edit { it[Keys.NavBarStyle] = style.name } }
    suspend fun setPillAnimation(animation: PillAnimation) { store.edit { it[Keys.PillAnimation] = animation.name } }
    suspend fun setAnimationStrength(step: Int) { store.edit { it[Keys.AnimationStrength] = step.coerceIn(0, MAX_ANIMATION_STRENGTH) } }
    suspend fun setBoldText(on: Boolean) { store.edit { it[Keys.BoldText] = on } }
    suspend fun setAppFont(font: AppFont) { store.edit { it[Keys.AppFont] = font.name } }
    suspend fun setPageTransition(transition: PageTransition) { store.edit { it[Keys.PageTransition] = transition.name } }
    suspend fun setPerformanceMode(mode: PerformanceMode) { store.edit { it[Keys.PerformanceMode] = mode.name } }

    /**
     * Records the performance mode once, if none is saved yet: Balanced on a fresh install, and
     * Quality (what earlier versions used) for someone updating, so an update never changes how
     * the app feels.
     */
    suspend fun settlePerformanceMode(freshInstall: Boolean) {
        store.edit {
            if (it[Keys.PerformanceMode] == null) {
                it[Keys.PerformanceMode] = (if (freshInstall) PerformanceMode.Default else PerformanceMode.HighQuality).name
            }
        }
    }
    suspend fun setUpdateReminder(choice: com.woodimension.app.data.update.UpdateReminder) { store.edit { it[Keys.UpdateReminder] = choice.name } }
    suspend fun setUpdateRemindedVersion(version: String) { store.edit { it[Keys.UpdateRemindedVersion] = version } }
    suspend fun setMeasurementUnit(unit: com.woodimension.app.data.model.MeasurementUnit) { store.edit { it[Keys.MeasurementUnit] = unit.name } }
    suspend fun setOledBlack(enabled: Boolean) { store.edit { it[Keys.OledBlack] = enabled } }
    suspend fun setNavLabels(enabled: Boolean) { store.edit { it[Keys.NavLabels] = enabled } }
    suspend fun setSwipeTabs(enabled: Boolean) { store.edit { it[Keys.SwipeTabs] = enabled } }
    suspend fun setButtonBorders(enabled: Boolean) { store.edit { it[Keys.ButtonBorders] = enabled } }
    suspend fun setHighlightLevel(level: Int) {
        store.edit { it[Keys.HighlightLevel] = level.coerceIn(0, MAX_HIGHLIGHT_LEVEL) }
    }
    suspend fun setButtonBorderLevel(level: Int) {
        store.edit { it[Keys.ButtonBorderLevel] = level.coerceIn(0, MAX_BORDER_LEVEL) }
    }
    suspend fun setLandscapeNavPosition(position: LandscapeNavPosition) {
        store.edit { it[Keys.LandscapeNavPosition] = position.name }
    }
    suspend fun setSidePillEnd(end: SidePillEnd) { store.edit { it[Keys.SidePillEnd] = end.name } }
    suspend fun markDiagnosticsSent(atMillis: Long) { store.edit { it[Keys.LastDiagnosticsSentAt] = atMillis } }

    suspend fun setOnboardingCompleted(completed: Boolean) { store.edit { it[Keys.OnboardingCompleted] = completed } }

    suspend fun setNotificationCategory(category: NotificationCategory, on: Boolean) {
        store.edit { p ->
            val current = p[Keys.NotificationsEnabled]?.toSet()
                ?: NotificationPreferences().enabled.map { it.key }.toSet()
            p[Keys.NotificationsEnabled] = if (on) current + category.key else current - category.key
        }
    }

    suspend fun markNotificationPermissionAsked() { store.edit { it[Keys.NotificationPermissionAsked] = true } }

    suspend fun setExperimental(enabled: Boolean) { store.edit { it[Keys.Experimental] = enabled } }
    suspend fun setExperimentalShelfLighting(on: Boolean) { store.edit { it[Keys.ExperimentalShelfLighting] = on } }
    suspend fun setExperimentalFeaturePreviews(on: Boolean) { store.edit { it[Keys.ExperimentalFeaturePreviews] = on } }
    suspend fun setExperimentalFadingBars(on: Boolean) { store.edit { it[Keys.ExperimentalFadingBars] = on } }
    suspend fun setExperimentalThemeShockwave(on: Boolean) { store.edit { it[Keys.ExperimentalThemeShockwave] = on } }

    /** Turns every experimental feature off. Products, designs, orders and other settings stay. */
    suspend fun resetExperimental() {
        store.edit {
            it.remove(Keys.Experimental)
            it.remove(Keys.ExperimentalShelfLighting)
            it.remove(Keys.ExperimentalFeaturePreviews)
            it.remove(Keys.ExperimentalFadingBars)
            it.remove(Keys.ExperimentalThemeShockwave)
        }
    }

    suspend fun setCollectionViewMode(mode: CollectionViewMode) { store.edit { it[Keys.CollectionViewMode] = mode.name } }
    suspend fun setShelfAppearance(appearance: ShelfAppearance) { store.edit { it[Keys.ShelfAppearance] = appearance.name } }
    suspend fun setShelfSlots(slots: Map<Long, Int>) { store.edit { it[Keys.ShelfSlots] = ShelfArrangement.encode(slots) } }

    /** Home's widgets in order (Customise Home); null puts back the standard Home. */
    suspend fun setHomeLayout(layout: List<com.woodimension.app.data.model.HomeWidget>?) {
        store.edit { p ->
            if (layout == null) p.remove(Keys.HomeLayout) else p[Keys.HomeLayout] = com.woodimension.app.data.model.HomeWidget.encode(layout)
        }
    }

    suspend fun setHomeTourPending(pending: Boolean) { store.edit { it[Keys.HomeTourPending] = pending } }

    /** The seasonal banner's time of day (0 to 24); null follows the clock. */
    suspend fun setBannerHour(hour: Float?) {
        store.edit { p -> if (hour == null) p.remove(Keys.BannerHour) else p[Keys.BannerHour] = hour.toString() }
    }

    /** Hides ([dismissed] = true) or shows again an announcement on Home. */
    suspend fun setAnnouncementDismissed(id: String, dismissed: Boolean) {
        store.edit { p ->
            val current = p[Keys.DismissedAnnouncements] ?: emptySet()
            p[Keys.DismissedAnnouncements] = if (dismissed) current + id else current - id
        }
    }

    /** Records that a wood entry was opened and returns how many distinct woods have been explored. */
    suspend fun markWoodExplored(woodId: String): Int {
        var count = 0
        store.edit { p ->
            val updated = (p[Keys.ExploredWoods] ?: emptySet()) + woodId
            p[Keys.ExploredWoods] = updated
            count = updated.size
        }
        return count
    }

    /** Toggles a care guide step and returns the full set of completed steps. */
    suspend fun toggleCareStep(guideId: String, stepIndex: Int): Set<String> {
        var result: Set<String> = emptySet()
        store.edit { p ->
            val key = "$guideId:$stepIndex"
            val current = p[Keys.CareSteps] ?: emptySet()
            result = if (key in current) current - key else current + key
            p[Keys.CareSteps] = result
        }
        return result
    }

    /** Clears learning progress and the shelf arrangement but keeps appearance and accessibility settings. */
    suspend fun clearProgress() {
        store.edit {
            it.remove(Keys.ExploredWoods)
            it.remove(Keys.CareSteps)
            it.remove(Keys.ShelfSlots)
        }
    }

    // ---- Your data (export, restore, delete all) ------------------------------------------------

    /** Every setting, by key, for an export. Values are String, Boolean, Int, Long or Set<String>. */
    suspend fun exportSettings(): Map<String, Any> =
        store.data.first().asMap().mapKeys { it.key.name }.filterKeys { it !in DEVICE_ONLY_KEYS }

    /**
     * Restores settings from an export. Replace: the file's settings replace these (the
     * welcome tour stays done). Add: settings already here win; only missing ones are added.
     * The shelf arrangement is only restored with Replace, because Add gives pieces new ids.
     */
    suspend fun restoreSettings(settings: Map<String, Any>, replace: Boolean) {
        store.edit { p ->
            if (replace) {
                val keep = DEVICE_ONLY_KEYS.mapNotNull { name -> p.asMap().keys.firstOrNull { it.name == name }?.let { it to p[it] } }
                p.clear()
                @Suppress("UNCHECKED_CAST")
                keep.forEach { (key, value) -> if (value != null) p[key as Preferences.Key<Any>] = value }
            }
            val present = p.asMap().keys.map { it.name }.toSet()
            settings.forEach { (name, value) ->
                if (name in DEVICE_ONLY_KEYS || (!replace && (name in present || name == Keys.ShelfSlots.name))) return@forEach
                when (value) {
                    is Boolean -> p[booleanPreferencesKey(name)] = value
                    is Int -> p[intPreferencesKey(name)] = value
                    is Long -> p[longPreferencesKey(name)] = value
                    is Set<*> -> p[stringSetPreferencesKey(name)] = value.map { it.toString() }.toSet()
                    else -> p[stringPreferencesKey(name)] = value.toString()
                }
            }
            p[Keys.OnboardingCompleted] = true
        }
    }

    /** Delete all my data: every setting goes, and the welcome tour shows again as on a new phone. */
    suspend fun clearAll() {
        store.edit {
            it.clear()
            it[Keys.OnboardingCompleted] = false
            it[Keys.PerformanceMode] = PerformanceMode.Default.name
        }
    }

    companion object {
        const val MAX_NAME_LENGTH = 30

        /** Belong to this phone, not to the person's data: never exported or overwritten. */
        private val DEVICE_ONLY_KEYS = setOf("notification_permission_asked", "onboarding_completed", "update_reminded_version")
    }
}
