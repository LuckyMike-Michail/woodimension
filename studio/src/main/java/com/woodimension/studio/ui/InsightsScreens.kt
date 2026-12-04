package com.woodimension.studio.ui

import com.woodimension.studio.ui.components.RoundBackButton
import com.woodimension.studio.ui.components.SectionBack
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.AuditEntry
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.data.SaveResult
import com.woodimension.studio.data.SecurityRepository
import com.woodimension.studio.data.StaffList
import com.woodimension.studio.data.StudioTrends
import com.woodimension.studio.data.TrendPeriod
import com.woodimension.studio.data.TrendsRepository
import com.woodimension.studio.ui.components.ColorTile
import com.woodimension.studio.ui.components.OrganicShapes
import com.woodimension.studio.ui.components.SectionTitle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val IrishLocale: Locale = Locale.Builder().setLanguage("en").setRegion("IE").build()
private val DayMonth = DateTimeFormatter.ofPattern("d MMM", IrishLocale)
private val MonthYear = DateTimeFormatter.ofPattern("MMM yyyy", IrishLocale)
private val WhenShort = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(IrishLocale).withZone(ZoneId.systemDefault())
private fun whenText(millis: Long?) = millis?.let { WhenShort.format(Instant.ofEpochMilli(it)) } ?: ""
internal fun weekLabel(start: String): String = runCatching { DayMonth.format(LocalDate.parse(start)) }.getOrDefault(start)
internal fun monthLabel(start: String): String = runCatching { MonthYear.format(YearMonth.parse(start)) }.getOrDefault(start)
internal fun daysText(d: Double?): String = when {
    d == null -> "–"
    d < 1.0 -> "Under a day"
    d == 1.0 -> "1 day"
    d % 1.0 == 0.0 -> "${d.toInt()} days"
    else -> "${"%.1f".format(IrishLocale, d)} days"
}

/**
 * The two chart colours, checked with the colour-blind validator (light against Studio's #FAF0E2 surface, dark against
 * #1B130E): copper for requests, blue for finished orders. Never used for text; labels stay in the text colours.
 */
private object ChartColours {
    val RequestsLight = Color(0xFFA0522D); val FinishedLight = Color(0xFF1F78B4)
    val RequestsDark = Color(0xFFD9814F); val FinishedDark = Color(0xFF3FA9D9)
}

// ─────────────────────────────── Analytics (trends) ───────────────────────────────

class AnalyticsViewModel(cloud: StudioCloud) : ViewModel() {
    private val repo = TrendsRepository(cloud)
    val trends: StateFlow<Loadable<StudioTrends?>> = repo.trends().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)
    val busy = MutableStateFlow(false)
    val problem = MutableStateFlow<String?>(null)
    fun refresh() {
        if (busy.value) return
        busy.value = true; problem.value = null
        viewModelScope.launch {
            (repo.refresh() as? SaveResult.Problem)?.let { problem.value = it.message }
            busy.value = false
        }
    }
}

@Composable
fun AnalyticsScreen(cloud: StudioCloud) {
    val vm: AnalyticsViewModel = viewModel(factory = viewModelFactory { initializer { AnalyticsViewModel(cloud) } })
    val trends by vm.trends.collectAsState()
    val busy by vm.busy.collectAsState()
    val problem by vm.problem.collectAsState()
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Analytics", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        Text(
            "Trends from Woodimension's own orders: when requests came in, when they were finished, and which products are asked for. " +
                "Nothing here tracks what a customer does, and nobody is named.",
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
        )
        when (val t = trends) {
            Loadable.Loading -> Row(Modifier.fillMaxWidth().padding(32.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading trends" })
            }
            is Loadable.Failed -> Note("Couldn't load the trends", t.message, error = true)
            is Loadable.Loaded -> {
                val tr = t.value
                if (tr == null) Note("No trends yet", "They're worked out once a day with the Cloud monitor's totals. Tap Update now to see them straight away.")
                else TrendsBody(tr)
            }
        }
        problem?.let { Text(it, color = colors.error) }
        FilledTonalButton(enabled = !busy, onClick = vm::refresh) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp).semantics { contentDescription = "Updating" }, strokeWidth = 2.dp)
            else Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("  Update now")
        }
    }
}

