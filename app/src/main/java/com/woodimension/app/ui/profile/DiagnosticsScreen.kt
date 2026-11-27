package com.woodimension.app.ui.profile

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.diagnostics.DiagnosticsConfig
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.ui.AppViewModelProvider
import kotlinx.coroutines.launch

/**
 * Send diagnostics: shows the exact report, lets the user add a note, then opens their own
 * email app with it filled in. Nothing is sent automatically; the user presses Send there.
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

    val now = System.currentTimeMillis()
    val cooldownLeft = (state.lastSentAt + DiagnosticsConfig.COOLDOWN_MILLIS - now).coerceAtLeast(0L)
    val coolingDown = cooldownLeft > 0L

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Send diagnostics") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    "Help improve Woodimension by sending the developer a short report about your phone and how the app is set up. " +
                        "It opens in your own email app, so you can read it and choose whether to send it.",
                    style = MaterialTheme.typography.bodyLarge,
                )

                if (!state.isConfigured) {
                    DemoNotice("Sending diagnostics isn't set up in this version yet. You can still copy the report.")
                }

                OutlinedTextField(
                    value = state.note,
                    onValueChange = viewModel::setNote,
                    label = { Text("What happened? (optional)") },
                    supportingText = { Text("${state.note.length}/${DiagnosticsConfig.MAX_NOTE_LENGTH}") },
                    minLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("This is exactly what will be sent", style = MaterialTheme.typography.titleSmall)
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
                    "Never included: your name, registration codes, product details, your designs or anything else you've typed in the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                ExpressiveButton(
                    text = "Send by email",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    large = true,
                    enabled = state.isConfigured && !coolingDown,
                    onClick = {
                        if (openEmail(context, state.subject, state.body)) {
                            viewModel.markSent()
                        } else {
                            scope.launch { snackbar.showSnackbar("No email app found. Use Copy report instead.") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.isConfigured && coolingDown) {
                    val minutes = ((cooldownLeft + 59_999) / 60_000).coerceAtLeast(1)
                    Text(
                        "Report sent. You can send another in about $minutes min.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveButton(
                    text = "Copy report",
                    icon = Icons.Rounded.ContentCopy,
                    style = ExpressiveButtonStyle.Tonal,
                    onClick = {
                        copyToClipboard(context, state.subject + "\n\n" + state.body)
                        scope.launch { snackbar.showSnackbar("Report copied") }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Opens the user's email app with the report filled in. Returns false if none is installed. */
private fun openEmail(context: Context, subject: String, body: String): Boolean {
    val address = DiagnosticsConfig.EMAIL_ADDRESS
    // Filled in both ways: some email apps read the mailto: link, others the extras.
    val uri = Uri.parse("mailto:" + Uri.encode(address) + "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body))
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
