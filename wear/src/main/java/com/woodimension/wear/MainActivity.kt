package com.woodimension.wear

import android.os.Bundle
import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.woodimension.shared.watch.WatchLink
import com.woodimension.shared.watch.WatchOrder
import com.woodimension.shared.watch.WatchOrderGroup
import com.woodimension.shared.watch.WatchPiece
import com.woodimension.shared.watch.WatchSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WoodimensionWatch() }
    }
}

private val WatchColors = Colors(
    primary = Color(0xFFE0BE94),
    primaryVariant = Color(0xFFB98F62),
    secondary = Color(0xFFA9CC9A),
    onPrimary = Color(0xFF2A1C0E),
    onSecondary = Color(0xFF14240F),
)

@Composable
fun WoodimensionWatch() {
    val context = LocalContext.current
    val store = remember { WatchStore.get(context) }
    val state by store.state.collectAsStateWithLifecycle()
    MaterialTheme(colors = WatchColors) {
        if (!state.paired) {
            PairScreen(state)
        } else {
            LaunchedEffect(state.pairedPhone) {
                PhoneLink.refreshPhoneName(context)
                PhoneLink.requestSync(context)
            }
            val snapshot = state.snapshot
            val nav = rememberSwipeDismissableNavController()
            SwipeDismissableNavHost(navController = nav, startDestination = "home") {
                composable("home") { HomeScreen(state, onOpen = { nav.navigate(it) }) }
                composable("orders") { OrdersScreen(snapshot?.orders.orEmpty()) { nav.navigate("order/$it") } }
                composable("order/{i}") { entry ->
                    snapshot?.orders?.getOrNull(entry.arguments?.getString("i")?.toIntOrNull() ?: -1)?.let { order ->
                        OrderScreen(order) { nav.navigate("qr/${entry.arguments?.getString("i")}") }
                    }
                }
                composable("qr/{i}") { entry ->
                    snapshot?.orders?.getOrNull(entry.arguments?.getString("i")?.toIntOrNull() ?: -1)?.pickupCode?.let { PickupCodeScreen(it) }
                }
                composable("pieces") { PiecesScreen(snapshot?.pieces.orEmpty()) { nav.navigate("piece/$it") } }
                composable("piece/{i}") { entry ->
                    snapshot?.pieces?.getOrNull(entry.arguments?.getString("i")?.toIntOrNull() ?: -1)?.let { PieceScreen(it) }
                }
                composable("news") { NewsScreen(snapshot) }
                composable("settings") { SettingsScreen(state) { nav.popBackStack("home", inclusive = false) } }
            }
        }
    }
}

