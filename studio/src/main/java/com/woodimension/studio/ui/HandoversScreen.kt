package com.woodimension.studio.ui

import com.woodimension.studio.ui.components.RoundBackButton
import com.woodimension.studio.ui.components.SectionBack
import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.ActionResult
import com.woodimension.studio.data.HandoverFormat
import com.woodimension.studio.data.HandoverLookup
import com.woodimension.studio.data.HandoversRepository
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.data.StudioOrder
import com.woodimension.studio.ui.components.SectionTitle
import kotlinx.coroutines.launch

/**
 * Handovers: orders waiting to be collected, posted orders, and recent pickups. Collecting in person needs the
 * customer's pickup QR code (scanned with Google's code scanner, which runs inside Play services: Studio never gets
 * the camera) and a check of the piece with the customer before the server marks it collected.
 */
@Composable
fun HandoversScreen(cloud: StudioCloud) {
    if (!cloud.isAvailable) {
        Text("No backend is set up in this build.", Modifier.padding(16.dp))
        return
    }
    val repository = remember(cloud) { HandoversRepository(cloud) }
    val lists by remember(repository) { repository.lists() }.collectAsState(initial = Loadable.Loading)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var found by remember { mutableStateOf<HandoverLookup.Found?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var typed by remember { mutableStateOf("") }
    var looking by remember { mutableStateOf(false) }
    var lastHandedOver by remember { mutableStateOf<String?>(null) }

    fun lookUp(text: String) {
        looking = true
        problem = null
        scope.launch {
            when (val r = repository.lookUp(text)) {
                is HandoverLookup.Found -> { found = r; typed = "" }
                is HandoverLookup.Problem -> problem = r.message
            }
            looking = false
        }
    }

    fun scan() {
        val activity = context as? Activity ?: return
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
        // The scanner covers Studio like another app; the fingerprint lock lets that pass while the scan is open.
        val lock = (activity.application as com.woodimension.studio.StudioApplication).lock
        lock.scannerOpening()
        GmsBarcodeScanning.getClient(activity, options).startScan()
            .addOnCompleteListener { lock.scannerClosed() }
            .addOnCanceledListener { lock.scannerClosed() }
            .addOnSuccessListener { barcode -> barcode.rawValue?.let(::lookUp) ?: run { problem = "That code couldn't be read. Try again." } }
            .addOnFailureListener { problem = "The scanner couldn't start (${it.message ?: "Google Play services"}). Type the reference instead." }
    }

    found?.let { f ->
        HandoverCheck(
            found = f, repository = repository,
            onBack = { found = null },
            onHandedOver = { lastHandedOver = f.order.reference; found = null },
        )
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Handovers", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        Text(
            "When a customer collects in person, scan the pickup code on their phone or watch, check the piece with them, then hand it over.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = ::scan, enabled = !looking, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Scan pickup code")
        }
        OutlinedTextField(
            value = typed, onValueChange = { typed = it.take(24) },
            label = { Text("Or type the reference (WDO-…)") }, singleLine = true, enabled = !looking,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { if (typed.isNotBlank()) lookUp(typed) }),
            trailingIcon = { TextButton(onClick = { lookUp(typed) }, enabled = typed.isNotBlank() && !looking) { Text("Find") } },
            modifier = Modifier.fillMaxWidth(),
        )
        if (looking) CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Looking up the order" })
        problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        lastHandedOver?.let { Text("Handed over: $it. The customer's app and watch now show it as collected.", color = MaterialTheme.colorScheme.primary) }

        when (val l = lists) {
            Loadable.Loading -> CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Loading handovers" })
            is Loadable.Failed -> Text(l.message, color = MaterialTheme.colorScheme.error)
            is Loadable.Loaded -> {
                SectionTitle("Waiting for pickup (${l.value.waiting.size})")
                if (l.value.waiting.isEmpty()) Text("Nothing is waiting to be collected.", style = MaterialTheme.typography.bodyMedium)
                l.value.waiting.forEach { o -> OrderLine(o, Icons.Rounded.Storefront, "Ready since " + (o.updatedAt?.let(HandoverFormat::time) ?: "–")) }
                SectionTitle("Posted (${l.value.posted.size})")
                if (l.value.posted.isEmpty()) Text("No orders on their way by post.", style = MaterialTheme.typography.bodyMedium)
                l.value.posted.forEach { o -> OrderLine(o, Icons.Rounded.LocalShipping, "Posted" + (o.trackingReference?.let { " · tracking $it" } ?: "")) }
                SectionTitle("Handed over")
                if (l.value.handedOver.isEmpty()) Text("No pickups yet.", style = MaterialTheme.typography.bodyMedium)
                l.value.handedOver.forEach { o ->
                    val how = when (o.handoverMethod) {
                        "code" -> "pickup code scanned"
                        "checked_without_code" -> "checked without a code"
                        else -> "marked collected"
                    }
                    OrderLine(o, Icons.Rounded.CheckCircle, (o.collectedAt ?: o.updatedAt)?.let { HandoverFormat.time(it) + " · " + how } ?: how)
                }
            }
        }
    }
}

@Composable
private fun OrderLine(order: StudioOrder, icon: androidx.compose.ui.graphics.vector.ImageVector, detail: String) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(order.displayTitle, style = MaterialTheme.typography.titleSmall)
                Text("${order.reference} · $detail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The check before a handover: what the customer ordered, a confirmation tick, and the handover itself. */
@Composable
private fun HandoverCheck(found: HandoverLookup.Found, repository: HandoversRepository, onBack: () -> Unit, onHandedOver: () -> Unit) {
    val order = found.order
    val blocker = HandoversRepository.blocker(order)
    val withCode = found.code.secret != null
    var confirmed by remember(order.reference) { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    androidx.activity.compose.BackHandler(enabled = !working, onBack = onBack)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBackButton(onClick = onBack, label = "Back to handovers", enabled = !working)
            Column(Modifier.weight(1f)) {
                Text("Check with the customer", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                Text(order.reference, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (blocker != null) {
            Notice(blocker, error = true)
        } else if (!withCode) {
            Notice("No pickup secret in this code (an older app, or typed by hand). Check the piece and the order very carefully with the customer before handing it over.", error = false)
        }

        // What they ordered, big enough to compare with the piece in your hand.
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(order.displayTitle, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text("Engraving", style = MaterialTheme.typography.labelMedium)
                Text(
                    order.designText.ifBlank { "No engraving text" },
                    style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            order.designDetails.forEach { (k, v) -> Line(k, v) }
            order.priceLabel?.let { Line("Price", it) }
            if (order.instructions.isNotBlank()) Line("Customer's note", order.instructions)
            Line("Customer", "Guest ····${order.customerTag}")
        }

        if (blocker == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = confirmed, onCheckedChange = { confirmed = it }, enabled = !working)
                Text("The customer confirmed this is their piece (product and engraving).", style = MaterialTheme.typography.bodyLarge)
            }
            Button(
                onClick = {
                    working = true
                    problem = null
                    scope.launch {
                        when (val r = repository.handOver(found.code)) {
                            ActionResult.Done -> onHandedOver()
                            is ActionResult.Problem -> problem = r.message
                        }
                        working = false
                    }
                },
                enabled = confirmed && !working,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (working) "Handing over…" else if (withCode) "Hand over" else "Hand over without a pickup code") }
        }
        problem?.let { Notice(it, error = true) }
        OutlinedButton(onClick = onBack, enabled = !working, modifier = Modifier.fillMaxWidth()) { Text("Not their piece / cancel") }
    }
}

@Composable
private fun Notice(text: String, error: Boolean) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Warning, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.4f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.6f))
    }
}
