package com.woodimension.app.ui.profile

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.data.diagnostics.DeviceSnapshot
import com.woodimension.app.data.diagnostics.DiagnosticsConfig
import com.woodimension.app.data.diagnostics.DiagnosticsOptions
import com.woodimension.app.data.diagnostics.DiagnosticsReport
import com.woodimension.app.data.diagnostics.UsageCounts
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.AchievementRepository
import com.woodimension.app.data.repository.CollectionRepository
import com.woodimension.app.data.repository.DesignRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

/** The saved error log and crash, read from the device. */
private data class SavedLogs(val errors: List<String> = emptyList(), val crash: String? = null)

data class DiagnosticsUiState(
    val note: String = "",
    val subject: String = "",
    val body: String = "",
    val options: DiagnosticsOptions = DiagnosticsOptions(),
    val errorCount: Int = 0,
    val hasCrash: Boolean = false,
    /** False until the official address is set in DiagnosticsConfig: reports can't be sent. */
    val isConfigured: Boolean = DiagnosticsConfig.isEmailConfigured,
    val lastSentAt: Long = 0L,
)

class DiagnosticsViewModel(
    application: Application,
    private val preferences: UserPreferencesRepository,
    collection: CollectionRepository,
    designs: DesignRepository,
    achievements: AchievementRepository,
) : ViewModel() {

    private val device = DeviceSnapshot.capture(application)
    private val reportId = DiagnosticsReport.newReportId()
    private val createdAt = Instant.now()
    private val note = MutableStateFlow("")
    private val options = MutableStateFlow(DiagnosticsOptions())
    private val logs = MutableStateFlow(SavedLogs())

    private val usage = combine(collection.products, designs.designs, achievements.achievements) { p, d, a ->
        UsageCounts(products = p.size, designs = d.size, badgesUnlocked = a.count { it.isUnlocked }, badgesTotal = a.size)
    }

    val uiState: StateFlow<DiagnosticsUiState> = combine(preferences.preferences, usage, note, options, logs) { prefs, counts, text, chosen, saved ->
        DiagnosticsUiState(
            note = text,
            subject = DiagnosticsReport.subject(device, reportId, chosen),
            body = DiagnosticsReport.body(reportId, createdAt, device, prefs, counts, text, chosen, saved.errors, saved.crash),
            options = chosen,
            errorCount = saved.errors.size,
            hasCrash = saved.crash != null,
            lastSentAt = prefs.lastDiagnosticsSentAt,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiagnosticsUiState())

    init {
        reloadLogs()
    }

    fun setNote(text: String) {
        note.value = text.take(DiagnosticsConfig.MAX_NOTE_LENGTH)
    }

    fun setOptions(transform: (DiagnosticsOptions) -> DiagnosticsOptions) = options.update(transform)

    /** Deletes the saved error log and crash from this device. */
    fun clearLogs() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { AppErrorLog.clear() }
            reloadLogs()
        }
    }

    private fun reloadLogs() {
        viewModelScope.launch {
            logs.value = withContext(Dispatchers.IO) { SavedLogs(AppErrorLog.errors(), AppErrorLog.lastCrash()) }
        }
    }

    /** Called once the email app has opened with the report. */
    fun markSent() {
        viewModelScope.launch { preferences.markDiagnosticsSent(System.currentTimeMillis()) }
    }
}
