package com.woodimension.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.model.AchievementState
import com.woodimension.app.data.model.Announcement
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.AchievementRepository
import com.woodimension.app.data.repository.CatalogRepository
import com.woodimension.app.data.repository.CollectionRepository
import com.woodimension.app.data.repository.DesignRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val displayName: String = "",
    val registeredCount: Int = 0,
    val recentProducts: List<RegisteredProduct> = emptyList(),
    val recentAchievements: List<AchievementState> = emptyList(),
    val unlockedCount: Int = 0,
    val totalAchievements: Int = 0,
    val designCount: Int = 0,
    val featuredProducts: List<CatalogProduct> = emptyList(),
    val featuredAnnouncement: Announcement? = null,
    val announcements: List<Announcement> = emptyList(),
)

class HomeViewModel(
    collection: CollectionRepository,
    achievements: AchievementRepository,
    designs: DesignRepository,
    catalog: CatalogRepository,
    preferences: UserPreferencesRepository,
) : ViewModel() {

    private val staticContent = HomeUiState(
        featuredProducts = catalog.featuredProducts(),
        featuredAnnouncement = catalog.announcements().firstOrNull { it.featured },
        announcements = catalog.announcements().filterNot { it.featured },
    )

    val uiState: StateFlow<HomeUiState> = combine(
        collection.products,
        achievements.achievements,
        designs.designs,
        preferences.preferences,
    ) { products, achievementStates, savedDesigns, prefs ->
        val unlocked = achievementStates.filter { it.isUnlocked }
        staticContent.copy(
            displayName = prefs.displayName,
            registeredCount = products.size,
            recentProducts = products.take(8),
            recentAchievements = unlocked.sortedByDescending { it.unlockedAt }.take(4),
            unlockedCount = unlocked.size,
            totalAchievements = achievementStates.size,
            designCount = savedDesigns.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), staticContent)
}
