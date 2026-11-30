package com.woodimension.app.ui.profile

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.backup.BackupContents
import com.woodimension.app.data.backup.BackupFormat
import com.woodimension.app.data.backup.BackupManager
import com.woodimension.app.data.backup.BackupRead
import com.woodimension.app.data.backup.BackupSummary
import com.woodimension.app.data.backup.RestoreMode
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.repository.DesignRepository
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.studio.DesignPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.text.DateFormat
import java.time.LocalDate
import java.util.Date

/** What the Your data screen is doing right now. */
sealed interface DataTask {
    data object Idle : DataTask
    /** Drawing each design's preview for the export, one at a time. */
    data class Capturing(val uri: Uri, val contents: BackupContents, val designs: List<Design>, val done: Map<String, ByteArray>) : DataTask
    data object Working : DataTask
    data class Checked(val contents: BackupContents, val summary: BackupSummary) : DataTask
    data class Message(val title: String, val text: String) : DataTask
}

class YourDataViewModel(private val backup: BackupManager, private val designs: DesignRepository) : ViewModel() {
    private val _task = MutableStateFlow<DataTask>(DataTask.Idle)
    val task: StateFlow<DataTask> = _task.asStateFlow()

    fun startExport(uri: Uri, includeCodes: Boolean) {
        _task.value = DataTask.Working
        viewModelScope.launch {
            runCatching {
                val contents = backup.snapshot(includeCodes)
                _task.value = DataTask.Capturing(uri, contents, designs.designs.first(), emptyMap())
            }.onFailure { _task.value = DataTask.Message("Export failed", "Nothing was saved. Please try again.") }
        }
    }

    fun previewCaptured(reference: String, png: ByteArray?) = _task.update { t ->
        if (t is DataTask.Capturing) t.copy(done = t.done + (reference to (png ?: ByteArray(0)))) else t
    }

    fun finishExport(capturing: DataTask.Capturing) {
        _task.value = DataTask.Working
        viewModelScope.launch {
            runCatching { backup.export(capturing.uri, capturing.contents, capturing.done.filterValues { it.isNotEmpty() }) }
                .onSuccess {
                    val s = BackupFormat.summary(capturing.contents)
                    _task.value = DataTask.Message(
                        "Your data is saved",
                        "${s.designs} designs, ${s.pieces} pieces and ${s.orders} orders are in the file." +
                            if (capturing.contents.includesCodes) " It includes your private registration codes, so keep it somewhere safe." else "",
                    )
                }
                .onFailure { _task.value = DataTask.Message("Export failed", "The file couldn't be written. Nothing on your phone changed.") }
        }
    }

    fun check(uri: Uri) {
        _task.value = DataTask.Working
        viewModelScope.launch {
            _task.value = when (val read = backup.read(uri)) {
                is BackupRead.Ok -> DataTask.Checked(read.contents, BackupFormat.summary(read.contents))
                is BackupRead.Failed -> DataTask.Message("Can't restore this file", read.problem.message)
            }
        }
    }

    fun restore(contents: BackupContents, mode: RestoreMode) {
        _task.value = DataTask.Working
        viewModelScope.launch {
            runCatching { backup.restore(contents, mode) }
                .onSuccess { skipped ->
                    _task.value = DataTask.Message(
                        "Restored",
                        if (mode == RestoreMode.Replace) "Everything from the file is back."
                        else "Added what was new." + if (skipped > 0) " $skipped items were already here and were left as they are." else "",
                    )
                }
                .onFailure { _task.value = DataTask.Message("Restore failed", "Nothing was changed: the file couldn't be restored.") }
        }
    }

    fun deleteAll() {
        _task.value = DataTask.Working
        viewModelScope.launch { runCatching { backup.deleteAll() }; _task.value = DataTask.Idle }
    }

    fun dismiss() { _task.value = DataTask.Idle }
}