/** Analytics on the Overview (Customise overview): the two finishing times and the weekly chart. */
@Composable
fun AnalyticsSummary(cloud: StudioCloud, onOpen: () -> Unit) {
    val vm: AnalyticsViewModel = viewModel(factory = viewModelFactory { initializer { AnalyticsViewModel(cloud) } })
    val trends by vm.trends.collectAsState()
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (val t = trends) {
            Loadable.Loading -> Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading trends" })
            }
            is Loadable.Failed -> Note("Couldn't load the trends", t.message, error = true)
            is Loadable.Loaded -> {
                val tr = t.value
                if (tr == null) Note("No trends yet", "They're worked out once a day. Open Analytics and tap Update now to see them straight away.")
                else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ColorTile(daysText(tr.averageDays), "Average time to finish", Icons.Rounded.Timer, Modifier.weight(1f).fillMaxHeight(), colors.primaryContainer, colors.onPrimaryContainer, OrganicShapes.Cookie)
                        ColorTile(daysText(tr.medianDays), "Typical (median)", Icons.Rounded.Schedule, Modifier.weight(1f).fillMaxHeight(), colors.secondaryContainer, colors.onSecondaryContainer, OrganicShapes.Flower)
                    }
                    WeeklyChart(tr.weeks)
                }
            }
        }
        TextButton(onClick = onOpen) { Text("Open Analytics") }
    }
}

@Composable
private fun TrendsBody(tr: StudioTrends) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ColorTile(daysText(tr.averageDays), "Average time to finish", Icons.Rounded.Timer, Modifier.weight(1f).fillMaxHeight(), colors.primaryContainer, colors.onPrimaryContainer, OrganicShapes.Cookie)
        ColorTile(daysText(tr.medianDays), "Typical (median)", Icons.Rounded.Schedule, Modifier.weight(1f).fillMaxHeight(), colors.secondaryContainer, colors.onSecondaryContainer, OrganicShapes.Flower)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ColorTile(tr.finished.toString(), "Finished", Icons.Rounded.TaskAlt, Modifier.weight(1f).fillMaxHeight(), colors.tertiaryContainer, colors.onTertiaryContainer, OrganicShapes.Clover8Leaf)
        ColorTile("${tr.declined + tr.cancelled}", "Declined or cancelled", Icons.Rounded.Block, Modifier.weight(1f).fillMaxHeight(), colors.surfaceVariant, colors.onSurfaceVariant, OrganicShapes.Sunny)
    }
    Text("Still open: ${tr.open} · Declined: ${tr.declined} · Cancelled: ${tr.cancelled}", style = MaterialTheme.typography.bodyMedium)

    SectionTitle("Last 12 weeks")
    WeeklyChart(tr.weeks)

    SectionTitle("By month")
    PeriodTable(tr.months.reversed().take(12), ::monthLabel)

    SectionTitle("Most requested")
    if (tr.topProducts.isEmpty()) Text("No requests yet.", style = MaterialTheme.typography.bodyMedium)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val max = tr.topProducts.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
            tr.topProducts.forEachIndexed { i, p ->
                Column(Modifier.semantics(mergeDescendants = true) { contentDescription = "${i + 1}. ${p.name}: ${p.count} requests" }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(p.count.toString(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    }
                    // One series, so no legend: the heading names it.
                    Box(Modifier.fillMaxWidth().height(8.dp).padding(top = 2.dp)) {
                        Box(Modifier.fillMaxWidth(p.count / max.toFloat()).fillMaxHeight().background(colors.primary, RoundedCornerShape(4.dp)))
                    }
                }
            }
        }
    }
    Text("Updated ${whenText(tr.atMillis)}", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
}

