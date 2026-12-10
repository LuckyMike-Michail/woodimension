package com.woodimension.studio.ui

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Checkbox
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import com.woodimension.studio.ui.components.RoundBackButton
import com.woodimension.studio.ui.components.SectionBack
import androidx.compose.ui.semantics.heading
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.woodimension.studio.ui.components.rememberStudioTransition
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.rounded.ShoppingBag
import com.woodimension.studio.ui.components.ListCard
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.woodimension.shared.OrderRules
import com.woodimension.shared.OrderStatus
import com.woodimension.shared.RequiredInput
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.OrdersRepository
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.data.StatusInput
import com.woodimension.studio.data.StudioOrder
import com.woodimension.studio.data.TimelineEntry
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.Instant

@Composable
fun OrdersScreen(cloud: StudioCloud) {
    val vm: OrdersViewModel = viewModel(factory = viewModelFactory { initializer { OrdersViewModel(cloud) } })
    val selected by vm.selected.collectAsState()
    val orders by vm.orders.collectAsState()
    BackHandler(enabled = selected != null) { vm.open(null) }

    val forward = rememberStudioTransition(forward = true)
    val backward = rememberStudioTransition(forward = false)
    AnimatedContent(targetState = selected, transitionSpec = { if (targetState != null) forward else backward }, label = "orders") { ref ->
        val order = (orders as? Loadable.Loaded)?.value?.firstOrNull { it.reference == ref }
        if (ref != null && order != null) {
            OrderDetail(vm, order)
        } else {
            OrderList(vm, orders)
        }
    }
}

