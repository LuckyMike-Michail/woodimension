package com.woodimension.app.ui.profile

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.data.watch.PairOutcome
import com.woodimension.app.data.watch.WatchSearch
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.shared.watch.WatchLink
import kotlinx.coroutines.launch

/** Profile › Wear OS watch: pair Woodimension for Wear OS with a code, sync it, or unpair it. */
@Composable
fun WatchScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as WoodimensionApplication).container }
    val watch = container.watch
    val state by watch.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf<WatchSearch?>(null) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var confirmUnpair by remember { mutableStateOf(false) }

    LaunchedEffect(state.paired) { if (!state.paired) search = watch.search() }

    fun pair() {
        if (!WatchLink.isCodeShaped(code) || busy) return
        busy = true
        note = null
        scope.launch {
            note = when (val outcome = watch.pair(code)) {
                is PairOutcome.Paired -> "Paired with ${outcome.watchName.ifBlank { "your watch" }}. It has your orders, collection and news."
                PairOutcome.WrongCode -> "That's not the code on your watch. Check it and try again."
                PairOutcome.NewCodeOnWatch -> "Your watch is showing a new code (the old one expired or was typed wrong too often). Type the new one."
                PairOutcome.WatchTaken -> "That watch is paired with another phone. Choose Forget this phone on the watch first."
                PairOutcome.NoWatch -> "No watch with Woodimension is in reach. Keep your watch near your phone and try again."
                PairOutcome.Failed -> "Couldn't reach your watch. Try again in a moment."
            }
            if (state.paired) code = ""
            busy = false
        }
    }

    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Wear OS watch", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().fadingContent(fade),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    "Woodimension for Wear OS shows your orders (with the pickup code), your collection and news on your watch. " +
                        "It's a read-only copy sent straight from this phone to your watch. Nothing goes through Woodimension, " +
                        "and your private registration codes are never sent.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (state.paired) {
                item {
                    SettingsGroup {
                        tile {
                            NavigationRow(
                                title = state.watchName.ifBlank { "Your watch" },
                                subtitle = when {
                                    state.lastSyncFailed -> "Couldn't reach it last time. It'll catch up when it's nearby."
                                    state.lastSyncedAt > 0 && System.currentTimeMillis() - state.lastSyncedAt < DateUtils.MINUTE_IN_MILLIS -> "Paired · updated just now"
                                    state.lastSyncedAt > 0 -> "Paired · updated " + DateUtils.getRelativeTimeSpanString(state.lastSyncedAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString().lowercase()
                                    else -> "Paired"
                                },
                                onClick = {},
                                leading = { SettingIcon(Icons.Rounded.Watch, IconTone.Green) },
                            )
                        }
                    }
                }
                item {
                    Text("Your watch updates by itself whenever something changes here. You can also send it the latest now.", style = MaterialTheme.typography.bodyMedium)
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                busy = true
                                scope.launch {
                                    note = if (watch.sync()) "Sent. Your watch has the latest." else "Couldn't reach your watch. Keep it near your phone and try again."
                                    busy = false
                                }
                            },
                            enabled = !busy,
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null)
                            Text("  Sync now")
                        }
                        OutlinedButton(onClick = { confirmUnpair = true }, enabled = !busy) {
                            Icon(Icons.Rounded.LinkOff, contentDescription = null)
                            Text("  Unpair")
                        }
                    }
                }
            } else {
                when (search) {
                    null -> item { Text("Looking for your watch…", style = MaterialTheme.typography.bodyMedium) }
                    WatchSearch.NoWatch -> item {
                        DemoNotice("No Wear OS watch is connected to this phone. Connect it in your watch's own app (for example Galaxy Wearable or Pixel Watch), then come back.")
                    }
                    WatchSearch.NoApp -> item {
                        DemoNotice("Your watch is connected, but Woodimension isn't on it yet. Install Woodimension for Wear OS on the watch, open it, then come back.")
                    }
                    WatchSearch.Ready -> Unit
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Pair a watch", style = MaterialTheme.typography.titleMedium)
                        Text("Open Woodimension on your watch. It shows a 6-digit code. Type it here.", style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = WatchLink.cleanCode(it) },
                            label = { Text("Code on your watch") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { pair() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = { pair() }, enabled = WatchLink.isCodeShaped(code) && !busy) { Text(if (busy) "Pairing…" else "Pair") }
                            TextButton(onClick = { search = null; scope.launch { search = watch.search() } }, enabled = !busy) { Text("Look again") }
                        }
                    }
                }
            }
            note?.let { item { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) } }
            item {
                Text(
                    "How it travels: Wear OS sends it over its own phone–watch connection (usually Bluetooth). When they aren't close, " +
                        "Wear OS may pass it through Google's network, as it does for any watch app. Unpairing wipes the copy on the watch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmUnpair) {
        AlertDialog(
            onDismissRequest = { confirmUnpair = false },
            title = { Text("Unpair your watch?") },
            text = { Text("Your watch stops getting updates and wipes its copy (straight away if it's nearby, otherwise when it next connects). You can pair again any time.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnpair = false
                    busy = true
                    scope.launch { watch.unpair(); note = "Unpaired."; busy = false }
                }) { Text("Unpair") }
            },
            dismissButton = { TextButton(onClick = { confirmUnpair = false }) { Text("Cancel") } },
        )
    }
}
