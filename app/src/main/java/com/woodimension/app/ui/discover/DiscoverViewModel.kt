package com.woodimension.app.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.Announcement
import com.woodimension.app.data.model.Poll
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.remote.failureMessage
import com.woodimension.app.data.repository.PollRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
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
    private val onLearningProgress: suspend () -> Unit = {},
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
            // Wood Care Expert needs every guide finished.
            onLearningProgress()
        }
    }
}

/** Community polls as shown in Labs. */
sealed interface PollsState {
    data object Loading : PollsState
    data class Ready(val polls: List<Poll>) : PollsState
    data class Unavailable(val message: String) : PollsState
    data class Error(val message: String) : PollsState
}

data class LabsUiState(
    val labs: List<LabsProject> = emptyList(),
    /** Every workshop announcement, so dismissed ones can still be read here. */
    val announcements: List<Announcement> = emptyList(),
    val dismissed: Set<String> = emptySet(),
    val polls: PollsState = PollsState.Loading,
    val votingSample: Boolean = false,
    /** A vote being sent (poll id), and the last vote problem to show. */
    val sendingVote: String? = null,
    val voteMessage: String? = null,
    val featurePreviews: Boolean = false,
)

/** Woodimension Labs: experiments, community polls, feature previews and the news archive. */
class LabsViewModel(
    catalog: CatalogRepository,
    private val preferences: UserPreferencesRepository,
    private val pollRepository: PollRepository,
) : ViewModel() {
    private val staticContent = LabsUiState(
        labs = catalog.labs(), announcements = catalog.announcements(),
        votingSample = pollRepository.availability == ServiceAvailability.Sample,
    )
    private val polls = MutableStateFlow<PollsState>(PollsState.Loading)
    private val voting = MutableStateFlow<Pair<String?, String?>>(null to null)

    val uiState: StateFlow<LabsUiState> = combine(preferences.preferences, polls, voting, catalog.announcementFlow, catalog.labsFlow) { prefs, p, (sending, message), news, labs ->
        staticContent.copy(
            announcements = news, labs = labs,
            dismissed = prefs.dismissedAnnouncements, polls = p, sendingVote = sending, voteMessage = message,
            featurePreviews = prefs.experimental.featurePreviewsOn,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), staticContent)

    init {
        loadPolls()
        // News posted since the app started.
        viewModelScope.launch { catalog.refreshNews() }
    }

    fun loadPolls() {
        val availability = pollRepository.availability
        if (availability is ServiceAvailability.NotConfigured) {
            polls.value = PollsState.Unavailable(availability.reason)
            return
        }
        polls.value = PollsState.Loading
        viewModelScope.launch {
            polls.value = when (val result = pollRepository.polls()) {
                is RemoteResult.Success -> PollsState.Ready(result.value)
                else -> PollsState.Error(result.failureMessage())
            }
        }
    }

    /** Sends a vote. The voting service allows one per customer and says if it's refused. */
    fun vote(pollId: String, optionId: String) {
        if (voting.value.first != null) return
        voting.value = pollId to null
        viewModelScope.launch {
            val result = pollRepository.vote(pollId, optionId)
            val current = polls.value
            if (result is RemoteResult.Success && current is PollsState.Ready) {
                polls.value = PollsState.Ready(current.polls.map { if (it.id == pollId) result.value else it })
                voting.value = null to null
            } else {
                voting.value = null to result.failureMessage()
            }
        }
    }

    /** Shows a dismissed announcement on Home again. */
    fun showOnHome(id: String) {
        viewModelScope.launch { preferences.setAnnouncementDismissed(id, dismissed = false) }
    }
}
