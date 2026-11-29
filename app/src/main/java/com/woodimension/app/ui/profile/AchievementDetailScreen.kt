package com.woodimension.app.ui.profile

import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.AchievementState
import com.woodimension.app.data.repository.AchievementRepository
import com.woodimension.app.designsystem.component.AchievementBadge
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.EmptyState
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.navigation.Routes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Loaded = false until the badge list arrives; then [achievement] is null if the key is unknown. */
data class AchievementDetailUiState(val loaded: Boolean = false, val achievement: AchievementState? = null)

class AchievementDetailViewModel(savedStateHandle: SavedStateHandle, achievements: AchievementRepository) : ViewModel() {
    private val key: String = checkNotNull(savedStateHandle.get<String>(Routes.ARG_ACHIEVEMENT))
    val uiState: StateFlow<AchievementDetailUiState> = achievements.achievements
        .map { list -> AchievementDetailUiState(true, list.firstOrNull { it.definition.id.key == key }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AchievementDetailUiState())
}

private val unlockedFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)

/** One badge in full: what it celebrates, how to earn it, progress and when it was unlocked. */
@Composable
fun AchievementDetailScreen(
    onBack: () -> Unit,
    viewModel: AchievementDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Badge", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        val a = state.achievement
        when {
            !state.loaded -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { WoodLoadingIndicator() }
            a == null -> EmptyState(Icons.Rounded.EmojiEvents, "Badge not found", "This badge isn't in this version.", Modifier.padding(padding))
            else -> Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        // Starts below the bar, but scrolls up under it.
                        .padding(top = padding.calculateTopPadding())
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Spacer(Modifier.height(8.dp))
                    // Unlocked badges arrive with their morphing entrance; locked ones show progress.
                    AchievementBadge(a.definition, unlocked = a.isUnlocked, progress = a.fraction, size = 160.dp, animateEntrance = a.isUnlocked)
                    Text(a.definition.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                    Tag(a.definition.category.label)
                    Text(a.definition.description, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (a.isUnlocked) {
                                Text("Unlocked", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                a.unlockedAt?.let {
                                    Text(it.atZone(ZoneId.systemDefault()).toLocalDate().format(unlockedFormat), style = MaterialTheme.typography.bodyMedium)
                                }
                            } else {
                                Text("How to earn it", style = MaterialTheme.typography.titleMedium)
                                Text(a.definition.hint, style = MaterialTheme.typography.bodyMedium)
                                if (a.definition.target > 1) {
                                    LinearProgressIndicator(progress = { a.fraction }, modifier = Modifier.fillMaxWidth())
                                    Text("${a.progress} of ${a.definition.target}", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                    if (a.definition.awardedByWoodimension && !a.isUnlocked) {
                        DemoNotice("Only Woodimension can award this badge, once accounts and beta programmes are online. The app never unlocks it by itself.")
                    }
                    Text(
                        "Badges celebrate real pieces and real creativity. There are no streaks, timers, random rewards or purchases.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
