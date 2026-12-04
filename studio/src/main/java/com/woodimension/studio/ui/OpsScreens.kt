package com.woodimension.studio.ui

import com.woodimension.studio.ui.components.RoundBackButton
import com.woodimension.studio.ui.components.SectionBack
import com.woodimension.shared.SupportKind
import kotlinx.coroutines.flow.map
import androidx.compose.ui.semantics.heading
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.woodimension.shared.FlagIds
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.FlagsRepository
import com.woodimension.studio.data.GithubRelease
import com.woodimension.studio.data.LabsRepository
import com.woodimension.studio.data.LabsStatuses
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.data.ReleasesRepository
import com.woodimension.studio.data.SaveResult
import com.woodimension.studio.data.StatsRepository
import com.woodimension.studio.data.StudioFlag
import com.woodimension.studio.data.StudioLabsProject
import com.woodimension.studio.data.StudioMessage
import com.woodimension.studio.data.StudioStats
import com.woodimension.studio.data.StudioTicket
import com.woodimension.studio.data.SupportInbox
import com.woodimension.studio.ui.components.ColorTile
import com.woodimension.studio.ui.components.ListCard
import com.woodimension.studio.ui.components.OrganicShapes
import com.woodimension.studio.ui.components.rememberStudioTransition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val WhenFormat = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    .withLocale(java.util.Locale.Builder().setLanguage("en").setRegion("IE").build()).withZone(ZoneId.systemDefault())
private fun at(millis: Long?): String = millis?.let { WhenFormat.format(Instant.ofEpochMilli(it)) } ?: ""

/** A small helper for screens that save something: busy, a problem to show, and a note when it worked. */
private class Saver(private val scope: CoroutineScope) {
    val busy = MutableStateFlow(false)
    val problem = MutableStateFlow<String?>(null)
    val note = MutableStateFlow<String?>(null)
    fun run(done: String? = null, onOk: () -> Unit = {}, block: suspend () -> SaveResult) {
        if (busy.value) return
        busy.value = true; problem.value = null; note.value = null
        scope.launch {
            when (val r = block()) {
                is SaveResult.Saved -> { busy.value = false; note.value = done; onOk() }
                is SaveResult.Problem -> { busy.value = false; problem.value = r.message }
            }
        }
    }
}

// ─────────────────────────────── Support ───────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
/**
 * The support inbox. [features] true: only feature requests (their own screen); false: everything else. Both share the
 * same backend (customers send them the same way, with only what they typed).
 */
class SupportViewModel(cloud: StudioCloud, val features: Boolean = false) : ViewModel() {
    private val inbox = SupportInbox(cloud)
    private val limit = MutableStateFlow(SupportInbox.PAGE_SIZE)
    val tickets: StateFlow<Loadable<List<StudioTicket>>> = limit.flatMapLatest { inbox.tickets(it) }
        .map { l -> if (l is Loadable.Loaded) Loadable.Loaded(l.value.filter { (it.kind == SupportKind.Suggestion) == features }) else l }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)
    fun mayHaveMore(loaded: Int) = loaded >= limit.value
    fun showOlder() { limit.value += SupportInbox.PAGE_SIZE }
    private val _selected = MutableStateFlow<String?>(null)
    val selected: StateFlow<String?> = _selected.asStateFlow()
    val messages: StateFlow<Loadable<List<StudioMessage>>> = _selected.flatMapLatest { id -> if (id == null) flowOf(Loadable.Loading) else inbox.messages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)
    /** true: open, false: closed, null: all. */
    val filter = MutableStateFlow<Boolean?>(true)
    private val saver = Saver(viewModelScope)
    val busy get() = saver.busy
    val problem get() = saver.problem
    fun open(id: String?) { _selected.value = id; saver.problem.value = null; saver.note.value = null }
    fun reply(text: String, onSent: () -> Unit) { val id = _selected.value ?: return; saver.run(onOk = onSent) { inbox.reply(id, text) } }
    fun setOpen(open: Boolean) { val id = _selected.value ?: return; saver.run { inbox.setOpen(id, open) } }
}

