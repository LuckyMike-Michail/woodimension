package com.woodimension.app.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.content.isDemoBuild
import com.woodimension.app.data.update.ReleaseInfo
import com.woodimension.app.data.update.UpdateCheckResult
import com.woodimension.app.data.update.UpdateChecker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the Updates screen is showing. */
sealed interface UpdateStatus {
    data object Checking : UpdateStatus
    data class UpToDate(val latest: ReleaseInfo) : UpdateStatus
    data class Available(val latest: ReleaseInfo) : UpdateStatus
    data class Failed(val message: String) : UpdateStatus
}

data class UpdaterUiState(
    /** The installed version, e.g. "0.1.5" (or "0.1.5-demo"). */
    val installed: String = "",
    val status: UpdateStatus = UpdateStatus.Checking,
)

class UpdaterViewModel(
    application: Application,
    private val updates: UpdateChecker,
    private val reminders: com.woodimension.app.data.update.UpdateReminders? = null,
    preferences: com.woodimension.app.data.preferences.UserPreferencesRepository? = null,
) : AndroidViewModel(application) {

    /** Update reminders choice (Off, 1 day, 1 week). */
    val reminder: StateFlow<com.woodimension.app.data.update.UpdateReminder> =
        (preferences?.preferences?.map { it.updateReminder } ?: kotlinx.coroutines.flow.flowOf(com.woodimension.app.data.update.UpdateReminder.Off))
            .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000), com.woodimension.app.data.update.UpdateReminder.Off)

    fun chooseReminder(choice: com.woodimension.app.data.update.UpdateReminder) {
        viewModelScope.launch { reminders?.choose(choice) }
    }

    /** Demo builds: a sample reminder straight away. Returns through [sampleShown]. */
    private val _sampleShown = MutableStateFlow<Boolean?>(null)
    val sampleShown: StateFlow<Boolean?> = _sampleShown.asStateFlow()
    fun sendSampleReminder() {
        viewModelScope.launch { _sampleShown.value = reminders?.sampleNow() ?: false }
    }

    private val installedVersion: String = runCatching {
        application.packageManager.getPackageInfo(application.packageName, 0).versionName
    }.getOrNull().orEmpty()

    private val _state = MutableStateFlow(UpdaterUiState(installed = installedVersion))
    val state: StateFlow<UpdaterUiState> = _state.asStateFlow()

    private var checking: Job? = null

    init {
        // Opening Updates checks straight away, so the latest version is shown.
        check()
    }

    /** Asks GitHub for the latest release. Ignored while a check is already running. */
    fun check() {
        if (checking?.isActive == true) return
        checking = viewModelScope.launch {
            _state.update { it.copy(status = UpdateStatus.Checking) }
            // A short minimum, so a very quick answer still reads as "checked" rather than a flicker.
            val started = System.currentTimeMillis()
            val result = updates.check(installedVersion, isDemo = isDemoBuild)
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < MIN_CHECK_MILLIS) delay(MIN_CHECK_MILLIS - elapsed)
            _state.update {
                it.copy(
                    status = when (result) {
                        is UpdateCheckResult.UpToDate -> UpdateStatus.UpToDate(result.latest)
                        is UpdateCheckResult.Available -> UpdateStatus.Available(result.latest)
                        is UpdateCheckResult.Failed -> UpdateStatus.Failed(result.message)
                    },
                )
            }
        }
    }

    private companion object {
        const val MIN_CHECK_MILLIS = 900L
    }
}