@Composable
private fun OrderList(vm: OrdersViewModel, orders: Loadable<List<StudioOrder>>) {
    val filter by vm.filter.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Orders", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(OrderFilter.entries) { f ->
                val count = (orders as? Loadable.Loaded)?.value?.count(f.matches)
                FilterChip(selected = filter == f, onClick = { vm.setFilter(f) }, label = { Text(if (count != null) "${f.label} ($count)" else f.label) })
            }
        }
        when (orders) {
            Loadable.Loading -> Row(Modifier.fillMaxWidth().padding(32.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading orders" })
            }
            is Loadable.Failed -> Notice("Couldn't load orders", orders.message, isError = true)
            is Loadable.Loaded -> {
                val shown = orders.value.filter(filter.matches)
                if (shown.isEmpty()) {
                    Notice(
                        if (orders.value.isEmpty()) "No orders yet" else "Nothing here",
                        if (orders.value.isEmpty()) "New manufacturing requests from customers will appear here as they arrive." else "No orders match \"${filter.label}\".",
                    )
                    if (vm.mayHaveMore(orders.value.size)) androidx.compose.material3.OutlinedButton(onClick = vm::showOlder, modifier = Modifier.padding(horizontal = 16.dp)) { Text("Look in older orders") }
                } else {
                    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(shown, key = { it.reference }) { o -> OrderRow(o) { vm.open(o.reference) } }
                        if (vm.mayHaveMore(orders.value.size)) item(key = "older") {
                            androidx.compose.material3.OutlinedButton(onClick = vm::showOlder, modifier = Modifier.fillMaxWidth()) { Text("Show older orders") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderRow(order: StudioOrder, onClick: () -> Unit) {
    ListCard(Icons.Rounded.ShoppingBag, seed = order.reference.hashCode(), onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(order.reference, style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f, fill = false))
                StatusChip(order, Modifier.padding(start = 8.dp).widthIn(max = 132.dp))
            }
            Text(order.displayTitle, style = MaterialTheme.typography.bodyLarge)
            Text(
                listOfNotNull(order.priceLabel, order.updatedAt?.let { "Updated ${formatTime(it)}" }, if (order.isSample) "Sample" else null).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusChip(order: StudioOrder, modifier: Modifier = Modifier) {
    // A long status name ("In manufacturing: laser engraving or cutting") must never squeeze what's beside it.
    AssistChip(onClick = {}, modifier = modifier, label = { Text(order.status?.label ?: order.statusId, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) })
}

@Composable
private fun OrderDetail(vm: OrdersViewModel, order: StudioOrder) {
    val timeline by vm.timeline.collectAsState()
    val action by vm.action.collectAsState()
    var choosing by remember(order.reference) { mutableStateOf<OrderStatus?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBackButton(onClick = { vm.open(null) }, label = "Back to orders")
            Column(Modifier.weight(1f)) {
                Text(order.reference, style = MaterialTheme.typography.headlineSmall)
                Text(order.displayTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // On its own line: the status can be long and used to squeeze the title to one letter wide.
        StatusChip(order, Modifier.fillMaxWidth())

        Section("Customer's request") {
            Fact("Engraving text", order.designText.ifBlank { "None" })
            order.designDetails.forEach { (k, v) -> Fact(k, v) }
            Fact("Customer", "Guest ····${order.customerTag}")
            Fact("Customer's note", order.instructions.ifBlank { "None" })
            order.createdAt?.let { Fact("Received", formatTime(it)) }
            if (order.isSample) Fact("Data", "Sample order (local test backend)")
        }

        // Only once approved: before that the request may still change, and engraving the wrong one would waste a piece.
        if (order.design != null && order.status?.let { it.ordinal >= OrderStatus.Approved.ordinal && it != OrderStatus.Declined && it != OrderStatus.Cancelled } == true) {
            if (order.pieces.size > 1) {
                order.pieces.forEachIndexed { i, p ->
                    Section("Engraving files: piece ${i + 1} of ${order.pieces.size}") {
                        Text("${p.design.name} (${p.design.category.shortName}), make ${p.quantity}", style = MaterialTheme.typography.titleSmall)
                        EngravingFilesSection(order, p.design, piece = i)
                    }
                }
            } else {
                Section("Engraving files") { EngravingFilesSection(order, order.design) }
                if (order.pieces.firstOrNull()?.quantity?.let { it > 1 } == true) Text("Make ${order.pieces.first().quantity} of this piece.", style = MaterialTheme.typography.titleSmall)
            }
        }

        Section("Quote and schedule") {
            Fact("Price", order.priceLabel ?: "Not set (set when approving)")
            Fact("Estimated collection", order.estimatedCollection?.let { OrdersRepository.showIrishDate(it) } ?: "Not set")
            order.trackingReference?.let { Fact("Tracking reference", it) }
        }

        if (order.items.isNotEmpty()) {
            Section("Pieces in this request") {
                order.items.forEachIndexed { i, p ->
                    Fact("Piece ${i + 1}: ${p.design.category.shortName}", "${p.design.name}: \"${p.design.text.ifBlank { "no text" }}\" × ${p.quantity}" + if (p.design.hasPhoto || p.design.hasBackPhoto) " (customer's photo)" else "")
                }
            }
        }
        if (order.hasPhotos) {
            Section("Customer's photo") {
                Text(
                    (if (order.pieces.size > 1) "Some of these designs have the customer's own photo (photo files are numbered by piece). " else "This design has the customer's own photo" + (if (order.design?.hasBackPhoto == true) " (on the back)" else "") + ". ") +
                        "It isn't stored by Woodimension: the customer emails it to the orders mailbox with reference ${order.reference}. " +
                        "Check it before approving: the phone only blocks nudity automatically. The photo they send is already cropped to the shape of the green box in the engraving file: scale it to fill the box.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                // The app promises customers their photo is deleted once the request ends.
                Text(
                    if (order.status?.isEnded == true) {
                        "This order has ended: delete the customer's photo now, from the orders mailbox (the email and its attachment, then empty the Bin) and from any computer or LightBurn file it was copied to."
                    } else {
                        "When this order ends (collected, declined or cancelled), delete the photo from the orders mailbox and anywhere it was copied: customers are told it's deleted."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (order.status?.isEnded == true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Section("Move this order on") {
            val next = order.status?.next.orEmpty()
            if (next.isEmpty()) {
                Text(
                    if (order.status == null) "Studio doesn't know this order's status, so it can't be changed here." else "This order has ended: no further changes are possible.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                // Collected in person: only through Handovers, after scanning the customer's pickup code.
                if (order.status == OrderStatus.ReadyForCollection) {
                    Text("Collecting in person? Open Handovers, scan the customer's pickup code and check the piece with them.", style = MaterialTheme.typography.bodyMedium)
                }
                next.filterNot { order.status == OrderStatus.ReadyForCollection && it == OrderStatus.Collected }.forEach { to ->
                    val ending = to == OrderStatus.Declined || to == OrderStatus.Cancelled
                    if (ending) {
                        OutlinedButton(onClick = { choosing = to }, modifier = Modifier.fillMaxWidth()) { Text(to.label) }
                    } else {
                        FilledTonalButton(onClick = { choosing = to }, modifier = Modifier.fillMaxWidth()) { Text(to.label) }
                    }
                }
                Text("The customer sees each change. Internal notes stay private.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Section("Passport tag") { PassportTagSection() }

        Section("History") {
            when (val t = timeline) {
                Loadable.Loading -> CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Loading history" })
                is Loadable.Failed -> Text(t.message, color = MaterialTheme.colorScheme.error)
                is Loadable.Loaded -> if (t.value.isEmpty()) Text("No history yet.") else t.value.forEach { TimelineRow(it) }
            }
        }
    }

    choosing?.let { to ->
        StatusDialog(
            order = order, to = to, working = action == ActionState.Working,
            problem = (action as? ActionState.Failed)?.message,
            onDismiss = { choosing = null; vm.clearProblem() },
            onConfirm = { input -> vm.move(order, to, input) { choosing = null } },
        )
    }
}

@Composable
private fun StatusDialog(order: StudioOrder, to: OrderStatus, working: Boolean, problem: String?, onDismiss: () -> Unit, onConfirm: (StatusInput) -> Unit) {
    val required = OrderRules.requiredInputs(to)
    var price by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var tracking by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    // The customer's photo never comes through the app: the customer emails it, and a person checks it before it can
    // be approved (the phone's automatic check catches nudity, but not violence, hate symbols or hateful words).
    val photoToCheck = to == OrderStatus.Approved && order.hasPhotos
    var photoChecked by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { Text(to.label) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (RequiredInput.Price in required) {
                    // The multi-piece discount the customer was told about (pricing.json): take it off the price.
                    val pieces = order.pieces.sumOf { it.quantity }
                    val off = com.woodimension.app.data.model.MultiPiece.percentOff(pieces)
                    if (off > 0) {
                        Text("$pieces pieces: the customer was shown $off% off the whole request. Take it off the price you enter.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    // Wall art and desk organisers take longer: the customer was told they can be ready separately.
                    val kinds = order.pieces.map { it.design.category.id to it.quantity }
                    com.woodimension.app.data.model.MultiPiece.readyLabel(pieces, kinds.map { it.first })?.let { ready ->
                        val split = com.woodimension.app.data.model.MultiPiece.separateNote(kinds) != null
                        Text(
                            "Customer was told: ${ready.replaceFirstChar { it.lowercase() }}." +
                                if (split) " Wall art / desk organisers can be ready separately: say which pieces are ready in your message." else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedTextField(price, { price = it }, label = { Text("Price in euros (required)") }, singleLine = true, enabled = !working,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                }
                if (RequiredInput.TrackingReference in required) {
                    OutlinedTextField(tracking, { tracking = it }, label = { Text("Tracking reference (required)") }, singleLine = true, enabled = !working, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(
                    message, { message = it },
                    label = { Text(if (RequiredInput.CustomerMessage in required) "Message to the customer (required)" else "Message to the customer (optional)") },
                    enabled = !working, minLines = 2, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(date, { date = it }, label = { Text("Estimated collection date, like 12-12-2026 (optional)") }, singleLine = true, placeholder = { Text("DD-MM-YYYY") }, enabled = !working, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Internal note (private, optional)") }, enabled = !working, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (photoToCheck) {
                    Row(
                        Modifier.fillMaxWidth().toggleable(value = photoChecked, role = Role.Checkbox, enabled = !working, onValueChange = { photoChecked = it }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = photoChecked, onCheckedChange = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "I've checked the customer's photo (emailed with reference ${order.reference}): no nudity, violence, " +
                                "hate symbols or hateful words. If it isn't suitable, decline instead.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                if (problem != null) Text(problem, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                if (working) CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Saving" })
            }
        },
        confirmButton = {
            Button(enabled = !working && (!photoToCheck || photoChecked), onClick = { onConfirm(StatusInput(price, message, tracking, date, note)) }) { Text("Confirm") }
        },
        dismissButton = { TextButton(enabled = !working, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun TimelineRow(entry: TimelineEntry) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (entry.internal) Icon(Icons.Rounded.Lock, contentDescription = "Private note", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.tertiary)
        Column {
            Text(entry.title, style = MaterialTheme.typography.titleSmall)
            entry.message?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            entry.at?.let { Text(formatTime(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Notice(title: String, body: String, isError: Boolean = false) {
    Card(
        Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val timeFormat = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(java.util.Locale.Builder().setLanguage("en").setRegion("IE").build()).withZone(ZoneId.systemDefault())
private fun formatTime(at: Instant): String = timeFormat.format(at)
