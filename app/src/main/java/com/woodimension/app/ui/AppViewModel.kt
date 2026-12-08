package com.woodimension.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.model.AchievementDefinition
import com.woodimension.app.data.model.UserPreferences
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.AchievementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** App-wide state: appearance preferences and achievement unlock events. */
class AppViewModel(
    private val repository: UserPreferencesRepository,
    achievements: AchievementRepository,
) : ViewModel() {
    /** Null until preferences have loaded once (avoids a flash of the wrong theme). */
    val preferences: StateFlow<UserPreferences?> =
        repository.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val unlockEvents: Flow<AchievementDefinition> = achievements.unlockEvents

    /** The introduction was finished or skipped (or isn't needed): don't show it automatically again. */
    fun completeOnboarding(offerTour: Boolean = false) {
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
            // Someone who has just been through the welcome tour is offered the guided tour of Home.
            if (offerTour) repository.setHomeTourPending(true)
        }
    }

    /** Balanced for new users, Quality kept for anyone updating (see settlePerformanceMode). */
    fun settlePerformanceMode(isFreshInstall: Boolean) {
        viewModelScope.launch { repository.settlePerformanceMode(isFreshInstall) }
    }

    companion object {
        /**
         * Whether to show the introduction automatically. Only on the first launch of a fresh
         * install: someone updating from an earlier version already knows the app, so for them
         * it's recorded as done (it can still be replayed from Profile).
         */
        fun shouldShowIntroduction(completed: Boolean?, isFreshInstall: Boolean): Boolean =
            completed != true && (completed == false || isFreshInstall)
    }
}