/** A scrolling watch screen with the time on top and a scroll indicator. */
@Composable
private fun WatchList(content: ScalingLazyListScope.() -> Unit) {
    val listState = rememberScalingLazyListState()
    Scaffold(
        timeText = { TimeText() },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

@Composable
private fun Heading(text: String) {
    ListHeader { Text(text, modifier = Modifier.semantics { heading() }, textAlign = TextAlign.Center) }
}

@Composable
private fun Paragraph(text: String, color: Color = MaterialTheme.colors.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.body2, color = color, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
}

@Composable
private fun PairScreen(state: WatchState) {
    val context = LocalContext.current
    // Shows a code straight away, and a new one when it gets too old.
    LaunchedEffect(Unit) {
        while (true) {
            WatchStore.get(context).ensureCode()
            delay(15_000)
        }
    }
    WatchList {
        item { Icon(Icons.Rounded.Watch, contentDescription = null, tint = MaterialTheme.colors.primary) }
        item { Heading("Pair with your phone") }
        item {
            val code = state.code.orEmpty()
            Text(
                WatchLink.spaced(code),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.primary,
                modifier = Modifier.semantics { contentDescription = "Pairing code " + code.toList().joinToString(" ") },
            )
        }
        item { Paragraph("On your phone, open Woodimension › Profile › Wear OS watch, and type this code.") }
        item { Paragraph("Your orders, collection and news then come straight from your phone. Nothing goes through Woodimension.") }
    }
}

@Composable
private fun HomeScreen(state: WatchState, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot = state.snapshot
    var syncNote by remember { mutableStateOf<String?>(null) }
    WatchList {
        item { Heading(if (snapshot?.demo == true) "Woodimension demo" else "Woodimension") }
        if (snapshot == null) {
            item { Paragraph("Waiting for your phone. Open Woodimension on it, or tap Sync now.") }
        } else {
            snapshot.updates.forEach { note ->
                item {
                    Card(onClick = { onOpen("news") }, modifier = Modifier.fillMaxWidth()) {
                        Text(note, style = MaterialTheme.typography.body2)
                    }
                }
            }
            snapshot.headline?.let { order ->
                item {
                    Card(onClick = { onOpen("order/${snapshot.orders.indexOf(order)}") }, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(order.group.label, style = MaterialTheme.typography.caption1, color = MaterialTheme.colors.primary)
                            Text(order.name, style = MaterialTheme.typography.title3, maxLines = 2)
                            Text(order.status, style = MaterialTheme.typography.body2, color = MaterialTheme.colors.onSurfaceVariant)
                        }
                    }
                }
            }
            item { NavChip("My orders", countText(snapshot.orders.size, "order", "orders"), Icons.Rounded.Workspaces) { onOpen("orders") } }
            item { NavChip("My collection", countText(snapshot.pieces.size, "piece", "pieces"), Icons.Rounded.Inventory2) { onOpen("pieces") } }
            item { NavChip("News", if (snapshot.news.isEmpty()) "Nothing new" else "${snapshot.news.size} from Woodimension", Icons.Rounded.Newspaper) { onOpen("news") } }
        }
        item {
            Chip(
                onClick = {
                    syncNote = "Asking your phone…"
                    scope.launch { syncNote = if (PhoneLink.requestSync(context)) "Asked your phone for the latest" else "Can't reach your phone right now" }
                },
                label = { Text("Sync now") },
                secondaryLabel = { Text(syncNote ?: updatedText(state.receivedAt)) },
                icon = { Icon(Icons.Rounded.Sync, contentDescription = null) },
                colors = ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item { NavChip("Watch and phone", state.phoneName.ifBlank { "Paired" }, Icons.Rounded.Watch, secondary = true) { onOpen("settings") } }
    }
}

@Composable
private fun NavChip(label: String, detail: String, icon: ImageVector, secondary: Boolean = false, onClick: () -> Unit) {
    Chip(
        onClick = onClick,
        label = { Text(label) },
        secondaryLabel = { Text(detail) },
        icon = { Icon(icon, contentDescription = null) },
        colors = if (secondary) ChipDefaults.secondaryChipColors() else ChipDefaults.primaryChipColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun OrdersScreen(orders: List<WatchOrder>, onOpen: (Int) -> Unit) {
    WatchList {
        item { Heading("My orders") }
        if (orders.isEmpty()) item { Paragraph("No orders yet. Design something in Woodimension on your phone.") }
        // Ready to collect first, then what's in progress, then the rest; each newest first.
        val order = listOf(WatchOrderGroup.Ready, WatchOrderGroup.Active, WatchOrderGroup.Waiting, WatchOrderGroup.Done, WatchOrderGroup.Closed)
        val sorted = orders.withIndex().sortedWith(compareBy<IndexedValue<WatchOrder>> { order.indexOf(it.value.group) }.thenByDescending { it.value.updatedAt })
        items(sorted) { (index, o) ->
            Chip(
                onClick = { onOpen(index) },
                label = { Text(o.name, maxLines = 2) },
                secondaryLabel = { Text(if (o.group == WatchOrderGroup.Ready) "Ready to collect" else o.status, maxLines = 1) },
                icon = if (o.pickupCode != null) ({ Icon(Icons.Rounded.QrCode2, contentDescription = null) }) else null,
                colors = if (o.group == WatchOrderGroup.Done || o.group == WatchOrderGroup.Closed) ChipDefaults.secondaryChipColors() else ChipDefaults.primaryChipColors(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun OrderScreen(order: WatchOrder, onShowCode: () -> Unit) {
    WatchList {
        item { Text(order.group.label, style = MaterialTheme.typography.caption1, color = MaterialTheme.colors.primary) }
        item { Text(order.name, style = MaterialTheme.typography.title3, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }) }
        item { StepBar(order) }
        item { Paragraph("${order.status}\nStep ${order.step} of ${order.steps}", MaterialTheme.colors.onSurface) }
        if (order.message.isNotBlank()) item {
            Card(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("From Woodimension", style = MaterialTheme.typography.caption1, color = MaterialTheme.colors.primary)
                    Text(order.message, style = MaterialTheme.typography.body2)
                }
            }
        }
        if (order.pickupCode != null) item {
            Chip(
                onClick = onShowCode,
                label = { Text("Show pickup code") },
                icon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item { Paragraph(order.reference) }
    }
}

/** The order's progress as a row of segments, one per stage. */
@Composable
private fun StepBar(order: WatchOrder) {
    val done = MaterialTheme.colors.primary
    val todo = MaterialTheme.colors.onSurface.copy(alpha = 0.2f)
    val stopped = order.group == WatchOrderGroup.Closed
    Canvas(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(6.dp)
            .semantics { contentDescription = "Step ${order.step} of ${order.steps}" },
    ) {
        val steps = order.steps.coerceAtLeast(1)
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (steps - 1)) / steps
        for (i in 0 until steps) {
            val color = if (i < order.step) (if (stopped) todo.copy(alpha = 0.5f) else done) else todo
            drawRoundRect(color, topLeft = Offset(i * (w + gap), 0f), size = Size(w, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
        }
    }
}

/** The pickup QR code: the order reference only, black on white so scanners read it easily. */
@Composable
private fun PickupCodeScreen(contents: String) {
    val modules = remember(contents) { qrModules(contents) }
    Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(150.dp).semantics { contentDescription = "Pickup QR code for $contents" }) {
            // Whole pixels per square, so no hairline seams appear between them (scanners prefer crisp edges).
            val cell = kotlin.math.floor(size.width / modules.size)
            val start = kotlin.math.floor((size.width - cell * modules.size) / 2)
            modules.forEachIndexed { y, row ->
                row.forEachIndexed { x, dark ->
                    if (dark) drawRect(Color.Black, topLeft = Offset(start + x * cell, start + y * cell), size = Size(cell, cell))
                }
            }
        }
    }
}

private fun qrModules(text: String): List<BooleanArray> {
    val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 2, EncodeHintType.CHARACTER_SET to "UTF-8")
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
    return (0 until matrix.height).map { y -> BooleanArray(matrix.width) { x -> matrix[x, y] } }
}

@Composable
private fun PiecesScreen(pieces: List<WatchPiece>, onOpen: (Int) -> Unit) {
    WatchList {
        item { Heading("My collection") }
        if (pieces.isEmpty()) item { Paragraph("No pieces yet. Register one with its certificate code in Woodimension on your phone.") }
        val sorted = pieces.withIndex().sortedWith(compareByDescending<IndexedValue<WatchPiece>> { it.value.favourite }.thenByDescending { it.value.registeredAt })
        items(sorted) { (index, p) ->
            Chip(
                onClick = { onOpen(index) },
                label = { Text((if (p.favourite) "★ " else "") + p.name, maxLines = 2) },
                secondaryLabel = { Text("${p.wood} ${p.kind.lowercase()}", maxLines = 1) },
                colors = ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PieceScreen(piece: WatchPiece) {
    WatchList {
        item { Text("Woodimension Passport", style = MaterialTheme.typography.caption1, color = MaterialTheme.colors.primary) }
        item { Text(piece.name, style = MaterialTheme.typography.title3, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }) }
        if (piece.sample) item { Paragraph("Sample piece") }
        item { Fact("Product", piece.kind) }
        item { Fact("Wood", piece.wood) }
        if (piece.serial.isNotBlank()) item { Fact("Serial number", piece.serial) }
        if (piece.made.isNotBlank()) item { Fact("Made", piece.made) }
        if (piece.registeredAt > 0) item { Fact("Registered", DateUtils.formatDateTime(LocalContext.current, piece.registeredAt, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR)) }
        if (piece.personalisation.isNotBlank()) item { Fact("Engraving", piece.personalisation) }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.caption2, color = MaterialTheme.colors.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.body1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun NewsScreen(snapshot: WatchSnapshot?) {
    var open by remember { mutableStateOf<Int?>(null) }
    WatchList {
        item { Heading("News") }
        snapshot?.updates?.forEach { note ->
            item {
                Card(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text(note, style = MaterialTheme.typography.body2) }
            }
        }
        val news = snapshot?.news.orEmpty()
        if (news.isEmpty() && snapshot?.updates.isNullOrEmpty()) item { Paragraph("Nothing new from Woodimension.") }
        news.forEachIndexed { i, n ->
            item {
                Card(onClick = { open = if (open == i) null else i }, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        if (n.tag.isNotBlank()) Text(n.tag, style = MaterialTheme.typography.caption2, color = MaterialTheme.colors.primary)
                        Text(n.title, style = MaterialTheme.typography.title3)
                        Text(n.summary, style = MaterialTheme.typography.body2, maxLines = if (open == i) Int.MAX_VALUE else 2, color = MaterialTheme.colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(state: WatchState, onForgotten: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }
    WatchList {
        item { Heading("Watch and phone") }
        item { Fact("Paired with", state.phoneName.ifBlank { "Your phone" }) }
        item { Fact("Last copy", updatedText(state.receivedAt)) }
        item { Paragraph("This watch keeps a read-only copy from your phone. Nothing is sent to Woodimension.") }
        item {
            Chip(
                onClick = {
                    if (!confirm) confirm = true else scope.launch { PhoneLink.forget(context); onForgotten() }
                },
                label = { Text(if (confirm) "Tap again to forget" else "Forget this phone") },
                secondaryLabel = { Text("Wipes the copy on this watch") },
                icon = { Icon(Icons.Rounded.LinkOff, contentDescription = null) },
                colors = ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item { Paragraph("Woodimension for Wear OS ${BuildInfo.version(context)}") }
    }
}

private object BuildInfo {
    fun version(context: android.content.Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
}

private fun countText(n: Int, one: String, many: String) = if (n == 0) "None yet" else "$n ${if (n == 1) one else many}"

private fun updatedText(at: Long): String = when {
    at <= 0 -> "Not synced yet"
    System.currentTimeMillis() - at < DateUtils.MINUTE_IN_MILLIS -> "Updated just now"
    else -> "Updated " + DateUtils.getRelativeTimeSpanString(at, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString().replaceFirstChar { it.lowercase() }
}
