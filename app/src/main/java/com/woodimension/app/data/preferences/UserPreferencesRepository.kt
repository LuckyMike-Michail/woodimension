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
import com.woodimension.app.data.model.DEFAULT_CUSTOM_ACCENT
import com.woodimension.app.data.model.DEFAULT_CUSTOM_MAIN
import com.woodimension.app.data.model.LandscapeNavPosition
import com.woodimension.app.data.model.NavBarStyle
import com.woodimension.app.data.model.PerformanceMode
import com.woodimension.app.data.model.TextScale
import com.woodimension.app.data.model.ThemeMode
import com.woodimension.app.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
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
        val OledBlack = booleanPreferencesKey("oled_black")
        val ButtonBorders = booleanPreferencesKey("button_borders")
        val HighlightLevel = intPreferencesKey("highlight_level")
        val ButtonBorderLevel = intPreferencesKey("button_border_level")
        val LandscapeNavPosition = stringPreferencesKey("landscape_nav_position")
        val NavLabels = booleanPreferencesKey("nav_labels")
        val LastDiagnosticsSentAt = longPreferencesKey("last_diagnostics_sent_at")
        val ExploredWoods = stringSetPreferencesKey("explored_woods")
        val CareSteps = stringSetPreferencesKey("care_steps")
        val DismissedAnnouncements = stringSetPreferencesKey("dismissed_announcements")
        val OnboardingCompleted = booleanPreferencesKey("onboarding_completed")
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
                performanceMode = p[Keys.PerformanceMode]?.let { name -> PerformanceMode.entries.firstOrNull { it.name == name } }
                    ?: PerformanceMode.HighQuality,
                oledBlack = p[Keys.OledBlack] ?: false,
                navLabels = p[Keys.NavLabels] ?: true,
                buttonBorders = p[Keys.ButtonBorders] ?: false,
                highlightLevel = (p[Keys.HighlightLevel] ?: 2).coerceIn(0, MAX_HIGHLIGHT_LEVEL),
                buttonBorderLevel = (p[Keys.ButtonBorderLevel] ?: 1).coerceIn(0, MAX_BORDER_LEVEL),
                landscapeNavPosition = p[Keys.LandscapeNavPosition]
                    ?.let { name -> LandscapeNavPosition.entries.firstOrNull { it.name == name } }
                    ?: LandscapeNavPosition.Bottom,
                lastDiagnosticsSentAt = p[Keys.LastDiagnosticsSentAt] ?: 0L,
                exploredWoods = p[Keys.ExploredWoods] ?: emptySet(),
                completedCareSteps = p[Keys.CareSteps] ?: emptySet(),
                dismissedAnnouncements = p[Keys.DismissedAnnouncements] ?: emptySet(),
                onboardingCompleted = p[Keys.OnboardingCompleted],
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
    suspend fun setPerformanceMode(mode: PerformanceMode) { store.edit { it[Keys.PerformanceMode] = mode.name } }
    suspend fun setOledBlack(enabled: Boolean) { store.edit { it[Keys.OledBlack] = enabled } }
    suspend fun setNavLabels(enabled: Boolean) { store.edit { it[Keys.NavLabels] = enabled } }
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
    suspend fun markDiagnosticsSent(atMillis: Long) { store.edit { it[Keys.LastDiagnosticsSentAt] = atMillis } }

    suspend fun setOnboardingCompleted(completed: Boolean) { store.edit { it[Keys.OnboardingCompleted] = completed } }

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

    /** Clears learning progress but keeps appearance and accessibility settings. */
    suspend fun clearProgress() {
        store.edit {
            it.remove(Keys.ExploredWoods)
            it.remove(Keys.CareSteps)
        }
    }

    companion object {
        const val MAX_NAME_LENGTH = 30
    }
}
