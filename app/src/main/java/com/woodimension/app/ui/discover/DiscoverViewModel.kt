package com.woodimension.app.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.Announcement
import com.woodimension.app.data.model.CareGuide
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.LabsProject
import com.woodimension.app.data.model.WoodLibraryEntry
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.AchievementRepository
import com.woodimension.app.data.repository.CatalogRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DiscoverUiState(
    val woods: List<WoodLibraryEntry> = emptyList(),
    val exploredWoods: Set<String> = emptySet(),
    val labs: List<LabsProject> = emptyList(),
    val products: List<CatalogProduct> = emptyList(),
    val guides: List<CareGuide> = emptyList(),
    val completedSteps: Set<String> = emptySet(),
) {
    fun completedCount(guide: CareGuide): Int = guide.steps.indices.count { "${guide.id}:$it" in completedSteps }
    fun isStepDone(guide: CareGuide, index: Int): Boolean = "${guide.id}:$index" in completedSteps
}

class DiscoverViewModel(
    private val catalog: CatalogRepository,
    private val preferences: UserPreferencesRepository,
    private val achievements: AchievementRepository,
) : ViewModel() {

    private val staticContent = DiscoverUiState(
        woods = catalog.woodLibrary(),
        labs = catalog.labs(),
        products = catalog.products(),
        guides = catalog.careGuides(),
    )

    val uiState: StateFlow<DiscoverUiState> = preferences.preferences
        .map { prefs -> staticContent.copy(exploredWoods = prefs.exploredWoods, completedSteps = prefs.completedCareSteps) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), staticContent)

    fun wood(id: String): WoodLibraryEntry? = catalog.wood(id)
    fun guide(id: String): CareGuide? = catalog.careGuide(id)

    fun onWoodViewed(id: String) {
        viewModelScope.launch {
            val explored = preferences.markWoodExplored(id)
            achievements.setProgress(AchievementId.WoodExplorer, explored)
        }
    }

    fun toggleStep(guideId: String, index: Int) {
        viewModelScope.launch {
            val steps = preferences.toggleCareStep(guideId, index)
            val guide = catalog.careGuide(guideId) ?: return@launch
            if (guide.steps.indices.all { "$guideId:$it" in steps }) {
                achievements.unlock(AchievementId.WoodGuardian)
            }
        }
    }
}

data class LabsUiState(
    val labs: List<LabsProject> = emptyList(),
    /** Every workshop announcement, so dismissed ones can still be read here. */
    val announcements: List<Announcement> = emptyList(),
    val dismissed: Set<String> = emptySet(),
)

/** Woodimension Labs: experiments, plus the workshop news archive (including dismissed news). */
class LabsViewModel(
    catalog: CatalogRepository,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {
    private val staticContent = LabsUiState(labs = catalog.labs(), announcements = catalog.announcements())

    val uiState: StateFlow<LabsUiState> = preferences.preferences
        .map { staticContent.copy(dismissed = it.dismissedAnnouncements) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), staticContent)

    /** Shows a dismissed announcement on Home again. */
    fun showOnHome(id: String) {
        viewModelScope.launch { preferences.setAnnouncementDismissed(id, dismissed = false) }
    }
}
