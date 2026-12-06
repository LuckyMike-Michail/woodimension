package com.woodimension.wear

import androidx.compose.ui.graphics.asComposePath
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.foundation.layout.height
import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Animation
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.dynamicColorScheme
import androidx.wear.compose.material3.lazy.transformedHeight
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

// ─────────────────────────────── pairing ───────────────────────────────

@Composable
fun PairScreen(state: WatchState) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        while (true) {
            WatchStore.get(context).ensureCode()
            delay(15_000)
        }
    }
    val code = state.code.orEmpty()
    ListScreen { spec ->
        item {
            // A slow ring breathing around the watch icon while the watch waits for the phone.
            val reduce = LocalWatchReduceMotion.current
            val t = rememberInfiniteTransition(label = "pairWait")
            val sweep by t.animateFloat(0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "pairSweep")
            val primary = MaterialTheme.colorScheme.primary
            Box(Modifier.size(56.dp).transformedHeight(this, spec), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(primary.copy(alpha = 0.25f), 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                    if (!reduce) drawArc(primary, sweep - 90f, 70f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                Icon(Icons.Rounded.Watch, contentDescription = null, tint = primary)
            }
        }
        item { Header(spec, "Pair with your phone") }
        item {
            // The digits drop in one by one whenever a new code appears.
            Row(
                Modifier.transformedHeight(this, spec).semantics { contentDescription = "Pairing code " + code.toList().joinToString(" ") },
                horizontalArrangement = Arrangement.Center,
            ) {
                WatchLink.spaced(code).forEachIndexed { i, ch -> CodeDigit(ch, i, code) }
            }
        }
        item { Paragraph(spec, "On your phone, open Woodimension › Profile › Wear OS watch, and type this code.") }
        item { Paragraph(spec, "Your orders, collection and news then come straight from your phone. Nothing goes through Woodimension.") }
    }
}

@Composable
private fun CodeDigit(ch: Char, index: Int, code: String) {
    val reduce = LocalWatchReduceMotion.current
    val motion = LocalWatchMotion.current
    val y = remember(code) { Animatable(if (reduce) 0f else -18f) }
    val a = remember(code) { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(code) {
        if (reduce) return@LaunchedEffect
        delay(index * 70L)
        launch { a.animateTo(1f, tween(220)) }
        y.animateTo(0f, motion.spring(0.5f, 400f))
    }
    Text(
        ch.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.graphicsLayer { translationY = y.value.dp.toPx(); alpha = a.value },
    )
}

// ─────────────────────────────── home ───────────────────────────────

@Composable
fun HomeScreen(state: WatchState, onOpen: (String) -> Unit, onRing: (RingDestination) -> Unit) {
    val context = LocalContext.current
    val store = remember { WatchStore.get(context) }
    val readySeen by store.readySeen.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snapshot = state.snapshot
    var syncing by remember { mutableStateOf(false) }
    var syncNote by remember { mutableStateOf<String?>(null) }
    ListScreen(RingDestination.Home, onRing) { spec ->
        item { Header(spec, if (snapshot?.demo == true) "Woodimension demo" else "Woodimension") }
        item { SyncBadge(state.receivedAt, modifier = Modifier.transformedHeight(this, spec)) }
        if (snapshot == null) {
            item { Paragraph(spec, "Waiting for your phone. Open Woodimension on it, or tap Sync now.") }
        } else {
            // Newly ready: a card that pops in with a buzz, once per order.
            snapshot.orders.withIndex().firstOrNull { it.value.group == WatchOrderGroup.Ready && it.value.pickupCode != null && it.value.reference !in readySeen }?.let { (i, o) ->
                item {
                    ReadyCard(o, spec, onShowCode = { store.markReadySeen(o.reference); onOpen("qr/$i") }, onDismiss = { store.markReadySeen(o.reference) })
                }
            }
            // Something ready to collect: the pickup code is one tap away, and gently pulses.
            snapshot.orders.withIndex().firstOrNull { it.value.group == WatchOrderGroup.Ready && it.value.pickupCode != null && it.value.reference in readySeen }?.let { (i, o) ->
                item {
                    val pulse = pulseScale()
                    WatchButton(
                        spec, "Pickup code", o.name, Icons.Rounded.QrCode2, ButtonDefaults.buttonColors(),
                        modifier = Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse },
                    ) { onOpen("qr/$i") }
                }
            }
            snapshot.headline?.let { order ->
                item { HeadlineCard(order, spec) { onOpen("order/${snapshot.orders.indexOf(order)}") } }
            }
            snapshot.updates.forEach { note ->
                item {
                    Card(border = LocalWatchBorder.current, onClick = { onRing(RingDestination.News) }, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
            item { WatchButton(spec, "My orders", countText(countUp(snapshot.orders.size), "order", "orders"), Icons.Rounded.Workspaces) { onRing(RingDestination.Orders) } }
            item { WatchButton(spec, "My collection", countText(countUp(snapshot.pieces.size), "piece", "pieces"), Icons.Rounded.Inventory2) { onRing(RingDestination.Collection) } }
            item { WatchButton(spec, "News", if (snapshot.news.isEmpty()) "Nothing new" else "${countUp(snapshot.news.size)} from Woodimension", Icons.Rounded.Newspaper) { onRing(RingDestination.News) } }
        }
        item {
            val reduce = LocalWatchReduceMotion.current
            val t = rememberInfiniteTransition(label = "sync")
            val turn by t.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "syncTurn")
            WatchButton(
                spec, "Sync now", syncNote ?: rememberUpdatedText(state.receivedAt), colors = ButtonDefaults.outlinedButtonColors(),
                iconContent = { Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.graphicsLayer { rotationZ = if (syncing && !reduce) turn else 0f }) },
            ) {
                syncing = true
                syncNote = "Asking your phone…"
                scope.launch {
                    val ok = PhoneLink.requestSync(context)
                    syncNote = if (ok) "Asked your phone for the latest" else "Can't reach your phone right now"
                    delay(1500)
                    syncing = false
                }
            }
        }
    }
}

/** "Your piece is ready!": pops in with a buzz the first time an order is ready to collect. */
@Composable
private fun androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope.ReadyCard(
    order: WatchOrder,
    spec: androidx.wear.compose.material3.lazy.TransformationSpec,
    onShowCode: () -> Unit,
    onDismiss: () -> Unit,
) {
    val reduce = LocalWatchReduceMotion.current
    val motion = LocalWatchMotion.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val pop = remember(order.reference) { androidx.compose.animation.core.Animatable(if (reduce) 1f else 0.6f) }
    LaunchedEffect(order.reference) {
        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        if (!reduce) pop.animateTo(1f, motion.spring(0.4f, 260f))
    }
    // One column in one list slot: the card, then its "Got it".
    androidx.compose.foundation.layout.Column(
        Modifier.fillMaxWidth().transformedHeight(this, spec).graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(border = LocalWatchBorder.current, 
            onClick = onShowCode,
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text("Your piece is ready!", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimary)
            Text(order.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimary)
            Text("Tap for your pickup code", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
        }
        androidx.wear.compose.material3.TextButton(onClick = onDismiss) { Text("Got it") }
    }
}

/** "Updated …", which briefly lights up with a tick whenever a fresh copy arrives. */
@Composable
private fun SyncBadge(receivedAt: Long, modifier: Modifier = Modifier) {
    var flash by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(receivedAt) {
        if (first) { first = false; return@LaunchedEffect }
        flash = true
        delay(2500)
        flash = false
    }
    val reduce = LocalWatchReduceMotion.current
    val scale by animateFloatAsState(if (flash && !reduce) 1.12f else 1f, watchSpring(0.4f), label = "syncFlash")
    val color = if (flash) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (flash) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(rememberUpdatedText(receivedAt), style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope.HeadlineCard(order: WatchOrder, spec: androidx.wear.compose.material3.lazy.TransformationSpec, onClick: () -> Unit) {
    val reduce = LocalWatchReduceMotion.current
    val progress = remember { Animatable(if (reduce) order.step / order.steps.coerceAtLeast(1).toFloat() else 0f) }
    LaunchedEffect(order.step) { progress.animateTo(order.step / order.steps.coerceAtLeast(1).toFloat(), if (reduce) tween(0) else tween(900)) }
    Card(border = LocalWatchBorder.current, onClick = onClick, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { progress.value }, strokeWidth = 4.dp, modifier = Modifier.fillMaxSize())
                Text("${order.step}/${order.steps}", style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(order.group.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(order.name, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                Text(order.status, style = MaterialTheme.typography.bodyExtraSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

// ─────────────────────────────── orders ───────────────────────────────

@Composable
fun OrdersScreen(orders: List<WatchOrder>, onOpen: (Int) -> Unit, onRing: (RingDestination) -> Unit) {
    ListScreen(RingDestination.Orders, onRing) { spec ->
        item { Header(spec, "My orders") }
        if (orders.isEmpty()) item { Paragraph(spec, "No orders yet. Design something in Woodimension on your phone.") }
        val groups = listOf(WatchOrderGroup.Ready, WatchOrderGroup.Active, WatchOrderGroup.Waiting, WatchOrderGroup.Done, WatchOrderGroup.Closed)
        groups.forEach { g ->
            val inGroup = orders.withIndex().filter { it.value.group == g }.sortedByDescending { it.value.updatedAt }
            if (inGroup.isNotEmpty()) {
                item { Text(g.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.transformedHeight(this, spec)) }
                inGroup.forEach { (i, o) ->
                    item {
                        val ended = g == WatchOrderGroup.Done || g == WatchOrderGroup.Closed
                        WatchButton(
                            spec, o.name, if (g == WatchOrderGroup.Ready) "Ready to collect" else o.status,
                            icon = if (o.pickupCode != null) Icons.Rounded.QrCode2 else null,
                            colors = if (ended) ButtonDefaults.outlinedButtonColors() else ButtonDefaults.filledTonalButtonColors(),
                        ) { onOpen(i) }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderScreen(order: WatchOrder, onShowCode: () -> Unit) {
    ListScreen { spec ->
        item { Text(order.group.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.transformedHeight(this, spec)) }
        item { Text(order.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.transformedHeight(this, spec).semantics { heading() }) }
        order.design?.let { json -> item { DesignPreview(json, Modifier.transformedHeight(this, spec)) } }
        item { StepBar(order.step, order.steps, stopped = order.group == WatchOrderGroup.Closed, modifier = Modifier.transformedHeight(this, spec).padding(horizontal = 14.dp)) }
        item { Paragraph(spec, "${order.status}\nStep ${order.step} of ${order.steps}", MaterialTheme.colorScheme.onSurface) }
        if (order.pickupCode != null) item {
            val pulse = pulseScale()
            WatchButton(spec, "Show pickup code", "Scan it at the counter", Icons.Rounded.QrCode2, ButtonDefaults.buttonColors(),
                modifier = Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse }) { onShowCode() }
        }
        if (order.message.isNotBlank()) item {
            Card(border = LocalWatchBorder.current, onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
                Text("From Woodimension", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(order.message, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (order.timeline.isNotEmpty()) {
            item { Text("History", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.transformedHeight(this, spec)) }
            order.timeline.asReversed().forEach { event ->
                item {
                    Card(border = LocalWatchBorder.current, onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
                        Text(event.label, style = MaterialTheme.typography.bodySmall)
                        Text(historyDate(event.at), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (event.message.isNotBlank()) Text(event.message, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        item { Paragraph(spec, order.reference) }
    }
}

/** "5 Dec, 19:58" (today: "Today, 19:58"). */
fun historyDate(at: Long): String {
    if (at <= 0) return ""
    val zone = java.time.ZoneId.systemDefault()
    val time = java.time.Instant.ofEpochMilli(at).atZone(zone)
    val today = java.time.LocalDate.now(zone)
    val clock = time.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
    return when (time.toLocalDate()) {
        today -> "Today, $clock"
        today.minusDays(1) -> "Yesterday, $clock"
        else -> time.format(java.time.format.DateTimeFormatter.ofPattern("d MMM, HH:mm", java.util.Locale.getDefault()))
    }
}

/**
 * The design, drawn small: the piece in birch with its hole, and the engraving, from the same shared design code as
 * the phone's preview and Studio's laser files, in the same bundled engraving fonts.
 */
@Composable
fun DesignPreview(json: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val resolver = androidx.compose.ui.platform.LocalFontFamilyResolver.current
    val design = remember(json) { runCatching { com.woodimension.app.data.model.DesignWire.fromJson(org.json.JSONObject(json)) }.getOrNull() } ?: return
    val art = remember(design) {
        runCatching {
            com.woodimension.designkit.EngravingFiles.art(
                design, measurer, com.woodimension.app.ui.studio.EngravingFonts.family(design.font, context.assets), resolver,
            )
        }.getOrNull()
    } ?: return
    val outline = remember(art) { art.cut.firstOrNull()?.asComposePath() }
    val holes = remember(art) { art.cut.drop(1).map { it.asComposePath() } }
    val engrave = remember(art) { art.engrave.map { it.asComposePath() } }
    val background = MaterialTheme.colorScheme.background
    androidx.compose.foundation.Canvas(
        modifier
            .fillMaxWidth()
            .height(84.dp)
            .semantics { contentDescription = "Your design: ${design.shape.displayName.lowercase()}" + if (design.text.isNotBlank()) ", engraved \"${design.text}\"" else "" },
    ) {
        val scale = minOf(size.width * 0.8f / art.widthMm, size.height / art.heightMm)
        val dx = (size.width - art.widthMm * scale) / 2f
        val dy = (size.height - art.heightMm * scale) / 2f
        translate(dx, dy) {
            scale(scale, scale, androidx.compose.ui.geometry.Offset.Zero) {
                outline?.let { drawPath(it, androidx.compose.ui.graphics.Color(0xFFE8D2B0)) }
                engrave.forEach { drawPath(it, androidx.compose.ui.graphics.Color(0xFF5C3A1E)) }
                holes.forEach { drawPath(it, background) }
            }
        }
    }
}

/** The pickup QR code, black on white, at full brightness with the screen kept on. */
@Composable
fun PickupCodeScreen(contents: String, reference: String) {
    KeepBrightAndAwake()
    val modules = remember(contents) { qrModules(contents) }
    val reduce = LocalWatchReduceMotion.current
    val motion = LocalWatchMotion.current
    val appear = remember { Animatable(if (reduce) 1f else 0.85f) }
    LaunchedEffect(Unit) { if (!reduce) appear.animateTo(1f, motion.spring(0.55f, androidx.compose.animation.core.Spring.StiffnessMedium)) }
    Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(146.dp).graphicsLayer { scaleX = appear.value; scaleY = appear.value }.semantics { contentDescription = "Pickup QR code for $reference" }) {
                // Whole pixels per square, so no hairline seams appear between them.
                val cell = kotlin.math.floor(size.width / modules.size)
                val start = kotlin.math.floor((size.width - cell * modules.size) / 2)
                modules.forEachIndexed { y, row ->
                    row.forEachIndexed { x, dark -> if (dark) drawRect(Color.Black, Offset(start + x * cell, start + y * cell), Size(cell, cell)) }
                }
            }
            Text(reference, color = Color.Black, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private fun qrModules(text: String): List<BooleanArray> {
    val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 2, EncodeHintType.CHARACTER_SET to "UTF-8")
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
    return (0 until matrix.height).map { y -> BooleanArray(matrix.width) { x -> matrix[x, y] } }
}

// ─────────────────────────────── collection ───────────────────────────────

@Composable
fun PiecesScreen(pieces: List<WatchPiece>, onOpen: (Int) -> Unit, onRing: (RingDestination) -> Unit) {
    ListScreen(RingDestination.Collection, onRing) { spec ->
        item { Header(spec, "My collection") }
        if (pieces.isEmpty()) item { Paragraph(spec, "No pieces yet. Register one with its certificate code in Woodimension on your phone.") }
        pieces.withIndex().sortedWith(compareByDescending<IndexedValue<WatchPiece>> { it.value.favourite }.thenByDescending { it.value.registeredAt }).forEach { (i, p) ->
            item {
                WatchButton(spec, (if (p.favourite) "★ " else "") + p.name, "${p.wood} ${p.kind.lowercase()}", iconContent = { WoodSwatch(p.wood) }) { onOpen(i) }
            }
        }
    }
}

@Composable
fun PieceScreen(piece: WatchPiece) {
    val context = LocalContext.current
    ListScreen { spec ->
        item {
            Box(Modifier.transformedHeight(this, spec), contentAlignment = Alignment.Center) {
                val reduce = LocalWatchReduceMotion.current
                val motion = LocalWatchMotion.current
                val s = remember { Animatable(if (reduce) 1f else 0.3f) }
                LaunchedEffect(Unit) { if (!reduce) s.animateTo(1f, motion.spring(0.45f, 300f)) }
                Box(Modifier.graphicsLayer { scaleX = s.value; scaleY = s.value }) { WoodSwatch(piece.wood, size = 40) }
            }
        }
        item { Text("Woodimension Passport", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.transformedHeight(this, spec)) }
        item { Text(piece.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.transformedHeight(this, spec).semantics { heading() }) }
        if (piece.sample) item { Paragraph(spec, "Sample piece") }
        item { Fact(spec, "Product", piece.kind) }
        item { Fact(spec, "Wood", piece.wood) }
        if (piece.serial.isNotBlank()) item { Fact(spec, "Serial number", piece.serial) }
        if (piece.made.isNotBlank()) item { Fact(spec, "Made", piece.made) }
        if (piece.registeredAt > 0) item { Fact(spec, "Registered", DateUtils.formatDateTime(context, piece.registeredAt, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR)) }
        if (piece.personalisation.isNotBlank()) item { Fact(spec, "Engraving", piece.personalisation) }
    }
}

// ─────────────────────────────── news ───────────────────────────────

@Composable
fun NewsScreen(snapshot: WatchSnapshot?, onRing: (RingDestination) -> Unit) {
    var open by remember { mutableStateOf<Int?>(null) }
    ListScreen(RingDestination.News, onRing) { spec ->
        item { Header(spec, "News") }
        snapshot?.updates?.forEach { note ->
            item {
                Card(border = LocalWatchBorder.current, onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
        }
        val news = snapshot?.news.orEmpty()
        if (news.isEmpty() && snapshot?.updates.isNullOrEmpty()) item { Paragraph(spec, "Nothing new from Woodimension.") }
        news.forEachIndexed { i, n ->
            item {
                Card(border = LocalWatchBorder.current, onClick = { open = if (open == i) null else i }, modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
                    Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (n.tag.isNotBlank()) TagChip(n.tag)
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.summary, style = MaterialTheme.typography.bodySmall, maxLines = if (open == i) Int.MAX_VALUE else 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────── settings ───────────────────────────────

@Composable
fun SettingsScreen(
    state: WatchState, settings: WatchSettings, appearance: EffectiveAppearance, store: WatchSettingsStore,
    onOpen: (String) -> Unit, onRing: (RingDestination) -> Unit,
) {
    val phoneSent = state.snapshot?.appearance != null
    ListScreen(RingDestination.Settings, onRing) { spec ->
        item { Header(spec, "Settings") }
        item {
            SwitchButton(
                checked = settings.matchPhone, onCheckedChange = { on -> store.update { it.copy(matchPhone = on) } },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                icon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
                secondaryLabel = { Text(if (phoneSent) "Look and motion from your phone" else "Waiting for your phone's settings", maxLines = 2) },
                label = { Text("Match my phone") },
            )
        }
        item { WatchButton(spec, "Appearance", "${appearance.theme.label} · ${appearance.font.label}", Icons.Rounded.Palette) { onOpen("appearance") } }
        item { WatchButton(spec, "Motion and haptics", "${appearance.ringStyle.label} ring · ${appearance.transition.label}", Icons.Rounded.Animation) { onOpen("motion") } }
        item {
            WatchButton(spec, "Navigation", settings.navStyle.label + if (settings.screenName) " · screen names" else "", Icons.Rounded.Explore) { onOpen("navigation") }
        }
        item { Header(spec, "Help") }
        item { WatchButton(spec, "Take the tour", "What's where on your watch", Icons.Rounded.AutoAwesome) { onOpen("tour") } }
        item { WatchButton(spec, "Navigation guide", "Try the gestures", Icons.Rounded.Explore) { onOpen("guide") } }
        item { Header(spec, "Watch and phone") }
        item { WatchButton(spec, state.phoneName.ifBlank { "Your phone" }, rememberUpdatedText(state.receivedAt), Icons.Rounded.PhoneAndroid) { onOpen("phone") } }
        item { Paragraph(spec, "Woodimension for Wear OS ${versionName(LocalContext.current)}") }
    }
}

/** Settings › Appearance: colours, text, font, borders and highlight. Read-only while matching the phone. */
@Composable
fun AppearanceSettingsScreen(settings: WatchSettings, appearance: EffectiveAppearance, store: WatchSettingsStore, onOpen: (String) -> Unit) {
    ListScreen { spec ->
        item { Header(spec, "Appearance") }
        if (appearance.fromPhone) {
            item {
                Paragraph(spec, "Following your phone: ${appearance.theme.label}, ${appearance.font.label}, " +
                    "${WatchTextSize.closest(appearance.textSize).label.lowercase()} text" + (if (appearance.bold) ", bold" else "") +
                    (if (appearance.highContrast) ", high contrast" else "") + (if (appearance.borders) ", button borders" else "") +
                    ". Turn off Match my phone in Settings to choose here.")
            }
        } else {
            item { WatchButton(spec, "Colour theme", settings.theme.label, Icons.Rounded.Palette) { onOpen("theme") } }
            item { WatchButton(spec, "Font", settings.font.label, Icons.Rounded.FontDownload) { onOpen("font") } }
            item { WatchButton(spec, "Text size", settings.textSize.label, Icons.Rounded.TextFields) { onOpen("textsize") } }
            item { Toggle(spec, "Bold text", settings.bold, Icons.Rounded.FormatBold) { v -> store.update { it.copy(bold = v) } } }
            item { Toggle(spec, "High contrast", settings.highContrast, Icons.Rounded.Contrast) { v -> store.update { it.copy(highContrast = v) } } }
            item { StepSlider(spec, "Highlight strength", "How much cards take the theme's colour", settings.highlight, 0..4) { v -> store.update { it.copy(highlight = v) } } }
            item { Toggle(spec, "Button borders", settings.borders, Icons.Rounded.BorderStyle) { v -> store.update { it.copy(borders = v) } } }
            if (settings.borders) {
                item { StepSlider(spec, "Border thickness", "Thinner to thicker", settings.borderLevel, 0..4) { v -> store.update { it.copy(borderLevel = v) } } }
            }
        }
    }
}

/** Settings › Motion and haptics: animations, their strength, reduce motion, performance and haptics. */
@Composable
fun MotionSettingsScreen(settings: WatchSettings, appearance: EffectiveAppearance, store: WatchSettingsStore, onOpen: (String) -> Unit) {
    ListScreen { spec ->
        item { Header(spec, "Motion and haptics") }
        if (appearance.fromPhone) {
            item {
                Paragraph(spec, "Following your phone: ${appearance.ringStyle.label} ring, ${appearance.transition.label.lowercase()} tab changes, " +
                    "${appearance.performance.label.lowercase()} performance" + (if (appearance.reduceMotion) ", reduced motion" else "") +
                    (if (!appearance.haptics) ", no haptics" else "") + ". Turn off Match my phone in Settings to choose here.")
            }
            item { WatchButton(spec, "See the animations", "Each one plays by itself", Icons.Rounded.Animation) { onOpen("animations") } }
        } else {
            item { WatchButton(spec, "Animations", "${settings.ringStyle.label} ring · ${settings.transition.label}", Icons.Rounded.Animation) { onOpen("animations") } }
            item {
                StepSlider(spec, "Animation strength", when {
                    settings.strength == 5 -> "The usual feel"
                    settings.strength < 5 -> "Softer: less bounce"
                    else -> "Rougher: more bounce"
                }, settings.strength, 0..11) { v -> store.update { it.copy(strength = v) } }
            }
            item { Toggle(spec, "Reduce motion", settings.reduceMotion, Icons.Rounded.Animation) { v -> store.update { it.copy(reduceMotion = v) } } }
            item { WatchButton(spec, "Performance", settings.performance.label, Icons.Rounded.Speed) { onOpen("performance") } }
            item { Toggle(spec, "Haptic feedback", settings.haptics, Icons.Rounded.Vibration) { v -> store.update { it.copy(haptics = v) } } }
        }
    }
}

/** Settings › Navigation (watch only): the ring or swiping, and the screen-name bubble. */
@Composable
fun NavigationSettingsScreen(settings: WatchSettings, store: WatchSettingsStore) {
    ListScreen { spec ->
        item { Header(spec, "Navigation") }
        WatchNavStyle.entries.forEach { n ->
            item {
                RadioButton(
                    selected = settings.navStyle == n, onSelect = { store.update { it.copy(navStyle = n) } },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                    secondaryLabel = { Text(n.description, maxLines = 3) },
                    label = { Text(n.label) },
                )
            }
        }
        item { Toggle(spec, "Screen name", settings.screenName, Icons.Rounded.Title) { v -> store.update { it.copy(screenName = v) } } }
        item { Paragraph(spec, "Shows the screen's name in the clock's place for a moment when you open it.") }
    }
}

@Composable
private fun androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope.Toggle(
    spec: androidx.wear.compose.material3.lazy.TransformationSpec, label: String, checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector, onChange: (Boolean) -> Unit,
) {
    SwitchButton(
        checked = checked, onCheckedChange = onChange,
        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
        icon = { Icon(icon, contentDescription = null) }, label = { Text(label) },
    )
}

@Composable
fun ThemeScreen(settings: WatchSettings, store: WatchSettingsStore) {
    val context = LocalContext.current
    val watchFaceAvailable = remember { dynamicColorScheme(context) != null }
    ListScreen { spec ->
        item { Header(spec, "Colour theme") }
        WatchTheme.choosable.forEach { theme ->
            item {
                val available = theme != WatchTheme.WatchFace || watchFaceAvailable
                RadioButton(
                    selected = settings.theme == theme, onSelect = { store.update { it.copy(theme = theme) } }, enabled = available,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                    icon = { ThemeDots(theme) },
                    secondaryLabel = if (available) null else ({ Text("Needs Wear OS 6") }),
                    label = { Text(theme.label) },
                )
            }
        }
    }
}

/** Three dots in a theme's colours. */
@Composable
private fun ThemeDots(theme: WatchTheme) {
    val seeds = WatchPalettes.seeds(theme)
    Canvas(Modifier.size(24.dp)) {
        val r = size.minDimension / 4.4f
        drawCircle(seeds.primary, r, Offset(size.width / 2, r))
        drawCircle(seeds.secondary, r, Offset(r, size.height - r))
        drawCircle(seeds.tertiary, r, Offset(size.width - r, size.height - r))
    }
}

@Composable
fun TextSizeScreen(settings: WatchSettings, store: WatchSettingsStore) {
    ListScreen { spec ->
        item { Header(spec, "Text size") }
        WatchTextSize.entries.forEach { s ->
            item {
                RadioButton(
                    selected = settings.textSize == s, onSelect = { store.update { it.copy(textSize = s) } },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec),
                    label = { Text(s.label, fontSize = (14 * s.factor).sp) },
                )
            }
        }
    }
}

@Composable
fun PhoneScreen(state: WatchState, onForgotten: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }
    ListScreen { spec ->
        item { Header(spec, "Watch and phone") }
        item { Fact(spec, "Paired with", state.phoneName.ifBlank { "Your phone" }) }
        item { Fact(spec, "Last copy", rememberUpdatedText(state.receivedAt)) }
        item { Paragraph(spec, "This watch keeps a read-only copy from your phone. Nothing is sent to Woodimension.") }
        item {
            WatchButton(
                spec, if (confirm) "Tap again to forget" else "Forget this phone", "Wipes the copy on this watch", Icons.Rounded.LinkOff,
                colors = if (confirm) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
                else ButtonDefaults.outlinedButtonColors(),
            ) {
                if (!confirm) confirm = true else scope.launch {
                    PhoneLink.forget(context)
                    WatchSettingsStore.get(context).forgetTour()
                    onForgotten()
                }
            }
        }
    }
}

fun versionName(context: android.content.Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

fun countText(n: Int, one: String, many: String) = if (n == 0) "None yet" else "$n ${if (n == 1) one else many}"

/** "Updated …" that keeps itself current: it's worked out again every 20 seconds while it's on screen. */
@Composable
fun rememberUpdatedText(at: Long): String {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(at) {
        while (true) {
            now = System.currentTimeMillis()
            delay(20_000)
        }
    }
    return remember(at, now) { updatedText(at, now) }
}

fun updatedText(at: Long, now: Long = System.currentTimeMillis()): String = when {
    at <= 0 -> "Not synced yet"
    now - at < DateUtils.MINUTE_IN_MILLIS -> "Updated just now"
    else -> "Updated " + DateUtils.getRelativeTimeSpanString(at, now, DateUtils.MINUTE_IN_MILLIS).toString().replaceFirstChar { it.lowercase() }
}
