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
import kotlinx.coroutines.launch

data class HomeUiState(
    val displayName: String = "",
    val registeredCount: Int = 0,
    val recentProducts: List<RegisteredProduct> = emptyList(),
    val recentAchievements: List<AchievementState> = emptyList(),
    val unlockedCount: Int = 0,
    val totalAchievements: Int = 0,
    val designCount: Int = 0,
    val featuredProducts: List<CatalogProduct> = emptyList(),
    /** Announcements still showing on Home (featured first). Dismissed ones are left out. */
    val announcements: List<Announcement> = emptyList(),
    /** How many announcements were dismissed (they're kept in Woodimension Labs). */
    val dismissedCount: Int = 0,
    /** The service status note was closed. */
    val serviceNoticeDismissed: Boolean = false,
)

/** Stored with the dismissed announcements, but not an announcement (never listed in Labs). */
private const val ServiceNoticeId = "service-status-note"

class HomeViewModel(
    collection: CollectionRepository,
    achievements: AchievementRepository,
    designs: DesignRepository,
    catalog: CatalogRepository,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    private val allAnnouncements = catalog.announcements().sortedByDescending { it.featured }

    private val staticContent = HomeUiState(featuredProducts = catalog.featuredProducts())

    val uiState: StateFlow<HomeUiState> = combine(
        collection.products,
        achievements.achievements,
        designs.designs,
        preferences.preferences,
    ) { products, achievementStates, savedDesigns, prefs ->
        val unlocked = achievementStates.filter { it.isUnlocked }
        val dismissed = prefs.dismissedAnnouncements
        staticContent.copy(
            displayName = prefs.displayName,
            registeredCount = products.size,
            recentProducts = products.take(8),
            recentAchievements = unlocked.sortedByDescending { it.unlockedAt }.take(4),
            unlockedCount = unlocked.size,
            totalAchievements = achievementStates.size,
            designCount = savedDesigns.size,
            announcements = allAnnouncements.filterNot { it.id in dismissed },
            dismissedCount = allAnnouncements.count { it.id in dismissed },
            serviceNoticeDismissed = ServiceNoticeId in dismissed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), staticContent)

    /** Hides an announcement from Home. It stays readable in Woodimension Labs. */
    fun dismiss(id: String) {
        viewModelScope.launch { preferences.setAnnouncementDismissed(id, dismissed = true) }
    }

    fun dismissServiceNotice() {
        viewModelScope.launch { preferences.setAnnouncementDismissed(ServiceNoticeId, dismissed = true) }
    }

    /** Brings back a just-dismissed announcement ("Undo"). */
    fun restore(id: String) {
        viewModelScope.launch { preferences.setAnnouncementDismissed(id, dismissed = false) }
    }
}
