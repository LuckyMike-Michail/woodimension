package com.woodimension.studio.ui

import com.woodimension.studio.ui.components.RoundBackButton
import com.woodimension.studio.ui.components.SectionBack
import androidx.compose.ui.semantics.heading
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.woodimension.studio.ui.components.rememberStudioTransition
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Campaign
import com.woodimension.studio.ui.components.ListCard
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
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
import com.woodimension.shared.NewsDraft
import com.woodimension.shared.PollDraft
import com.woodimension.shared.PollRules
import com.woodimension.shared.ProductCategoryIds
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.CodesRepository
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.data.NewsRepository
import com.woodimension.studio.data.OrdersRepository
import com.woodimension.studio.data.PollsRepository
import com.woodimension.studio.data.SaveResult
import com.woodimension.studio.data.StudioNews
import com.woodimension.studio.data.StudioPoll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private val Zone: ZoneId get() = ZoneId.systemDefault()
private fun LocalDate.at9() = atTime(LocalTime.of(9, 0)).atZone(Zone).toInstant().toEpochMilli()
private fun LocalDate.endOfDay() = atTime(LocalTime.of(23, 59)).atZone(Zone).toInstant().toEpochMilli()
private fun showDate(millis: Long): String = OrdersRepository.showIrishDate(java.time.Instant.ofEpochMilli(millis).atZone(Zone).toLocalDate().toString())
private fun parseDate(text: String): LocalDate? = OrdersRepository.parseIrishDate(text)?.let(LocalDate::parse)

@Composable
internal fun Header(title: String, onNew: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionBack()
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).semantics { heading() })
        if (onNew != null) FilledTonalButton(onClick = onNew) { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)); Text("  New") }
    }
}

@Composable
internal fun Note(title: String, text: String, error: Boolean = false) {
    Card(Modifier.fillMaxWidth().padding(16.dp), colors = if (error) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer) else CardDefaults.cardColors()) {
        Column(Modifier.padding(16.dp)) { Text(title, style = MaterialTheme.typography.titleMedium); Text(text) }
    }
}

@Composable
private fun Loading(what: String) = Row(Modifier.fillMaxWidth().padding(32.dp), horizontalArrangement = Arrangement.Center) {
    CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading $what" })
}

// ─────────────────────────────── News ───────────────────────────────

class NewsViewModel(cloud: StudioCloud) : ViewModel() {
    private val repo = NewsRepository(cloud)
    val posts: StateFlow<Loadable<List<StudioNews>>> = repo.posts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)
    private val _editing = MutableStateFlow<String?>(null)
    val editing: StateFlow<String?> = _editing.asStateFlow()
    private var newId = repo.newId()
    val currentNewId get() = newId
    private val _problem = MutableStateFlow<String?>(null)
    val problem: StateFlow<String?> = _problem.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    fun edit(id: String?) { _editing.value = id; _problem.value = null; if (id == "") newId = repo.newId() }

    private fun run(onOk: () -> Unit = {}, block: suspend () -> SaveResult) {
        if (_busy.value) return
        _busy.value = true; _problem.value = null
        viewModelScope.launch {
            when (val r = block()) { is SaveResult.Saved -> { _busy.value = false; onOk() }; is SaveResult.Problem -> { _busy.value = false; _problem.value = r.message } }
        }
    }
    fun save(existing: StudioNews?, draft: NewsDraft, publishAt: Long?, onSaved: () -> Unit) =
        run(onSaved) { repo.save(existing?.id ?: newId, existing == null, draft, publishAt, System.currentTimeMillis()) }
    fun unpublish(p: StudioNews) = run { repo.unpublish(p.id) }
    fun delete(p: StudioNews, onDone: () -> Unit) = run(onDone) { repo.delete(p.id) }
}

@Composable
fun NewsScreen(cloud: StudioCloud) {
    val vm: NewsViewModel = viewModel(factory = viewModelFactory { initializer { NewsViewModel(cloud) } })
    val editing by vm.editing.collectAsState()
    val posts by vm.posts.collectAsState()
    BackHandler(enabled = editing != null) { vm.edit(null) }
    val forward = rememberStudioTransition(forward = true)
    val backward = rememberStudioTransition(forward = false)
    AnimatedContent(targetState = editing, transitionSpec = { if (targetState != null) forward else backward }, label = "news") { e ->
        if (e != null) NewsEditor(vm, (posts as? Loadable.Loaded)?.value?.firstOrNull { it.id == e }) else NewsList(vm, posts)
    }
}