/** Profile › Settings › Your data: export, restore and delete everything the app stores. */
@Composable
fun YourDataScreen(onBack: () -> Unit, viewModel: YourDataViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val task by viewModel.task.collectAsStateWithLifecycle()
    var includeCodes by rememberSaveable { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Pair<BackupContents, RestoreMode>?>(null) }
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) viewModel.startExport(uri, includeCodes)
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) viewModel.check(uri) }
    val exportName = "woodimension-data-${LocalDate.now()}.zip"
    val fade = rememberScreenFade()

    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Your data", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().fadingContent(fade),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp),
        ) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    DemoNotice("Everything Woodimension stores stays on this phone. Android's own backup doesn't copy it, so an export is the only way to move it to a new phone.")
                }
            }
            item { SettingsSectionHeader("Export") }
            item {
                SettingsGroup {
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.Key, tone = IconTone.Peach, title = "Include private registration codes",
                            subtitle = if (includeCodes) "Warning: anyone who has the file can see your codes and could claim your pieces." else "Off: pieces are exported without their codes.",
                            checked = includeCodes, onCheckedChange = { includeCodes = it },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Export my data",
                            subtitle = "Designs with previews, collection and shelf, passports, badges, orders and settings, in one .zip file",
                            onClick = { exportFile.launch(exportName) },
                            leading = { SettingIcon(Icons.Rounded.SaveAlt, IconTone.Green) },
                        )
                    }
                }
            }
            item { SettingsSectionHeader("Restore") }
            item {
                SettingsGroup {
                    tile {
                        NavigationRow(
                            title = "Restore from a file",
                            subtitle = "Shows what's in the file first, then adds to or replaces what's here",
                            onClick = { openFile.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                            leading = { SettingIcon(Icons.Rounded.Restore, IconTone.Blue) },
                        )
                    }
                }
            }
            item { SettingsSectionHeader("Delete") }
            item {
                SettingsGroup {
                    tile {
                        NavigationRow(
                            title = "Delete all my data",
                            subtitle = "Removes everything from this phone and starts again with the welcome tour",
                            onClick = { deleteStep = 1 },
                            leading = { SettingIcon(Icons.Rounded.DeleteForever, IconTone.Peach) },
                        )
                    }
                }
            }
        }
    }

    when (val t = task) {
        is DataTask.Capturing -> PreviewCapture(t, viewModel)
        DataTask.Working -> AlertDialog(onDismissRequest = {}, confirmButton = {}, title = { Text("One moment…") }, text = { Text("Working on your data.") })
        is DataTask.Checked -> {
            val s = t.summary
            AlertDialog(
                onDismissRequest = viewModel::dismiss,
                title = { Text("Restore this file?") },
                text = {
                    Text(
                        "Made ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(s.exportedAt))} by Woodimension ${s.appVersion}.\n\n" +
                            "${s.designs} designs\n${s.pieces} pieces, ${s.shelved} on shelves\n${s.passports} passports\n${s.badges} badges unlocked\n${s.orders} orders\n${s.settings} settings\n\n" +
                            if (s.includesCodes) "Includes private registration codes." else "Registration codes aren't in this file; pieces come back without them.",
                    )
                },
                confirmButton = { TextButton(onClick = { pendingRestore = t.contents to RestoreMode.Add }) { Text("Add to what's here") } },
                dismissButton = {
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                        TextButton(onClick = { pendingRestore = t.contents to RestoreMode.Replace }) { Text("Replace everything") }
                        TextButton(onClick = viewModel::dismiss) { Text("Cancel") }
                    }
                },
            )
        }
        is DataTask.Message -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(t.title) },
            text = { Text(t.text) },
            confirmButton = { TextButton(onClick = viewModel::dismiss) { Text("OK") } },
        )
        DataTask.Idle -> Unit
    }

    pendingRestore?.let { (contents, mode) ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text(if (mode == RestoreMode.Replace) "Replace everything?" else "Add from this file?") },
            text = {
                Text(
                    if (mode == RestoreMode.Replace) "Your current designs, collection, orders, badges and settings will be replaced by the file's. This can't be undone. Consider exporting first."
                    else "New designs, pieces and orders from the file are added. Anything already here stays as it is.",
                )
            },
            confirmButton = { TextButton(onClick = { pendingRestore = null; viewModel.restore(contents, mode) }) { Text(if (mode == RestoreMode.Replace) "Replace" else "Add") } },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } },
        )
    }

    // Delete all: asks twice, and offers an export first.
    when (deleteStep) {
        1 -> AlertDialog(
            onDismissRequest = { deleteStep = 0 },
            title = { Text("Delete all your data?") },
            text = { Text("Your designs, collection, passports, badges, orders and settings will be removed from this phone. You may want to export them first.") },
            confirmButton = { TextButton(onClick = { deleteStep = 2 }) { Text("Continue") } },
            dismissButton = {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    TextButton(onClick = { deleteStep = 0; exportFile.launch(exportName) }) { Text("Export first") }
                    TextButton(onClick = { deleteStep = 0 }) { Text("Cancel") }
                }
            },
        )
        2 -> AlertDialog(
            onDismissRequest = { deleteStep = 0 },
            title = { Text("This can't be undone") },
            text = { Text("Delete everything now? Woodimension will start again with the welcome tour.") },
            confirmButton = { TextButton(onClick = { deleteStep = 0; viewModel.deleteAll() }) { Text("Delete everything", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleteStep = 0 }) { Text("Keep my data") } },
        )
    }
}

/** Draws each design's preview once, records it as a PNG for the export, then moves on. */
@Composable
private fun PreviewCapture(task: DataTask.Capturing, viewModel: YourDataViewModel) {
    val next = task.designs.firstOrNull { it.reference !in task.done }
    if (next == null) {
        LaunchedEffect(task) { viewModel.finishExport(task) }
        return
    }
    val layer = rememberGraphicsLayer()
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {},
        title = { Text("Preparing your file…") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Design previews: ${task.done.size + 1} of ${task.designs.size}")
                Box(
                    Modifier
                        .size(220.dp)
                        .drawWithContent {
                            layer.record { this@drawWithContent.drawContent() }
                            drawLayer(layer)
                        },
                ) { DesignPreview(next, Modifier.fillMaxWidth().size(220.dp)) }
            }
        },
    )
    LaunchedEffect(next.reference) {
        delay(120) // let the preview draw once
        val png = runCatching {
            val bitmap = layer.toImageBitmap().asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
            ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        }.getOrNull()
        viewModel.previewCaptured(next.reference, png)
    }
}
