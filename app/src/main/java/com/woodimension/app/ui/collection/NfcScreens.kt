package com.woodimension.app.ui.collection

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.repository.CollectionRepository
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.navigation.Routes
import com.woodimension.shared.PassportTag
import com.woodimension.shared.nfc.PassportTagWriter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What a tapped tag found: still looking, the piece in this collection, or a piece that isn't. */
sealed interface TagLookup {
    data object Looking : TagLookup
    data class Mine(val productId: Long) : TagLookup
    data object NotMine : TagLookup
}

class TagPassportViewModel(savedStateHandle: SavedStateHandle, collection: CollectionRepository) : ViewModel() {
    val serial: String = PassportTag.normaliseSerial(savedStateHandle.get<String>(Routes.ARG_SERIAL).orEmpty())

    val lookup: StateFlow<TagLookup> = collection.products
        .map { list -> list.firstOrNull { it.serialNumber.equals(serial, ignoreCase = true) }?.let { TagLookup.Mine(it.id) } ?: TagLookup.NotMine }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TagLookup.Looking)
}

/**
 * Opened by tapping a piece's NFC tag. A piece in this collection opens its passport straight
 * away; any other piece shows its public serial number and how to register it.
 */
@Composable
fun TagPassportScreen(
    onBack: () -> Unit,
    onOpenProduct: (Long) -> Unit,
    onRegister: () -> Unit,
    viewModel: TagPassportViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val lookup by viewModel.lookup.collectAsStateWithLifecycle()
    LaunchedEffect(lookup) { (lookup as? TagLookup.Mine)?.let { onOpenProduct(it.productId) } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Woodimension tag", modifier = Modifier.padding(start = 8.dp)) },
                navigationIcon = { CircleBackButton(onBack) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            when (lookup) {
                TagLookup.NotMine -> Column(
                    Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(Icons.Rounded.Nfc, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                    Text("A Woodimension piece", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text("Serial number", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(viewModel.serial, style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace))
                    Text(
                        "This piece isn't in your collection on this phone. If it's yours, register it with the code on its certificate " +
                            "(or the gift code you were sent) to see its passport here.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    ExpressiveButton(text = "Register this piece", icon = Icons.Rounded.VerifiedUser, onClick = onRegister, modifier = Modifier.fillMaxWidth())
                    Text(
                        "The tag only holds this public serial number. Nothing was sent anywhere when you tapped it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> WoodLoadingIndicator(Modifier.padding(top = 64.dp))
            }
        }
    }
}

/**
 * "Write to NFC tag": holds the phone ready for a tag and writes [serial]'s passport link to it.
 * Shared look for the passport (customer app) and, in its own copy, Woodimension Studio.
 */
@Composable
fun WriteTagDialog(serial: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptics = rememberWoodHaptics()
    var lock by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PassportTagWriter.Result?>(null) }
    // The NFC state is read again each time the dialog is drawn, so turning NFC on in Settings and coming back works.
    val nfc = PassportTagWriter.state(context)
    DisposableEffect(waiting) {
        if (waiting && activity != null) {
            PassportTagWriter.start(activity, serial, lock) { outcome ->
                waiting = false
                result = outcome
                if (outcome is PassportTagWriter.Result.Written) haptics.confirm() else haptics.reject()
            }
        }
        onDispose { if (waiting && activity != null) PassportTagWriter.stop(activity) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Nfc, contentDescription = null) },
        title = { Text("Write to NFC tag") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    nfc == PassportTagWriter.NfcState.Off -> Text("NFC is turned off. Turn it on in your phone's settings, then come back.")
                    waiting -> Row(verticalAlignment = Alignment.CenterVertically) {
                        WoodLoadingIndicator(Modifier.size(40.dp))
                        Text("  Hold a blank tag against the back of your phone…")
                    }
                    result is PassportTagWriter.Result.Written -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("  Tag written" + if (lock) " and locked." else ". Tap it with a phone to open the passport.")
                    }
                    else -> {
                        (result as? PassportTagWriter.Result.Failed)?.let {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text("  ${it.message}", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        Text("The tag will hold only the public serial number $serial, never the private registration code.")
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(value = lock, role = Role.Checkbox, onValueChange = { lock = it }),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = lock, onCheckedChange = null)
                            Text("  Lock the tag so it can't be changed (can't be undone)")
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                nfc == PassportTagWriter.NfcState.Off -> TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }) { Text("Open NFC settings") }
                waiting -> Unit
                result is PassportTagWriter.Result.Written -> TextButton(onClick = onDismiss) { Text("Done") }
                else -> TextButton(onClick = { result = null; waiting = true }) { Text(if (result == null) "Start" else "Try again") }
            }
        },
        dismissButton = { if (result !is PassportTagWriter.Result.Written) TextButton(onClick = { waiting = false; onDismiss() }) { Text("Cancel") } },
    )
}

/** Whether to show tag features at all: hidden on phones without NFC. */
@Composable
fun rememberHasNfc(): Boolean {
    val context = LocalContext.current
    return remember(context) { PassportTagWriter.state(context) != PassportTagWriter.NfcState.Missing }
}
