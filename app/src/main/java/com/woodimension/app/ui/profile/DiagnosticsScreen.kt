package com.woodimension.app.ui.profile

import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.diagnostics.DiagnosticsConfig
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider
import kotlinx.coroutines.launch

/**
 * Send diagnostics: the user picks what to include, adds a description, reviews the exact
 * report, then opens their own email app with it. Nothing is ever sent automatically; while no
 * diagnostics address is configured, sending is switched off and the screen says so.
 */
@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    viewModel: DiagnosticsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = rememberWoodHaptics()

    val now = System.currentTimeMillis()
    val cooldownLeft = (state.lastSentAt + DiagnosticsConfig.COOLDOWN_MILLIS - now).coerceAtLeast(0L)
    val coolingDown = cooldownLeft > 0L
    val copyReport = {
        copyToClipboard(context, state.subject + "\n\n" + state.body)
        scope.launch { snackbar.showSnackbar("Report copied") }
    }

    val fade = rememberScreenFade()

    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Send diagnostics", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = {
                        CircleBackButton(onBack)
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    // Starts below the bar, but scrolls up under it.
                    .padding(top = padding.calculateTopPadding())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    "Help fix problems by sending the developer a short report. You choose what goes in it, you see the whole report first, " +
                        "and it's only sent if you press Send in your own email app. The app never sends anything by itself.",
                    style = MaterialTheme.typography.bodyLarge,
                )

                if (!state.isConfigured) {
                    DemoNotice(
                        "Reports aren't being sent yet: the Woodimension diagnostics email address hasn't been set up. " +
                            "Sending is switched off until it is. You can still copy the report.",
                    )
                }

                OutlinedTextField(
                    value = state.note,
                    onValueChange = viewModel::setNote,
                    label = { Text("Describe the problem (optional)") },
                    placeholder = { Text("What were you doing, and what went wrong?") },
                    supportingText = { Text("${state.note.length}/${DiagnosticsConfig.MAX_NOTE_LENGTH}. Codes, emails, links and long numbers are removed.") },
                    minLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Include in the report", style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        val o = state.options
                        OptionRow("App version", "Version and build type", o.appVersion) { v -> viewModel.setOptions { it.copy(appVersion = v) } }
                        OptionRow("Android version", "Android release, language and dark mode", o.androidVersion) { v -> viewModel.setOptions { it.copy(androidVersion = v) } }
                        OptionRow("Device", "Manufacturer, model, screen size and font scale", o.device) { v -> viewModel.setOptions { it.copy(device = v) } }
                        OptionRow("App settings", "Theme, motion, text size and similar settings", o.settings) { v -> viewModel.setOptions { it.copy(settings = v) } }
                        OptionRow("Usage totals", "How many products, designs and badges (numbers only)", o.usage) { v -> viewModel.setOptions { it.copy(usage = v) } }
                        OptionRow(
                            "Error log",
                            if (state.errorCount == 0) "No errors recorded" else "${state.errorCount} recent error${if (state.errorCount == 1) "" else "s"}, with personal details removed",
                            o.errorLogs,
                        ) { v -> viewModel.setOptions { it.copy(errorLogs = v) } }
                        OptionRow(
                            "Crash details",
                            if (state.hasCrash) "The last crash, with personal details removed" else "No crash recorded",
                            o.crash,
                        ) { v -> viewModel.setOptions { it.copy(crash = v) } }
                    }
                }
                if (state.errorCount > 0 || state.hasCrash) {
                    TextButton(onClick = {
                        haptics.click()
                        viewModel.clearLogs()
                        scope.launch { snackbar.showSnackbar("Saved errors cleared from this device") }
                    }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Clear saved errors")
                    }
                }

                Text("Review the report", style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    SelectionContainer {
                        Text(
                            state.body,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                        )
                    }
                }
                Text(
                    "Never included: your name, registration codes, product details, your designs, device identifiers, passwords or files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                ExpressiveButton(
                    text = if (state.isConfigured) "Open in my email app" else "Sending not set up yet",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    large = true,
                    enabled = state.isConfigured && !coolingDown,
                    onClick = {
                        if (openEmail(context, state.subject, state.body)) {
                            viewModel.markSent()
                        } else {
                            scope.launch {
                                val result = snackbar.showSnackbar(
                                    "No email app found",
                                    actionLabel = "Copy report",
                                    duration = SnackbarDuration.Long,
                                )
                                if (result == SnackbarResult.ActionPerformed) copyReport()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.isConfigured && coolingDown) {
                    val minutes = ((cooldownLeft + 59_999) / 60_000).coerceAtLeast(1)
                    Text(
                        "Your email app was opened with a report. You can prepare another in about $minutes min.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveButton(
                    text = "Copy report",
                    icon = Icons.Rounded.ContentCopy,
                    style = ExpressiveButtonStyle.Tonal,
                    onClick = { copyReport() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun OptionRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val haptics = rememberWoodHaptics()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = {
                haptics.tick()
                onCheckedChange(it)
            })
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The whole row is the checkbox (one tap target, read once by screen readers).
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Opens the user's email app with the report filled in. Returns false if none is installed. */
private fun openEmail(context: Context, subject: String, body: String): Boolean {
    val address = DiagnosticsConfig.EMAIL_ADDRESS.trim()
    if (!DiagnosticsConfig.isEmailConfigured) return false
    // Filled in both ways: some email apps read the mailto: link, others the extras.
    val uri = ("mailto:" + Uri.encode(address) + "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body)).toUri()
    val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(address))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Woodimension diagnostics", text))
}