@Composable
private fun NewsList(vm: NewsViewModel, posts: Loadable<List<StudioNews>>) {
    Column(Modifier.fillMaxSize()) {
        Header("News", onNew = { vm.edit("") })
        when (posts) {
            Loadable.Loading -> Loading("news")
            is Loadable.Failed -> Note("Couldn't load news", posts.message, error = true)
            is Loadable.Loaded -> if (posts.value.isEmpty()) {
                Note("No news yet", "Write a post with New. Published posts appear in the customer app and on the web; drafts stay private.")
            } else {
                val now = System.currentTimeMillis()
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(posts.value, key = { it.id }) { p ->
                        ListCard(Icons.Rounded.Campaign, seed = p.id.hashCode(), onClick = { vm.edit(p.id) }) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    AssistChip(onClick = {}, label = { Text(when { !p.published -> "Draft"; p.isScheduled(now) -> "Scheduled"; else -> "Live" }) })
                                }
                                Text(
                                    listOfNotNull(p.tag, if (p.featured) "Featured" else null, p.publishAtMillis?.takeIf { p.published }?.let { showDate(it) },
                                        if (p.sendPush) (if (p.pushed) "Notification sent" else "Notification when live") else null).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(p.summary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class When(val label: String) { Draft("Save as draft"), Now("Publish now"), Later("Schedule") }

@Composable
private fun NewsEditor(vm: NewsViewModel, existing: StudioNews?) {
    val busy by vm.busy.collectAsState()
    val problem by vm.problem.collectAsState()
    val key = existing?.id
    var title by remember(key) { mutableStateOf(existing?.title ?: "") }
    var tag by remember(key) { mutableStateOf(existing?.tag ?: "Update") }
    var summary by remember(key) { mutableStateOf(existing?.summary ?: "") }
    var body by remember(key) { mutableStateOf(existing?.body ?: "") }
    var featured by remember(key) { mutableStateOf(existing?.featured ?: false) }
    var push by remember(key) { mutableStateOf(existing?.sendPush ?: false) }
    var whenTo by remember(key) { mutableStateOf(if (existing?.published == true) When.Now else When.Draft) }
    var date by remember(key) { mutableStateOf("") }
    var local by remember { mutableStateOf<String?>(null) }
    val pushLocked = existing?.pushed == true

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBackButton(onClick = { vm.edit(null) }, label = "Back to news")
            Text(if (existing == null) "New post" else "Edit post", style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(tag, { tag = it }, label = { Text("Tag, like Update or Workshop") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(summary, { summary = it }, label = { Text("One-line summary (up to 160)") }, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(body, { body = it }, label = { Text("Post") }, minLines = 6, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(featured, { featured = it }, enabled = !busy); Text("Feature this post at the top") }
        Text("When", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(When.entries.toList()) { w -> FilterChip(selected = whenTo == w, onClick = { whenTo = w }, label = { Text(w.label) }, enabled = !busy) }
        }
        if (whenTo == When.Later) {
            OutlinedTextField(date, { date = it }, label = { Text("Date, like 12-12-2026 (goes live at 09:00)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        if (whenTo != When.Draft) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(push && !pushLocked, { push = it }, enabled = !busy && !pushLocked)
                Text(if (pushLocked) "A notification was already sent for this post" else "Also send a notification to customers who allow news")
            }
        }
        (local ?: problem)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (busy) CircularProgressIndicator(Modifier.semantics { contentDescription = "Saving" })
        Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            val now = System.currentTimeMillis()
            val at: Long? = when (whenTo) { When.Draft -> null; When.Now -> now; When.Later -> parseDate(date)?.at9() }
            local = if (whenTo == When.Later && at == null) "Enter the date like 12-12-2026 (day-month-year)." else null
            if (local == null) vm.save(existing, NewsDraft(title, tag, summary, body, featured, sendPush = push && whenTo != When.Draft), at) { vm.edit(null) }
        }) { Text(whenTo.label) }
        if (existing != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existing.published) OutlinedButton(enabled = !busy, onClick = { vm.unpublish(existing) }) { Text("Take down (back to draft)") }
                OutlinedButton(enabled = !busy, onClick = { vm.delete(existing) { vm.edit(null) } }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

// ─────────────────────────────── Polls ───────────────────────────────

class PollsViewModel(cloud: StudioCloud) : ViewModel() {
    private val repo = PollsRepository(cloud)
    val polls: StateFlow<Loadable<List<StudioPoll>>> = repo.polls().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)
    private val _creating = MutableStateFlow(false)
    val creating: StateFlow<Boolean> = _creating.asStateFlow()
    fun setCreating(v: Boolean) { _creating.value = v; _problem.value = null }
    private val _problem = MutableStateFlow<String?>(null)
    val problem: StateFlow<String?> = _problem.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun run(onOk: () -> Unit = {}, block: suspend () -> SaveResult) {
        if (_busy.value) return
        _busy.value = true; _problem.value = null
        viewModelScope.launch {
            when (val r = block()) { is SaveResult.Saved -> { _busy.value = false; onOk() }; is SaveResult.Problem -> { _busy.value = false; _problem.value = r.message } }
        }
    }
    fun create(draft: PollDraft, onDone: () -> Unit) = run(onDone) { repo.create(repo.newId(), draft, System.currentTimeMillis()) }
    fun publishResults(p: StudioPoll) = run { repo.publishResults(p.id) }
}

@Composable
fun PollsScreen(cloud: StudioCloud) {
    val vm: PollsViewModel = viewModel(factory = viewModelFactory { initializer { PollsViewModel(cloud) } })
    val creating by vm.creating.collectAsState()
    val polls by vm.polls.collectAsState()
    val problem by vm.problem.collectAsState()
    BackHandler(enabled = creating) { vm.setCreating(false) }
    val forward = rememberStudioTransition(forward = true)
    val backward = rememberStudioTransition(forward = false)
    AnimatedContent(targetState = creating, transitionSpec = { if (targetState) forward else backward }, label = "polls") { isCreating ->
    if (isCreating) PollEditor(vm) else Column(Modifier.fillMaxSize()) {
        Header("Polls", onNew = { vm.setCreating(true) })
        problem?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp)) }
        when (val p = polls) {
            Loadable.Loading -> Loading("polls")
            is Loadable.Failed -> Note("Couldn't load polls", p.message, error = true)
            is Loadable.Loaded -> if (p.value.isEmpty()) Note("No polls yet", "Ask customers something with New. They vote once each, anonymously, and you choose when to show the results.")
            else {
                val now = System.currentTimeMillis()
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(p.value, key = { it.id }) { poll -> PollCard(vm, poll, now) }
                }
            }
        }
    }
    }
}

@Composable
private fun PollCard(vm: PollsViewModel, poll: StudioPoll, now: Long) {
    val busy by vm.busy.collectAsState()
    ListCard(Icons.Rounded.HowToVote, seed = poll.id.hashCode()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(poll.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                AssistChip(onClick = {}, label = { Text(if (poll.isOpen(now)) "Open" else "Closed") })
            }
            Text("${if (poll.isOpen(now)) "Closes" else "Closed"} ${showDate(poll.closesAtMillis)} · ${poll.total} vote${if (poll.total == 1L) "" else "s"} · " +
                if (poll.resultsPublished) "Results shown to customers" else "Results hidden from customers", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            poll.options.forEach { (id, label) ->
                val n = poll.counts[id] ?: 0
                Text("$label: $n" + if (poll.total > 0) " (${n * 100 / poll.total}%)" else "")
            }
            if (!poll.resultsPublished) {
                FilledTonalButton(enabled = !busy, onClick = { vm.publishResults(poll) }) { Text(if (poll.isOpen(now)) "Show results now" else "Show results to customers") }
                if (poll.isOpen(now)) Text("Results are a snapshot of today's votes. Publish again after it closes for the final numbers.", style = MaterialTheme.typography.bodySmall)
            } else {
                OutlinedButton(enabled = !busy, onClick = { vm.publishResults(poll) }) { Text("Update shown results") }
            }
        }
    }
}

@Composable
private fun PollEditor(vm: PollsViewModel) {
    val busy by vm.busy.collectAsState()
    val problem by vm.problem.collectAsState()
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf(PollRules.topics.first()) }
    var options by remember { mutableStateOf(listOf("", "")) }
    var closes by remember { mutableStateOf("") }
    var push by remember { mutableStateOf(false) }
    var local by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBackButton(onClick = { vm.setCreating(false) }, label = "Back to polls")
            Text("New poll", style = MaterialTheme.typography.headlineSmall)
        }
        Text("A poll can't be edited once customers can vote, so check it before you create it.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(title, { title = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(description, { description = it }, label = { Text("More detail (optional)") }, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        Text("About", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PollRules.topics) { t -> FilterChip(selected = topic == t, onClick = { topic = t }, label = { Text(t.replace(Regex("([a-z])([A-Z])"), "$1 $2")) }, enabled = !busy) }
        }
        Text("Options", style = MaterialTheme.typography.labelLarge)
        options.forEachIndexed { i, o ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(o, { v -> options = options.toMutableList().also { it[i] = v } }, label = { Text("Option ${i + 1}") }, singleLine = true, modifier = Modifier.weight(1f), enabled = !busy)
                if (options.size > PollRules.MIN_OPTIONS) TextButtonRemove { options = options.filterIndexed { j, _ -> j != i } }
            }
        }
        if (options.size < PollRules.MAX_OPTIONS) OutlinedButton(enabled = !busy, onClick = { options = options + "" }) { Text("Add option") }
        OutlinedTextField(closes, { closes = it }, label = { Text("Closes on, like 20-12-2026") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(push, { push = it }, enabled = !busy); Text("Send a notification to customers who allow polls") }
        (local ?: problem)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (busy) CircularProgressIndicator(Modifier.semantics { contentDescription = "Saving" })
        Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            val end = parseDate(closes)?.endOfDay()
            local = if (end == null) "Enter the closing date like 20-12-2026 (day-month-year)." else null
            if (local == null) vm.create(PollDraft(title, description, topic, options, end, push)) { vm.setCreating(false) }
        }) { Text("Create poll") }
    }
}

@Composable
private fun TextButtonRemove(onClick: () -> Unit) = androidx.compose.material3.TextButton(onClick = onClick) { Text("Remove") }

// ─────────────────────────────── Passport & codes ───────────────────────────────

class CodesViewModel(cloud: StudioCloud) : ViewModel() {
    private val repo = CodesRepository(cloud)
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _codes = MutableStateFlow<List<com.woodimension.studio.data.NewCode>>(emptyList())
    val codes: StateFlow<List<com.woodimension.studio.data.NewCode>> = _codes.asStateFlow()
    private val _problem = MutableStateFlow<String?>(null)
    val problem: StateFlow<String?> = _problem.asStateFlow()
    private val _stats = MutableStateFlow<Pair<Int, Int>?>(null)
    val stats: StateFlow<Pair<Int, Int>?> = _stats.asStateFlow()
    fun refreshStats() { viewModelScope.launch { _stats.value = repo.stats() } }
    fun create(categoryId: String, count: Int, name: String, batch: String, woodId: String) {
        if (_busy.value) return
        _busy.value = true; _problem.value = null; _codes.value = emptyList()
        viewModelScope.launch {
            repo.create(categoryId, count, name, batch, woodId).fold(
                onSuccess = { _codes.value = it }, onFailure = { _problem.value = it.message },
            )
            _busy.value = false
            refreshStats()
        }
    }
    fun clearCodes() { _codes.value = emptyList() }
}

@Composable
fun CodesScreen(cloud: StudioCloud) {
    val vm: CodesViewModel = viewModel(factory = viewModelFactory { initializer { CodesViewModel(cloud) } })
    val busy by vm.busy.collectAsState()
    val codes by vm.codes.collectAsState()
    val problem by vm.problem.collectAsState()
    val stats by vm.stats.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.refreshStats() }
    var category by remember { mutableStateOf("keychain") }
    var count by remember { mutableStateOf("10") }
    var wood by remember { mutableStateOf("birch") }
    var name by remember { mutableStateOf("") }
    var batch by remember { mutableStateOf("") }
    var local by remember { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(CodesTab.Make) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Passport & codes", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        CodesTabs(tab) { tab = it }
        if (tab == CodesTab.Find) { FindPieceTab(cloud); return@Column }
        if (tab == CodesTab.Gifts) { GiftsTab(cloud); return@Column }
        Text("Make certificate codes to print and put with your products. Customers type a code in the app to register that product, and each code works once.", style = MaterialTheme.typography.bodyMedium)
        stats?.let { (total, claimed) -> Text("$total code${if (total == 1) "" else "s"} made · $claimed registered", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Text("Product type", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ProductCategoryIds) { (id, label) -> FilterChip(selected = category == id, onClick = { category = id }, label = { Text(label) }, enabled = !busy) }
        }
        Text("Wood", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(WoodChoices) { w -> FilterChip(selected = wood == w, onClick = { wood = w }, label = { Text(w.replaceFirstChar(Char::uppercase)) }, enabled = !busy) }
        }
        OutlinedTextField(name, { name = it }, label = { Text("Product name on the certificate (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(batch, { batch = it }, label = { Text("Batch note, like Christmas fair (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(count, { count = it }, label = { Text("How many (1 to 200)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        (local ?: problem)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (busy) CircularProgressIndicator(Modifier.semantics { contentDescription = "Making codes" })
        Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            val n = count.trim().toIntOrNull()
            local = if (n == null || n !in 1..200) "Choose a number from 1 to 200." else null
            if (local == null) vm.create(category, n!!, name, batch, wood)
        }) { Text("Make codes") }

        if (codes.isNotEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${codes.size} new code${if (codes.size == 1) "" else "s"}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Copy or share them now. For safety Woodimension keeps only a scrambled version, so these can't be shown again. " +
                            "Print each code with its serial number: the code is private (the customer types it to register), the serial is public " +
                            "(it goes on the passport and the NFC tag).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    codes.forEach { c ->
                        Column {
                            Text(c.code, style = MaterialTheme.typography.bodyLarge)
                            c.serial?.let { Text("Serial $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                    FilledTonalButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, codes.joinToString("\n") { it.line }) }
                        context.startActivity(Intent.createChooser(send, "Share codes"))
                    }) { Text("Share or copy") }
                    OutlinedButton(onClick = vm::clearCodes) { Text("I've saved them, hide") }
                }
            }
        }
    }
}
