package com.woodimension.studio.ui

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.woodimension.studio.lock.AppLock
import com.woodimension.studio.lock.AppLockPrompt
import com.woodimension.studio.ui.components.OrganicBadge
import com.woodimension.studio.ui.components.OrganicShapes
import com.woodimension.studio.ui.components.WoodBanner

/** Shown instead of Studio while the fingerprint lock is waiting. Nothing behind it is drawn. */
@Composable
fun LockScreen(lock: AppLock, onSignOut: () -> Unit) {
    val activity = LocalContext.current as Activity
    var problem by remember { mutableStateOf<String?>(null) }
    fun ask() = AppLockPrompt.show(activity, "Unlock Woodimension Studio", "Use your fingerprint") { error ->
        if (error == null) lock.unlocked() else problem = error
    }
    // Ask straight away when the screen appears, so opening Studio is one touch of the sensor.
    LaunchedEffect(Unit) { ask() }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Column(Modifier.widthIn(max = 420.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            WoodBanner("Woodimension Studio", "Locked")
            OrganicBadge(Icons.Rounded.Fingerprint, size = 96.dp, polygon = OrganicShapes.Cookie)
            Text("Studio is locked", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text("Use your fingerprint to open it.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            problem?.takeIf { it != "Cancelled." }?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
            Button(onClick = { problem = null; ask() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                Text("  Unlock with fingerprint")
            }
            TextButton(onClick = onSignOut) { Text("Can't use your fingerprint? Sign out") }
            Text(
                "Signing out turns the lock off. Sign in with your staff Google account again, then turn it back on in Settings > App lock.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }
    }
}

/** Settings > App lock: the optional fingerprint lock. Turning it on or off needs a fingerprint first. */
@Composable
fun AppLockSettings(lock: AppLock) {
    val activity = LocalContext.current as Activity
    val availability = remember { AppLock.availability(activity) }
    var problem by remember { mutableStateOf<String?>(null) }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Fingerprint to open Studio", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "After you've signed in, Studio asks for your fingerprint every time you open it or come back to it.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = lock.enabled,
                    enabled = availability == AppLock.Availability.Ready || lock.enabled,
                    onCheckedChange = { on ->
                        problem = null
                        AppLockPrompt.show(
                            activity,
                            if (on) "Turn on the fingerprint lock" else "Turn off the fingerprint lock",
                            "Confirm with your fingerprint",
                        ) { error -> if (error == null) lock.turn(on) else if (error != "Cancelled.") problem = error }
                    },
                )
            }
            problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            when (availability) {
                AppLock.Availability.Ready -> Unit
                AppLock.Availability.NoFingerprint -> {
                    Text("Add a fingerprint in your phone's settings first, then come back here.", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { activity.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }) { Text("Open phone security settings") }
                }
                AppLock.Availability.NotSupported -> Text("This phone can't use a fingerprint lock.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    Text(
        "Your fingerprint stays on the phone: Android checks it and only tells Studio whether it matched. " +
            "Face unlock and the phone's PIN aren't accepted here. If the fingerprint ever can't be used, choose Sign out on the lock screen " +
            "and sign in with your staff Google account again.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
