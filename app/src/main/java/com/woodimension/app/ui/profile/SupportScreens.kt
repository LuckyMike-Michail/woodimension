package com.woodimension.app.ui.profile

import com.woodimension.app.data.support.SupportEmail
import androidx.compose.material.icons.rounded.Email
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.SupportMessage
import com.woodimension.app.data.model.SupportTicket
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.repository.SupportRepository
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.shared.CommunityCheck
import com.woodimension.shared.SupportKind
import com.woodimension.shared.SupportRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

data class SupportUiState(
    val loading: Boolean = true,
    val tickets: List<SupportTicket> = emptyList(),
    val openTicket: SupportTicket? = null,
    val messages: List<SupportMessage> = emptyList(),
    val busy: Boolean = false,
    val problem: String? = null,
    /** Set after a send, so the screen can say it went. */
    val sentNote: String? = null,
)

/** Help & support: optional messages to Woodimension. Only what the customer types is ever sent. */
class SupportViewModel(private val repository: SupportRepository) : ViewModel() {
    private val _state = MutableStateFlow(SupportUiState())
    val state: StateFlow<SupportUiState> = _state.asStateFlow()
    val available: Boolean get() = repository.availability.canUse
    val unavailableReason: String get() = (repository.availability as? com.woodimension.app.data.remote.ServiceAvailability.NotConfigured)?.reason.orEmpty()

    init { reload() }

    fun reload() {
        if (!available) { _state.value = _state.value.copy(loading = false); return }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, problem = null)
            when (val r = repository.tickets()) {
                is RemoteResult.Success -> _state.value = _state.value.copy(loading = false, tickets = r.value)
                else -> _state.value = _state.value.copy(loading = false, problem = failure(r))
            }
        }
    }

    /** Forget an old error, for instance when the customer starts writing. */
    fun clearProblem() { _state.value = _state.value.copy(problem = null, sentNote = null) }

    fun open(ticket: SupportTicket?) {
        _state.value = _state.value.copy(openTicket = ticket, messages = emptyList(), problem = null, sentNote = null)
        if (ticket != null) viewModelScope.launch {
            when (val r = repository.messages(ticket.id)) {
                is RemoteResult.Success -> _state.value = _state.value.copy(messages = r.value)
                else -> _state.value = _state.value.copy(problem = failure(r))
            }
        }
    }

    /** A new conversation. [onSent] runs after the server has it. */
    fun startConversation(kind: SupportKind, subject: String, text: String, onSent: () -> Unit) {
        val check = SupportRules.check(subject, text)
        if (check is CommunityCheck.Invalid) { _state.value = _state.value.copy(problem = check.message); return }
        launchSend { repository.send(null, kind, subject, text) }.also { }
        pendingOnSent = onSent
    }

    fun reply(text: String, onSent: () -> Unit) {
        val ticket = _state.value.openTicket ?: return
        val check = SupportRules.check(null, text)
        if (check is CommunityCheck.Invalid) { _state.value = _state.value.copy(problem = check.message); return }
        launchSend { repository.send(ticket.id, ticket.kind, ticket.subject, text) }
        pendingOnSent = onSent
    }

    private var pendingOnSent: (() -> Unit)? = null

    private fun launchSend(block: suspend () -> RemoteResult<String>) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, problem = null, sentNote = null)
        viewModelScope.launch {
            when (val r = block()) {
                is RemoteResult.Success -> {
                    _state.value = _state.value.copy(busy = false, sentNote = "Sent. Woodimension will reply here.")
                    pendingOnSent?.invoke(); pendingOnSent = null
                    reload()
                    _state.value.openTicket?.let { open(it) }
                }
                else -> { pendingOnSent = null; _state.value = _state.value.copy(busy = false, problem = failure(r)) }
            }
        }
    }

    fun delete(ticket: SupportTicket) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, problem = null)
            when (val r = repository.delete(ticket.id)) {
                is RemoteResult.Success -> { _state.value = _state.value.copy(busy = false, openTicket = null, messages = emptyList(), sentNote = "Conversation deleted."); reload() }
                else -> _state.value = _state.value.copy(busy = false, problem = failure(r))
            }
        }
    }

    private fun failure(r: RemoteResult<*>): String = when (r) {
        RemoteResult.Offline -> "Couldn't reach Woodimension. Check your connection and try again. Nothing was sent."
        RemoteResult.Forbidden -> "Woodimension couldn't take that."
        is RemoteResult.Rejected -> r.message
        RemoteResult.NotConfigured -> unavailableReason
        else -> "Something went wrong. Please try again."
    }
}

