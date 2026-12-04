package com.woodimension.studio.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.clickable
import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.woodimension.shared.PassportTag
import com.woodimension.shared.nfc.PassportTagWriter
import java.time.Year

/**
 * Order › Passport tag: programs the NFC tag that goes on a finished piece before collection.
 * Staff type the serial number printed on the piece's certificate; the tag gets only that
 * public serial (as a passport link), never the private registration code.
 */
@Composable
internal fun PassportTagSection(initialSerial: String? = null) {
    val context = LocalContext.current
    val hasNfc = remember(context) { PassportTagWriter.state(context) != PassportTagWriter.NfcState.Missing }
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hasNfc) {
            FilledTonalButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Nfc, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Write NFC tag")
            }
            Text(
                "Writes the piece's passport link to a blank tag. A customer tapping it with the Woodimension app sees the passport.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text("This phone has no NFC, so it can't write tags.", style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (open) StudioWriteTagDialog(initialSerial, onDismiss = { open = false })
}

@Composable
private fun StudioWriteTagDialog(initialSerial: String?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    var serial by remember { mutableStateOf(initialSerial ?: "WDS-${Year.now().value}-") }
    var choosing by remember { mutableStateOf(false) }
    var lock by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PassportTagWriter.Result?>(null) }
    val clean = PassportTag.normaliseSerial(serial)
    val valid = PassportTag.isSerial(clean)
    val nfc = PassportTagWriter.state(context)
    DisposableEffect(waiting) {
        if (waiting && activity != null) {
            PassportTagWriter.start(activity, clean, lock) { outcome -> waiting = false; result = outcome }
        }
        onDispose { if (waiting && activity != null) PassportTagWriter.stop(activity) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Nfc, contentDescription = null) },
        title = { Text("Write NFC tag") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    nfc == PassportTagWriter.NfcState.Off -> Text("NFC is turned off. Turn it on in the phone's settings, then come back.")
                    waiting -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        Text("  Hold a blank tag against the back of the phone…")
                    }
                    result is PassportTagWriter.Result.Written -> Text("Tag written for $clean" + if (lock) " and locked." else ".")
                    else -> {
                        (result as? PassportTagWriter.Result.Failed)?.let { Text(it.message, color = MaterialTheme.colorScheme.error) }
                        OutlinedTextField(
                            value = serial,
                            onValueChange = { serial = it.uppercase().take(40); result = null },
                            label = { Text("Serial number (from the certificate)") },
                            singleLine = true,
                            isError = serial.length > 9 && !valid,
                            supportingText = { Text(if (valid) PassportTag.uri(clean) else "Like WDS-2026-BK-00142") },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        // Pick the serial instead of typing it: the latest codes Woodimension made.
                        TextButton(onClick = { choosing = !choosing }) { Text(if (choosing) "Hide recent codes" else "Choose from recent codes") }
                        if (choosing) RecentSerials { picked -> serial = picked; choosing = false; result = null }
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = lock, role = Role.Checkbox, onValueChange = { lock = it }),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = lock, onCheckedChange = null)
                            Text("  Lock the tag (can't be undone)")
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                nfc == PassportTagWriter.NfcState.Off -> TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }) { Text("Open NFC settings") }
                waiting -> Unit
                result is PassportTagWriter.Result.Written -> TextButton(onClick = { result = null; serial = "WDS-${Year.now().value}-" }) { Text("Write another") }
                else -> TextButton(onClick = { result = null; waiting = true }, enabled = valid) { Text("Start") }
            }
        },
        dismissButton = { TextButton(onClick = { waiting = false; onDismiss() }) { Text(if (result is PassportTagWriter.Result.Written) "Done" else "Cancel") } },
    )
}

/** The latest codes' serials, newest first, to tap instead of typing (unregistered ones first: they're the ones to tag). */
@Composable
private fun RecentSerials(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val cloud = remember(context) { (context.applicationContext as com.woodimension.studio.StudioApplication).cloud }
    if (!cloud.isAvailable) { Text("No backend is set up in this build."); return }
    val repository = remember(cloud) { com.woodimension.studio.data.PiecesRepository(cloud) }
    val recent by remember(repository) { repository.recent(30) }.collectAsState(initial = com.woodimension.studio.data.Loadable.Loading)
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
        when (val r = recent) {
            com.woodimension.studio.data.Loadable.Loading -> CircularProgressIndicator(Modifier.size(24.dp))
            is com.woodimension.studio.data.Loadable.Failed -> Text(r.message, color = MaterialTheme.colorScheme.error)
            is com.woodimension.studio.data.Loadable.Loaded -> {
                val pieces = r.value.sortedBy { it.owner !is com.woodimension.studio.data.PieceOwner.NotRegistered }
                if (pieces.isEmpty()) Text("No codes yet.")
                else androidx.compose.foundation.lazy.LazyColumn {
                    items(pieces.size) { i ->
                        val p = pieces[i]
                        Column(Modifier.fillMaxWidth().clickable { onPick(p.serial) }.padding(vertical = 8.dp)) {
                            Text(p.serial, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                p.title + if (p.owner is com.woodimension.studio.data.PieceOwner.NotRegistered) " · not registered yet" else " · registered",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

