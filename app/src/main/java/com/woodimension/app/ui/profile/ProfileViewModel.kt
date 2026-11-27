package com.woodimension.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.model.AchievementState
import com.woodimension.app.data.model.ColorTheme
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.LandscapeNavPosition
import com.woodimension.app.data.model.NavBarStyle
import com.woodimension.app.data.model.PerformanceMode
import com.woodimension.app.data.model.TextScale
import com.woodimension.app.data.model.ThemeMode
import com.woodimension.app.data.model.UserPreferences
import com.woodimension.app.data.preferences.StudioDraftStore
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.AchievementRepository
import com.woodimension.app.data.repository.CollectionRepository
import com.woodimension.app.data.repository.DesignRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CollectionStats(
    val products: Int = 0,
    val categories: Int = 0,
    val favourites: Int = 0,
    val shelved: Int = 0,
)

data class ProfileUiState(
    val preferences: UserPreferences = UserPreferences(),
    val stats: CollectionStats = CollectionStats(),
    val achievements: List<AchievementState> = emptyList(),
    val designs: List<Design> = emptyList(),
)

class ProfileViewModel(
    private val preferences: UserPreferencesRepository,
    private val collection: CollectionRepository,
    private val designs: DesignRepository,
    private val achievements: AchievementRepository,
    private val studioDrafts: StudioDraftStore,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = combine(
        preferences.preferences,
        collection.products,
        designs.designs,
        achievements.achievements,
    ) { prefs, products, savedDesigns, achievementStates ->
        ProfileUiState(
            preferences = prefs,
            stats = CollectionStats(
                products = products.size,
                categories = products.map { it.category }.distinct().size,
                favourites = products.count { it.isFavourite },
                shelved = products.count { it.shelf != null },
            ),
            achievements = achievementStates,
            designs = savedDesigns,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun setDisplayName(name: String) = runAsync { preferences.setDisplayName(name) }
    fun setThemeMode(mode: ThemeMode) = runAsync { preferences.setThemeMode(mode) }
    fun setColorTheme(theme: ColorTheme) = runAsync { preferences.setColorTheme(theme) }
    fun setCustomColors(main: Int, accent: Int) = runAsync { preferences.setCustomColors(main, accent) }
    fun setReducedMotion(enabled: Boolean) = runAsync { preferences.setReducedMotion(enabled) }
    fun setHaptics(enabled: Boolean) = runAsync { preferences.setHapticsEnabled(enabled) }
    fun setTextScale(scale: TextScale) = runAsync { preferences.setTextScale(scale) }
    fun setHighContrast(enabled: Boolean) = runAsync { preferences.setHighContrast(enabled) }
    fun setNavBarStyle(style: NavBarStyle) = runAsync { preferences.setNavBarStyle(style) }
    fun setPerformanceMode(mode: PerformanceMode) = runAsync { preferences.setPerformanceMode(mode) }
    fun setOledBlack(enabled: Boolean) = runAsync { preferences.setOledBlack(enabled) }
    fun setNavLabels(enabled: Boolean) = runAsync { preferences.setNavLabels(enabled) }
    fun setButtonBorders(enabled: Boolean) = runAsync { preferences.setButtonBorders(enabled) }
    fun setHighlightLevel(level: Int) = runAsync { preferences.setHighlightLevel(level) }
    fun setButtonBorderLevel(level: Int) = runAsync { preferences.setButtonBorderLevel(level) }
    fun setLandscapeNavPosition(position: LandscapeNavPosition) = runAsync { preferences.setLandscapeNavPosition(position) }
    fun deleteDesign(id: Long) = runAsync { designs.delete(id) }
    fun renameDesign(id: Long, name: String) = runAsync { designs.rename(id, name) }
    fun duplicateDesign(id: Long) = runAsync { designs.duplicate(id) }

    /** Clears the collection, designs, achievements and learning progress. Settings are kept. */
    fun resetDemoData() = runAsync {
        collection.clear()
        designs.clear()
        studioDrafts.clear()
        achievements.reset()
        preferences.clearProgress()
    }

    private fun runAsync(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
