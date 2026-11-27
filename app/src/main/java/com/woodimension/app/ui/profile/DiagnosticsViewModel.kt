package com.woodimension.app.ui.profile

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.diagnostics.DeviceSnapshot
import com.woodimension.app.data.diagnostics.DiagnosticsConfig
import com.woodimension.app.data.diagnostics.DiagnosticsReport
import com.woodimension.app.data.diagnostics.UsageCounts
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.AchievementRepository
import com.woodimension.app.data.repository.CollectionRepository
import com.woodimension.app.data.repository.DesignRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

data class DiagnosticsUiState(
    val note: String = "",
    val subject: String = "",
    val body: String = "",
    /** False until a developer address is set in DiagnosticsConfig. */
    val isConfigured: Boolean = DiagnosticsConfig.EMAIL_ADDRESS.isNotBlank(),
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

    private val usage = combine(collection.products, designs.designs, achievements.achievements) { p, d, a ->
        UsageCounts(products = p.size, designs = d.size, badgesUnlocked = a.count { it.isUnlocked }, badgesTotal = a.size)
    }

    val uiState: StateFlow<DiagnosticsUiState> = combine(preferences.preferences, usage, note) { prefs, counts, text ->
        DiagnosticsUiState(
            note = text,
            subject = DiagnosticsReport.subject(device, reportId),
            body = DiagnosticsReport.body(reportId, createdAt, device, prefs, counts, text),
            lastSentAt = prefs.lastDiagnosticsSentAt,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiagnosticsUiState())

    fun setNote(text: String) {
        note.value = text.take(DiagnosticsConfig.MAX_NOTE_LENGTH)
    }

    /** Called once the email app has opened with the report. */
    fun markSent() {
        viewModelScope.launch { preferences.markDiagnosticsSent(System.currentTimeMillis()) }
    }
}