/** Requests and finished orders per week: thin paired bars on one axis, a legend, tap a week to read its numbers. */
@Composable
private fun WeeklyChart(weeks: List<TrendPeriod>) {
    if (weeks.isEmpty()) return
    val dark = isSystemInDarkTheme() || MaterialTheme.colorScheme.background.luminance() < 0.3f
    val requestsColour = if (dark) ChartColours.RequestsDark else ChartColours.RequestsLight
    val finishedColour = if (dark) ChartColours.FinishedDark else ChartColours.FinishedLight
    val grid = MaterialTheme.colorScheme.outlineVariant
    val selectedBand = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    var selected by remember(weeks) { mutableStateOf(weeks.lastIndex) }
    val max = weeks.maxOf { maxOf(it.requests, it.finished) }.coerceAtLeast(1)
    val summary = weeks.joinToString("; ") { "week of ${weekLabel(it.start)}: ${it.requests} requests, ${it.finished} finished" }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendKey(requestsColour, "Requests")
                LegendKey(finishedColour, "Finished")
                Text("Most in a week: $max", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            val w = weeks[selected]
            Text(
                "Week of ${weekLabel(w.start)}: ${w.requests} ${if (w.requests == 1) "request" else "requests"}, ${w.finished} finished",
                style = MaterialTheme.typography.titleSmall,
            )
            Canvas(
                Modifier.fillMaxWidth().height(160.dp)
                    .semantics { contentDescription = "Chart of the last 12 weeks. $summary" }
                    .pointerInput(weeks) {
                        detectTapGestures { pos -> selected = (pos.x / (size.width / weeks.size.toFloat())).toInt().coerceIn(0, weeks.lastIndex) }
                    },
            ) {
                val slot = size.width / weeks.size
                val bar = minOf(slot * 0.3f, 10.dp.toPx())
                val gap = 2.dp.toPx()
                val base = size.height - 1.dp.toPx()
                drawRect(selectedBand, topLeft = Offset(slot * selected, 0f), size = Size(slot, size.height))
                drawLine(grid, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx()) // the "most in a week" line
                weeks.forEachIndexed { i, wk ->
                    val centre = slot * i + slot / 2
                    roundedTopBar(requestsColour, centre - gap / 2 - bar, bar, base, base * wk.requests / max)
                    roundedTopBar(finishedColour, centre + gap / 2, bar, base, base * wk.finished / max)
                }
                drawLine(grid, Offset(0f, base), Offset(size.width, base), strokeWidth = 1.dp.toPx())
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(weekLabel(weeks.first().start), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("This week", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    // The same numbers as a table, for reading exactly or with a screen reader.
    PeriodTable(weeks.reversed(), { "Week of ${weekLabel(it)}" })
}

private fun DrawScope.roundedTopBar(colour: Color, left: Float, width: Float, base: Float, height: Float) {
    if (height <= 0f) return
    val r = minOf(4.dp.toPx(), width / 2, height)
    val top = base - height
    val path = Path().apply {
        moveTo(left, base)
        lineTo(left, top + r)
        quadraticTo(left, top, left + r, top)
        lineTo(left + width - r, top)
        quadraticTo(left + width, top, left + width, top + r)
        lineTo(left + width, base)
        close()
    }
    drawPath(path, colour)
}

@Composable
private fun LegendKey(colour: Color, label: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Box(Modifier.size(12.dp).background(colour, RoundedCornerShape(3.dp)))
    Text(label, style = MaterialTheme.typography.labelLarge)
}

@Composable
private fun PeriodTable(rows: List<TrendPeriod>, label: (String) -> String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text("Period", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text("Requests", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.75f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                Text("Finished", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.75f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            rows.forEach { r ->
                HorizontalDivider()
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        .semantics(mergeDescendants = true) { contentDescription = "${label(r.start)}: ${r.requests} requests, ${r.finished} finished" },
                ) {
                    Text(label(r.start), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(r.requests.toString(), style = MaterialTheme.typography.bodyMedium, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.75f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    Text(r.finished.toString(), style = MaterialTheme.typography.bodyMedium, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.75f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
            }
        }
    }
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

// ─────────────────────────────── Security ───────────────────────────────

class SecurityViewModel(private val cloud: StudioCloud) : ViewModel() {
    private val repo = SecurityRepository(cloud)
    val staff = MutableStateFlow<Loadable<StaffList>>(Loadable.Loading)
    val appCheck = MutableStateFlow<Result<Unit>?>(null)
    val secret = MutableStateFlow<String?>(null)
    val actions: StateFlow<Loadable<List<AuditEntry>>> = repo.recentActions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)

    fun load(context: Context) {
        staff.value = Loadable.Loading
        viewModelScope.launch { staff.value = repo.staff() }
        viewModelScope.launch {
            appCheck.value = null
            appCheck.value = cloud.appCheckWorks()
            secret.value = cloud.appCheckSecret(context)
        }
    }
}

@Composable
fun SecurityScreen(cloud: StudioCloud) {
    val vm: SecurityViewModel = viewModel(factory = viewModelFactory { initializer { SecurityViewModel(cloud) } })
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.load(context.applicationContext) }
    val staff by vm.staff.collectAsState()
    val appCheck by vm.appCheck.collectAsState()
    val secret by vm.secret.collectAsState()
    val actions by vm.actions.collectAsState()
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Security", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        Text("Who has staff access, whether this phone passes App Check, and the latest staff actions.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)

        SectionTitle("Staff accounts")
        when (val s = staff) {
            Loadable.Loading -> CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading staff accounts" })
            is Loadable.Failed -> Note("Couldn't load the staff list", s.message, error = true)
            is Loadable.Loaded -> {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        s.value.staff.forEach { m ->
                            Column(Modifier.semantics(mergeDescendants = true) {}) {
                                Text(m.email ?: m.name ?: m.uid, style = MaterialTheme.typography.titleMedium)
                                Text("Last signed in: ${m.lastSignIn?.let { runCatching { whenText(Instant.parse(it).toEpochMilli()) }.getOrNull() } ?: "never"}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                        }
                        Text(
                            if (s.value.staff.size == 1) "Only one account has staff access. That's expected while you're the only staff member."
                            else "${s.value.staff.size} accounts have staff access. If you don't recognise one, sign out everywhere and ask Claude to remove its staff access.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Text(
                    if (s.value.appCheckEnforced) "Staff actions require App Check: only registered Studio phones can make them."
                    else "Staff actions don't require App Check yet. They are switched on once this phone is registered (below).",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        SectionTitle("App Check on this phone")
        if (!cloud.usesAppCheck) {
            Text("Not used here: this build talks to the local test emulators.", style = MaterialTheme.typography.bodyMedium)
        } else {
            when (val a = appCheck) {
                null -> CircularProgressIndicator(Modifier.semantics { contentDescription = "Checking App Check" })
                else -> if (a.isSuccess) {
                    Text("This phone is registered and passes App Check.", style = MaterialTheme.typography.bodyLarge)
                } else {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("This phone isn't registered yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "In the Firebase console open App Check, then the Woodimension Studio app, ⋮ > Manage debug tokens, and add this phone's secret. " +
                                    "Keep it private: anyone with it could pass App Check as this phone (they'd still need your staff sign-in).",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (secret != null) {
                                OutlinedButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("App Check secret", secret).apply {
                                        description.extras = android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
                                    })
                                }) { Text("Copy this phone's secret") }
                            } else {
                                Text("The secret appears here after the first check. Open this screen again in a moment.", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://console.firebase.google.com/project/woodimension/appcheck/apps"))) }) {
                                Text("Open App Check in the console")
                            }
                            OutlinedButton(onClick = { vm.load(context.applicationContext) }) { Text("Check again") }
                        }
                    }
                }
            }
        }

        SectionTitle("Latest staff actions")
        when (val a = actions) {
            Loadable.Loading -> CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading staff actions" })
            is Loadable.Failed -> Note("Couldn't load staff actions", a.message, error = true)
            is Loadable.Loaded -> if (a.value.isEmpty()) Text("Nothing yet.", style = MaterialTheme.typography.bodyMedium) else Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    a.value.forEachIndexed { i, e ->
                        if (i > 0) HorizontalDivider()
                        Column(Modifier.padding(vertical = 8.dp).semantics(mergeDescendants = true) {}) {
                            Text(
                                if (e.action == "order.status") "${e.orderId ?: "Order"}: ${statusWords(e.from)} → ${statusWords(e.to)}" else e.action,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(whenText(e.atMillis), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private fun statusWords(s: String?): String = s?.replace('_', ' ')?.replaceFirstChar { it.uppercase() } ?: "–"