private val DateText = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    .withLocale(Locale.Builder().setLanguage("en").setRegion("IE").build()).withZone(ZoneId.systemDefault())

@Composable
fun SupportScreen(
    onBack: () -> Unit,
    /** Opens straight on the "Request a feature" form (from Profile's Request a feature row). */
    startWithFeatureRequest: Boolean = false,
    viewModel: SupportViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The kind of message being written (by id, so it survives rotation), or null when not writing.
    var composingKind by rememberSaveable { mutableStateOf(if (startWithFeatureRequest) SupportKind.Suggestion.id else null) }
    val composing = composingKind != null
    val inConversation = state.openTicket != null
    val goBack = {
        when {
            // Opened from Profile straight on the form: Back returns to Profile.
            composing && startWithFeatureRequest -> onBack()
            composing -> composingKind = null
            inConversation -> viewModel.open(null)
            else -> onBack()
        }
    }
    BackHandler(onBack = goBack)
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text(if (inConversation) state.openTicket!!.subject else if (composingKind == SupportKind.Suggestion.id) "Request a feature" else "Help & support", maxLines = 1, modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(goBack) },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding)) {
            when {
                !viewModel.available -> UnavailableNote(viewModel.unavailableReason, padding)
                composing -> Compose(state, padding, SupportKind.fromId(composingKind), onSend = { kind, subject, text -> viewModel.startConversation(kind, subject, text) { composingKind = null } })
                inConversation -> Conversation(state, padding, onReply = { viewModel.reply(it) {} }, onDelete = { viewModel.delete(state.openTicket!!) })
                else -> Inbox(state, padding, onNew = { viewModel.clearProblem(); composingKind = SupportKind.Question.id }, onFeature = { viewModel.clearProblem(); composingKind = SupportKind.Suggestion.id }, onOpen = viewModel::open, onReload = viewModel::reload)
            }
        }
    }
}

