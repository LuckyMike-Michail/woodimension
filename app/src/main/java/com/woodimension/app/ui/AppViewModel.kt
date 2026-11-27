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

/** App-wide state: appearance preferences and achievement unlock events. */
class AppViewModel(
    preferences: UserPreferencesRepository,
    achievements: AchievementRepository,
) : ViewModel() {
    /** Null until preferences have loaded once (avoids a flash of the wrong theme). */
    val preferences: StateFlow<UserPreferences?> =
        preferences.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val unlockEvents: Flow<AchievementDefinition> = achievements.unlockEvents
}