@Composable
fun SupportScreen(cloud: StudioCloud, features: Boolean = false) {
    val vm: SupportViewModel = viewModel(key = if (features) "features" else "support", factory = viewModelFactory { initializer { SupportViewModel(cloud, features) } })
    val selected by vm.selected.collectAsState()
    val tickets by vm.tickets.collectAsState()
    BackHandler(enabled = selected != null) { vm.open(null) }
    val forward = rememberStudioTransition(true)
    val backward = rememberStudioTransition(false)
    AnimatedContent(targetState = selected, transitionSpec = { if (targetState != null) forward else backward }, label = "support") { id ->
        if (id != null) ThreadView(vm, (tickets as? Loadable.Loaded)?.value?.firstOrNull { it.id == id }) else TicketList(vm, tickets)
    }
}

@Composable
private fun TicketList(vm: SupportViewModel, tickets: Loadable<List<StudioTicket>>) {
    val filter by vm.filter.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Header(if (vm.features) "Feature requests" else "Support", onNew = null)
        Text(if (vm.features) "Ideas customers chose to send with Request a feature. Reply to thank them or ask a question; close a request when it's handled. Nothing is attached except what they typed." else "Messages customers chose to send. Nothing is attached to them except what they typed. Feature requests have their own screen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf<Boolean?>(true, false, null)) { f ->
                val count = (tickets as? Loadable.Loaded)?.value?.count { f == null || it.open == f }
                val label = when (f) { true -> "Open"; false -> "Closed"; null -> "All" } + if (count != null) " ($count)" else ""
                FilterChip(selected = filter == f, onClick = { vm.filter.value = f }, label = { Text(label) })
            }
        }
        when (tickets) {
            Loadable.Loading -> Loading("support")
            is Loadable.Failed -> Note("Couldn't load messages", tickets.message, error = true)
            is Loadable.Loaded -> {
                val shown = tickets.value.filter { filter == null || it.open == filter }
                if (shown.isEmpty()) {
                    Note("Nothing here", if (vm.features) "No feature requests in this list." else "No conversations in this list.")
                    if (vm.mayHaveMore(tickets.value.size)) OutlinedButton(onClick = vm::showOlder, modifier = Modifier.padding(horizontal = 16.dp)) { Text("Look in older conversations") }
                } else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(shown, key = { it.id }) { t ->
                        ListCard(Icons.Rounded.Forum, seed = t.id.hashCode(), onClick = { vm.open(t.id) }) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(t.subject, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    AssistChip(onClick = {}, label = { Text(if (t.open) "Open" else "Closed") })
                                }
                                Text(listOf(t.kind.label, at(t.updatedAtMillis)).filter { it.isNotEmpty() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (vm.mayHaveMore(tickets.value.size)) item(key = "older") {
                        OutlinedButton(onClick = vm::showOlder, modifier = Modifier.fillMaxWidth()) { Text("Show older conversations") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadView(vm: SupportViewModel, ticket: StudioTicket?) {
    val messages by vm.messages.collectAsState()
    val busy by vm.busy.collectAsState()
    val problem by vm.problem.collectAsState()
    var reply by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBackButton(onClick = { vm.open(null) }, label = if (vm.features) "Back to feature requests" else "Back to support")
            Column(Modifier.weight(1f)) {
                Text(ticket?.subject ?: "Conversation", style = MaterialTheme.typography.titleLarge)
                if (ticket != null) Text(ticket.kind.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (ticket != null) OutlinedButton(enabled = !busy, onClick = { vm.setOpen(!ticket.open) }) { Text(if (ticket.open) "Close" else "Reopen") }
        }
        when (val m = messages) {
            Loadable.Loading -> Loading("messages")
            is Loadable.Failed -> Note("Couldn't load the conversation", m.message, error = true)
            is Loadable.Loaded -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(m.value, key = { it.id }) { msg ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.fromStaff) Arrangement.End else Arrangement.Start) {
                        Surface(shape = MaterialTheme.shapes.large, color = if (msg.fromStaff) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth(0.85f)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(if (msg.fromStaff) "You (Woodimension)" else "Customer", style = MaterialTheme.typography.labelMedium)
                                Text(msg.text, style = MaterialTheme.typography.bodyLarge)
                                Text(at(msg.atMillis), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        OutlinedTextField(reply, { reply = it.take(2000) }, label = { Text("Reply") }, minLines = 2, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        Button(enabled = !busy && reply.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = { vm.reply(reply) { reply = "" } }) { Text("Send reply") }
        Text("The customer gets a short notification if they allowed replies. It never contains your words.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ─────────────────────────────── Diagnostics (by design, none) ───────────────────────────────

@Composable
fun DiagnosticsScreen() {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Diagnostics", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Not collected, by design", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Woodimension collects no data from customers, so there is nothing to show here. Problem reports stay on each phone; a customer who wants help copies theirs, or sends it from their own email app. " +
                        "The app has no analytics, no crash reporting and no automatic diagnostics, and the database refuses any report written to it.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text("If a customer writes to you from Help & support, it appears under Support, with only what they typed.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// ─────────────────────────────── Remote config ───────────────────────────────

class ConfigViewModel(cloud: StudioCloud) : ViewModel() {
    private val repo = FlagsRepository(cloud)
    val flags: StateFlow<Loadable<Map<String, StudioFlag>>> = repo.flags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)
    private val saver = Saver(viewModelScope)
    val busy get() = saver.busy
    val problem get() = saver.problem
    val note get() = saver.note
    fun save(id: String, enabled: Boolean, text: String?, value: Int?) =
        saver.run("Saved. Customers' apps pick it up the next time they open Home.") { repo.save(id, enabled, text, value) }
}

@Composable
fun ConfigScreen(cloud: StudioCloud) {
    val vm: ConfigViewModel = viewModel(factory = viewModelFactory { initializer { ConfigViewModel(cloud) } })
    val flags by vm.flags.collectAsState()
    val busy by vm.busy.collectAsState()
    val problem by vm.problem.collectAsState()
    val note by vm.note.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Remote config", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        Text("Switches the customer app reads. They only download; nothing is sent about the person. Everything is off until you turn it on.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        when (val f = flags) {
            Loadable.Loading -> Loading("switches")
            is Loadable.Failed -> Note("Couldn't load the switches", f.message, error = true)
            is Loadable.Loaded -> {
                FlagPanel("Maintenance mode", "Shows a card on Home saying online features are paused. The app still works offline.", f.value[FlagIds.MAINTENANCE], FlagIds.MAINTENANCE, withText = true, withNumber = false, busy = busy, onSave = vm::save)
                FlagPanel("Notice", "A short message on Home, like \"Workshop closed on Friday\".", f.value[FlagIds.NOTICE], FlagIds.NOTICE, withText = true, withNumber = false, busy = busy, onSave = vm::save)
                FlagPanel("Minimum version", "Phones below this version code are asked to update. Use the version code (like 16 for 0.3.5).", f.value[FlagIds.MIN_VERSION], FlagIds.MIN_VERSION, withText = false, withNumber = true, busy = busy, onSave = vm::save)
            }
        }
        problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        note?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun FlagPanel(title: String, help: String, flag: StudioFlag?, id: String, withText: Boolean, withNumber: Boolean, busy: Boolean, onSave: (String, Boolean, String?, Int?) -> Unit) {
    var enabled by remember(flag) { mutableStateOf(flag?.enabled ?: false) }
    var text by remember(flag) { mutableStateOf(flag?.text.orEmpty()) }
    var number by remember(flag) { mutableStateOf(flag?.value?.toString().orEmpty()) }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = enabled, onCheckedChange = { enabled = it }, enabled = !busy)
            }
            if (withText) OutlinedTextField(text, { text = it.take(300) }, label = { Text("Text shown to customers") }, modifier = Modifier.fillMaxWidth(), enabled = !busy, minLines = 2)
            if (withNumber) OutlinedTextField(number, { number = it.filter(Char::isDigit).take(6) }, label = { Text("Version code") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            FilledTonalButton(enabled = !busy, onClick = { onSave(id, enabled, if (withText) text else null, if (withNumber) number.toIntOrNull() else null) }) { Text("Save") }
        }
    }
}

// ─────────────────────────────── Labs ───────────────────────────────

class LabsViewModel(cloud: StudioCloud) : ViewModel() {
    private val repo = LabsRepository(cloud)
    val projects: StateFlow<Loadable<List<StudioLabsProject>>> = repo.projects().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)
    /** Null: the list. "": a new project. Otherwise the id being edited. */
    val editing = MutableStateFlow<String?>(null)
    private var newId = repo.newId()
    private val saver = Saver(viewModelScope)
    val busy get() = saver.busy
    val problem get() = saver.problem
    fun edit(id: String?) { editing.value = id; saver.problem.value = null; if (id == "") newId = repo.newId() }
    fun save(existingId: String?, p: StudioLabsProject, onSaved: () -> Unit) = saver.run(onOk = onSaved) { repo.save(existingId ?: newId, p) }
    fun delete(id: String, onDone: () -> Unit) = saver.run(onOk = onDone) { repo.delete(id) }
}

@Composable
fun LabsScreen(cloud: StudioCloud) {
    val vm: LabsViewModel = viewModel(factory = viewModelFactory { initializer { LabsViewModel(cloud) } })
    val editing by vm.editing.collectAsState()
    val projects by vm.projects.collectAsState()
    BackHandler(enabled = editing != null) { vm.edit(null) }
    val forward = rememberStudioTransition(true)
    val backward = rememberStudioTransition(false)
    AnimatedContent(targetState = editing, transitionSpec = { if (targetState != null) forward else backward }, label = "labs") { e ->
        if (e != null) LabsEditor(vm, (projects as? Loadable.Loaded)?.value?.firstOrNull { it.id == e }) else LabsList(vm, projects)
    }
}

@Composable
private fun LabsList(vm: LabsViewModel, projects: Loadable<List<StudioLabsProject>>) {
    Column(Modifier.fillMaxSize()) {
        Header("Labs", onNew = { vm.edit("") })
        Text("Projects shown in Woodimension Labs in the customer app. Only published ones are visible.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        when (projects) {
            Loadable.Loading -> Loading("Labs")
            is Loadable.Failed -> Note("Couldn't load Labs", projects.message, error = true)
            is Loadable.Loaded -> if (projects.value.isEmpty()) {
                Note("No online projects", "The app shows its built-in projects until you publish your own with New.")
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(projects.value, key = { it.id }) { p ->
                        ListCard(Icons.Rounded.Science, seed = p.id.hashCode(), onClick = { vm.edit(p.id) }) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    AssistChip(onClick = {}, label = { Text(if (p.published) p.status else "Draft") })
                                }
                                Text(p.summary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabsEditor(vm: LabsViewModel, existing: StudioLabsProject?) {
    val busy by vm.busy.collectAsState()
    val problem by vm.problem.collectAsState()
    val key = existing?.id
    var title by remember(key) { mutableStateOf(existing?.title.orEmpty()) }
    var summary by remember(key) { mutableStateOf(existing?.summary.orEmpty()) }
    var details by remember(key) { mutableStateOf(existing?.details.orEmpty()) }
    var status by remember(key) { mutableStateOf(existing?.status ?: "Planned") }
    var order by remember(key) { mutableStateOf((existing?.sortOrder ?: 0).toString()) }
    var published by remember(key) { mutableStateOf(existing?.published ?: false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBackButton(onClick = { vm.edit(null) }, label = "Back to Labs")
            Text(if (existing == null) "New project" else "Edit project", style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(title, { title = it.take(80) }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(summary, { summary = it.take(200) }, label = { Text("Short summary (up to 200)") }, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(details, { details = it.take(1500) }, label = { Text("Details") }, minLines = 4, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        Text("Stage", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(LabsStatuses) { s -> FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) }, enabled = !busy) } }
        OutlinedTextField(order, { order = it.filter { c -> c.isDigit() || c == '-' }.take(5) }, label = { Text("Order in the list (lowest first)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(published, { published = it }, enabled = !busy); Text("Published (visible in the customer app)") }
        problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (busy) CircularProgressIndicator(Modifier.semantics { contentDescription = "Saving" })
        Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            vm.save(existing?.id, StudioLabsProject(existing?.id.orEmpty(), title, summary, details, status, order.toIntOrNull() ?: 0, published)) { vm.edit(null) }
        }) { Text("Save") }
        if (existing != null) OutlinedButton(enabled = !busy, onClick = { vm.delete(existing.id) { vm.edit(null) } }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
    }
}

// ─────────────────────────────── Releases ───────────────────────────────

class ReleasesViewModel(cloud: StudioCloud) : ViewModel() {
    private val repo = ReleasesRepository(cloud)
    val releases = MutableStateFlow<Loadable<List<GithubRelease>>>(Loadable.Loading)
    private val saver = Saver(viewModelScope)
    val busy get() = saver.busy
    val problem get() = saver.problem
    val note get() = saver.note
    init { load() }
    fun load() {
        releases.value = Loadable.Loading
        viewModelScope.launch { releases.value = repo.list().fold({ Loadable.Loaded(it) }, { Loadable.Failed(it.message.orEmpty()) }) }
    }
    fun announce(name: String, code: Int, notes: String, min: Int) =
        saver.run("Published. Customers see a card on Home when they open the app.") { repo.announce(name, code, notes, min) }
    fun withdraw() = saver.run("Taken down.") { repo.withdraw() }
}

@Composable
fun ReleasesScreen(cloud: StudioCloud) {
    val vm: ReleasesViewModel = viewModel(factory = viewModelFactory { initializer { ReleasesViewModel(cloud) } })
    val releases by vm.releases.collectAsState()
    val busy by vm.busy.collectAsState()
    val problem by vm.problem.collectAsState()
    val note by vm.note.collectAsState()
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var min by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Releases", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tell customers about a new version", style = MaterialTheme.typography.titleMedium)
                Text("Shows a card on Home in the customer app. Publish it once the version is out on GitHub. The APKs themselves are published separately.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(name, { name = it.take(20) }, label = { Text("Version, like 0.4.0") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it.filter(Char::isDigit).take(6) }, label = { Text("Version code") }, singleLine = true, modifier = Modifier.weight(1f), enabled = !busy, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(min, { min = it.filter(Char::isDigit).take(6) }, label = { Text("Lowest allowed") }, singleLine = true, modifier = Modifier.weight(1f), enabled = !busy, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                OutlinedTextField(notes, { notes = it.take(1000) }, label = { Text("What's new (short)") }, minLines = 3, modifier = Modifier.fillMaxWidth(), enabled = !busy)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !busy, onClick = { vm.announce(name, code.toIntOrNull() ?: 0, notes, min.toIntOrNull() ?: 0) }) { Text("Publish notice") }
                    OutlinedButton(enabled = !busy, onClick = vm::withdraw) { Text("Take down") }
                }
                problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                note?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
        }
        Text("Published on GitHub", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
        when (val r = releases) {
            Loadable.Loading -> Loading("releases")
            is Loadable.Failed -> { Note("Couldn't load releases", r.message, error = true); OutlinedButton(onClick = vm::load) { Text("Try again") } }
            is Loadable.Loaded -> r.value.take(12).forEach { rel ->
                ListCard(if (rel.isStudio) Icons.Rounded.Construction else Icons.Rounded.LocalShipping, seed = rel.tag.hashCode()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(rel.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            AssistChip(onClick = {}, label = { Text(if (rel.isStudio) "Studio" else "App") })
                        }
                        Text(listOf(rel.tag, rel.date).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                        Text(rel.files.joinToString(", ").ifEmpty { "No files" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────── Cloud monitor ───────────────────────────────

class MonitorViewModel(cloud: StudioCloud) : ViewModel() {
    private val repo = StatsRepository(cloud)
    val stats: StateFlow<Loadable<StudioStats?>> = repo.stats().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)
    private val saver = Saver(viewModelScope)
    val busy get() = saver.busy
    val problem get() = saver.problem
    fun refresh() = saver.run { repo.refresh() }
}

@Composable
fun MonitorScreen(cloud: StudioCloud) {
    val vm: MonitorViewModel = viewModel(factory = viewModelFactory { initializer { MonitorViewModel(cloud) } })
    val stats by vm.stats.collectAsState()
    val busy by vm.busy.collectAsState()
    val problem by vm.problem.collectAsState()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Cloud monitor", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        Text("Totals about Woodimension's own records, worked out once a day. Nothing here measures what a customer does.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        when (val s = stats) {
            Loadable.Loading -> Loading("stats")
            is Loadable.Failed -> Note("Couldn't load the totals", s.message, error = true)
            is Loadable.Loaded -> {
                val st = s.value
                if (st == null) {
                    Note("No totals yet", "They're worked out once a day. Tap Update now to see them straight away.")
                } else {
                    fun n(key: String) = (st.counts[key] ?: 0).toString()
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ColorTile(n("ordersPending"), "Orders waiting", Icons.Rounded.Inbox, Modifier.weight(1f).fillMaxHeight(), colors.primaryContainer, colors.onPrimaryContainer, OrganicShapes.Cookie)
                        ColorTile(n("supportOpen"), "Open conversations", Icons.Rounded.Forum, Modifier.weight(1f).fillMaxHeight(), colors.secondaryContainer, colors.onSecondaryContainer, OrganicShapes.Flower)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ColorTile(n("ordersInProduction"), "In production", Icons.Rounded.Construction, Modifier.weight(1f).fillMaxHeight(), colors.tertiaryContainer, colors.onTertiaryContainer, OrganicShapes.Clover8Leaf)
                        ColorTile(n("ordersDone"), "Orders done", Icons.Rounded.TaskAlt, Modifier.weight(1f).fillMaxHeight(), colors.surfaceVariant, colors.onSurfaceVariant, OrganicShapes.Sunny)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ColorTile(n("productsPublished"), "Products live", Icons.Rounded.Inventory2, Modifier.weight(1f).fillMaxHeight(), colors.primaryContainer, colors.onPrimaryContainer, OrganicShapes.Flower)
                        ColorTile("${n("codesRegistered")} / ${n("codesMade")}", "Codes registered", Icons.Rounded.BugReport, Modifier.weight(1f).fillMaxHeight(), colors.secondaryContainer, colors.onSecondaryContainer, OrganicShapes.Cookie)
                    }
                    Text("Orders in total: ${n("ordersTotal")} · News live: ${n("newsPublished")} · Polls: ${n("polls")}", style = MaterialTheme.typography.bodyMedium)
                    Text("Updated ${at(st.atMillis)}", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
            }
        }
        problem?.let { Text(it, color = colors.error) }
        FilledTonalButton(enabled = !busy, onClick = vm::refresh) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("  Update now")
        }
        Text("Usage and cost", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
        Text("Live usage and billing are on Google's own pages. Your budget alert is €5 a month.", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://console.firebase.google.com/project/woodimension/usage"))) }) { Text("Firebase usage") }
            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://console.cloud.google.com/billing"))) }) { Text("Billing") }
        }
    }
}

/** The Cloud monitor's totals on the Overview (Customise overview). */
@Composable
fun MonitorSummary(cloud: StudioCloud, onOpen: () -> Unit) {
    val vm: MonitorViewModel = viewModel(factory = viewModelFactory { initializer { MonitorViewModel(cloud) } })
    val stats by vm.stats.collectAsState()
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (val s = stats) {
            Loadable.Loading -> Loading("stats")
            is Loadable.Failed -> Note("Couldn't load the totals", s.message, error = true)
            is Loadable.Loaded -> {
                val st = s.value
                if (st == null) Note("No totals yet", "They're worked out once a day. Open the Cloud monitor and tap Update now.")
                else {
                    fun n(key: String) = (st.counts[key] ?: 0).toString()
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ColorTile(n("supportOpen"), "Open conversations", Icons.Rounded.Forum, Modifier.weight(1f).fillMaxHeight(), colors.secondaryContainer, colors.onSecondaryContainer, OrganicShapes.Flower)
                        ColorTile(n("productsPublished"), "Products live", Icons.Rounded.Inventory2, Modifier.weight(1f).fillMaxHeight(), colors.primaryContainer, colors.onPrimaryContainer, OrganicShapes.Cookie)
                    }
                    Text("Codes registered: ${n("codesRegistered")} of ${n("codesMade")} · News live: ${n("newsPublished")}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        TextButton(onClick = onOpen) { Text("Open the Cloud monitor") }
    }
}

@Composable
private fun Loading(what: String) = Row(Modifier.fillMaxWidth().padding(32.dp), horizontalArrangement = Arrangement.Center) {
    CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading $what" })
}