@Composable
private fun PolicyCard() {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Writing to us is optional", style = MaterialTheme.typography.titleMedium)
            Text(
                "Woodimension receives only what you type and press Send on. Nothing else is attached: no device details, logs, location or contacts. " +
                    "Please don't put personal details like addresses or phone numbers in a message. You can delete a conversation at any time, and closed conversations are deleted after 90 days.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun UnavailableNote(reason: String, padding: PaddingValues) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = padding.calculateTopPadding()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PolicyCard()
        Text(reason, style = MaterialTheme.typography.bodyLarge)
        Text("You can still use Profile › Send diagnostics to copy a problem report and send it yourself.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        EmailUs()
    }
}

/**
 * Email instead of in-app messages: opens the customer's own email app addressed to Woodimension. Unlike in-app
 * messages, an email shows Woodimension the sender's email address, so the card says so.
 */
@Composable
private fun EmailUs() {
    val context = LocalContext.current
    var noEmailApp by remember { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Prefer email?", style = MaterialTheme.typography.titleMedium)
            Text(
                "Write to ${SupportEmail.ADDRESS} from your own email app. Woodimension will see your email address and what you write, " +
                    "and replies come by email. In-app messages above stay anonymous.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { noEmailApp = !SupportEmail.open(context) }) {
                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text("Email us")
            }
            if (noEmailApp) Text("There's no email app on this phone. You can write to ${SupportEmail.ADDRESS} from any email account.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Inbox(state: SupportUiState, padding: PaddingValues, onNew: () -> Unit, onFeature: () -> Unit, onOpen: (SupportTicket) -> Unit, onReload: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PolicyCard() }
        item { Button(onClick = onNew, modifier = Modifier.fillMaxWidth()) { Text("Write a message") } }
        item {
            FilledTonalButton(onClick = onFeature, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text("Request a feature")
            }
        }
        item { EmailUs() }
        state.sentNote?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        state.problem?.let { item { Text(it, color = MaterialTheme.colorScheme.error); TextButton(onClick = onReload) { Text("Try again") } } }
        if (state.loading) item { Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        else if (state.tickets.isEmpty() && state.problem == null) item { Text("No conversations yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(state.tickets, key = { it.id }) { ticket ->
            Surface(onClick = { onOpen(ticket) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ticket.subject, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        AssistChip(onClick = {}, label = { Text(if (ticket.open) "Open" else "Closed") })
                    }
                    Text(listOfNotNull(ticket.kind.label, ticket.updatedAt?.let { DateText.format(it) }).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Compose(state: SupportUiState, padding: PaddingValues, startKind: SupportKind, onSend: (SupportKind, String, String) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(startKind) }
    var subject by rememberSaveable { mutableStateOf("") }
    var text by rememberSaveable { mutableStateOf("") }
    // Scrolls, so the Send button is always reachable (large text, small screens, or the keyboard open).
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(top = padding.calculateTopPadding()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = padding.calculateBottomPadding() + 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PolicyCard()
        if (kind == SupportKind.Suggestion) {
            Text(
                "Have an idea for Woodimension? Describe the feature you'd like and why it would help. Woodimension reads every request.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Text("What's it about?", style = MaterialTheme.typography.labelLarge)
        // Starts scrolled to the chosen topic, so "Feature request" is visible when the form opens on it.
        val topics = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = SupportKind.entries.indexOf(startKind).coerceAtLeast(0))
        LazyRow(state = topics, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SupportKind.entries.toList()) { k -> FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) }, enabled = !state.busy) }
        }
        OutlinedTextField(subject, { subject = it.take(SupportRules.SUBJECT_MAX) }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !state.busy)
        OutlinedTextField(
            text, { text = it.take(SupportRules.TEXT_MAX) }, label = { Text(if (kind == SupportKind.Suggestion) "Your idea" else "Your message") }, minLines = 5, modifier = Modifier.fillMaxWidth(), enabled = !state.busy,
            supportingText = { Text("${text.length}/${SupportRules.TEXT_MAX}") },
        )
        state.problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (state.busy) CircularProgressIndicator()
        Button(onClick = { onSend(kind, subject, text) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text("Send to Woodimension")
        }
    }
}

@Composable
private fun Conversation(state: SupportUiState, padding: PaddingValues, onReply: (String) -> Unit, onDelete: () -> Unit) {
    var reply by rememberSaveable { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    LazyColumn(modifier = Modifier.imePadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(state.messages, key = { it.id }) { m ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromStaff) Arrangement.Start else Arrangement.End) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (m.fromStaff) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(0.85f),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (m.fromStaff) "Woodimension" else "You", style = MaterialTheme.typography.labelMedium)
                        Text(m.text, style = MaterialTheme.typography.bodyLarge)
                        m.at?.let { Text(DateText.format(it), style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                OutlinedTextField(reply, { reply = it.take(SupportRules.TEXT_MAX) }, label = { Text("Reply") }, minLines = 2, modifier = Modifier.fillMaxWidth(), enabled = !state.busy)
                state.problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                state.sentNote?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { onReply(reply); if (SupportRules.check(null, reply) is CommunityCheck.Valid) reply = "" }, enabled = !state.busy && reply.isNotBlank()) { Text("Send reply") }
                    OutlinedButton(onClick = { confirmDelete = true }, enabled = !state.busy) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.padding(end = 6.dp)); Text("Delete conversation")
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this conversation?") },
            text = { Text("It and every message in it are removed from Woodimension's service. This can't be undone.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep it") } },
        )
    }
}
