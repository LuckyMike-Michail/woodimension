package com.woodimension.app.ui.profile

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.content.isDemoBuild
import com.woodimension.app.data.update.AppVersion
import com.woodimension.app.data.update.NoteBlock
import com.woodimension.app.data.update.UpdateChanges
import com.woodimension.app.data.update.UpdateChecker
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.ui.rememberScreenFade
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface UpdateChangesState {
    data object Loading : UpdateChangesState
    data class Loaded(val changes: UpdateChanges) : UpdateChangesState
    data object Failed : UpdateChangesState
}

class UpdateChangesViewModel(application: Application, private val updates: UpdateChecker) : AndroidViewModel(application) {
    val installedVersion: String = runCatching {
        application.packageManager.getPackageInfo(application.packageName, 0).versionName
    }.getOrNull().orEmpty()

    private val _state = MutableStateFlow<UpdateChangesState>(UpdateChangesState.Loading)
    val state: StateFlow<UpdateChangesState> = _state.asStateFlow()

    init { load() }

    /** Fetches the notes of every release newer than the installed version (only when this screen opens). */
    fun load() {
        _state.value = UpdateChangesState.Loading
        viewModelScope.launch {
            _state.value = updates.changesSince(installedVersion, isDemo = isDemoBuild)?.let { UpdateChangesState.Loaded(it) } ?: UpdateChangesState.Failed
        }
    }
}

/**
 * Profile › Updates › What's new in the new version: what changed since the version you have,
 * for every version you'd skip, newest first. The notes come from the releases on GitHub, shown
 * here instead of sending you to the website.
 */
@Composable
fun UpdateChangesScreen(
    onBack: () -> Unit,
    viewModel: UpdateChangesViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("What's new in the update", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding), contentAlignment = Alignment.TopCenter) {
            when (val s = state) {
                UpdateChangesState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { WoodLoadingIndicator() }
                UpdateChangesState.Failed -> Column(
                    Modifier.fillMaxSize().padding(padding.calculateTopPadding()).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Couldn't load what's new", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Check your internet connection and try again.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                    )
                    ExpressiveButton(text = "Try again", onClick = viewModel::load)
                }
                is UpdateChangesState.Loaded -> {
                    val changes = s.changes
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Text(
                                if (changes.releases.isEmpty()) "There's nothing newer than the version you have (${AppVersion.clean(viewModel.installedVersion)})."
                                else "Everything new since the version you have (${AppVersion.clean(viewModel.installedVersion)}), newest first.",
                                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(changes.releases, key = { it.version }) { release ->
                            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Version ${release.version}", style = MaterialTheme.typography.headlineSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, modifier = Modifier.semantics { heading() })
                                    Text(
                                        listOf(release.title.takeIf { !it.equals("Woodimension ${release.version}", ignoreCase = true) }, release.publishedOn.takeIf { it.isNotBlank() })
                                            .filterNotNull().joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    release.blocks.forEach { block ->
                                        when (block) {
                                            is NoteBlock.Heading -> Text(block.text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp).semantics { heading() })
                                            is NoteBlock.Paragraph -> Text(block.text, style = MaterialTheme.typography.bodyMedium)
                                            is NoteBlock.Bullet -> Text("•  ${block.text}", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                        if (changes.releases.isNotEmpty()) {
                            item {
                                ExpressiveButton(
                                    text = "Update now",
                                    onClick = { context.openLink(changes.apkUrl ?: changes.pageUrl) },
                                    large = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
