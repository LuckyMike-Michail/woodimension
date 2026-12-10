package com.woodimension.app.ui.orders

import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ShoppingBasket
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderCategory
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.repository.OrderSyncState
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.EmptyState
import com.woodimension.app.designsystem.component.InfoRow
import com.woodimension.app.designsystem.component.ShapeShuffleIndicator
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.studio.DesignPreview
import java.time.Instant

/**
 * My Orders: saved designs (drafts), manufacturing requests and orders, grouped by where they
 * are. Opens from Profile, Studio and Home, so the navigation bar keeps its five tabs.
 */
@Composable
fun OrdersScreen(
    onBack: () -> Unit,
    onOpenOrder: (Long) -> Unit,
    onOpenDraft: (Long) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenBasket: () -> Unit = {},
    viewModel: OrdersViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberWoodHaptics()
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("My orders", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                    actions = {
                        if (state.availability.canUse) {
                            val refreshing = state.sync is OrderSyncState.Refreshing
                            IconButton(onClick = { if (!refreshing) viewModel.refresh() }) {
                                if (refreshing) {
                                    ShapeShuffleIndicator(active = true, size = 28.dp)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh orders")
                                }
                            }
                        }
                    },
                )
            }
        },
    ) { padding ->
        if (!state.loaded) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { WoodLoadingIndicator() }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().fadingContent(fade),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "status") { ServiceStatusBanner(state.availability, state.sync) }
            item(key = "basket") { BasketCard(onOpenBasket) }
            item(key = "explainer") {
                Text(
                    "Requests become orders only once Woodimension approves the design, how it's made and the final price.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item(key = "tabs") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OrderCategory.entries, key = { it.name }) { category ->
                        val count = state.count(category)
                        FilterChip(
                            selected = state.selected == category,
                            onClick = {
                                haptics.tick()
                                viewModel.select(category)
                            },
                            label = { Text(if (count > 0) "${category.label} ($count)" else category.label) },
                        )
                    }
                }
            }
            if (state.selected == OrderCategory.Drafts) {
                if (state.drafts.isEmpty()) {
                    item(key = "noDrafts") {
                        EmptyState(
                            icon = Icons.Rounded.Brush, title = "No saved designs",
                            message = "Designs you save in Creative Studio appear here, ready to review and request.",
                            actionLabel = "Open Creative Studio", onAction = onOpenStudio,
                        )
                    }
                }
                items(state.drafts, key = { "draft-${it.id}" }) { design ->
                    DraftRow(design.name, design.reference, design.category.shortName, onClick = { onOpenDraft(design.id) }) {
                        DesignPreview(design, Modifier.size(72.dp), holeColor = MaterialTheme.colorScheme.surfaceContainer)
                    }
                }
            } else {
                val visible = state.visibleOrders
                if (visible.isEmpty()) {
                    item(key = "empty-${state.selected}") { EmptyCategory(state.selected, state.availability, onOpenStudio) }
                }
                items(visible, key = { it.reference }) { order ->
                    OrderCard(order, onClick = { onOpenOrder(order.localId) }, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

/** Says whether orders are live, a saved copy, or not available yet. */
@Composable
internal fun ServiceStatusBanner(availability: ServiceAvailability, sync: OrderSyncState) {
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (availability) {
            is ServiceAvailability.NotConfigured -> DemoNotice(availability.reason)
            ServiceAvailability.Sample -> DemoNotice(
                "Demo build: orders come from a sample service on this phone. Nothing is sent to Woodimension, and nothing moves on by itself.",
            )
            ServiceAvailability.Available -> Unit
        }
        when (sync) {
            OrderSyncState.Refreshing -> LinearProgressIndicator(Modifier.fillMaxWidth())
            is OrderSyncState.Cached -> Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        sync.message + (sync.lastSynced?.let { " Last updated ${it.localDateTime()}." } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun EmptyCategory(category: OrderCategory, availability: ServiceAvailability, onOpenStudio: () -> Unit) {
    val (title, message) = when (category) {
        OrderCategory.AwaitingApproval -> "Nothing awaiting approval" to "Design something in Creative Studio, then choose Review & request."
        OrderCategory.Active -> "No active orders" to "Approved orders appear here while they're being made."
        OrderCategory.ReadyForCollection -> "Nothing to collect yet" to "You'll see orders here when they're ready."
        OrderCategory.Completed -> "No completed orders yet" to "Collected orders are kept here."
        OrderCategory.Closed -> "Nothing cancelled or declined" to "Requests Woodimension couldn't make, and cancelled orders, appear here with the reason."
        OrderCategory.Drafts -> "" to ""
    }
    EmptyState(
        icon = Icons.Rounded.Inventory2,
        title = title,
        message = if (availability is ServiceAvailability.NotConfigured) "$message Requests can't be sent in this version yet." else message,
        actionLabel = if (category == OrderCategory.AwaitingApproval) "Open Creative Studio" else null,
        onAction = if (category == OrderCategory.AwaitingApproval) onOpenStudio else null,
    )
}

@Composable
private fun DraftRow(name: String, reference: String, product: String, onClick: () -> Unit, preview: @Composable () -> Unit) {
    Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) { preview() }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text("$product · draft", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (reference.isNotBlank()) {
                    Text(reference, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))
                Tag("Saved on this phone, not sent")
            }
        }
    }
}

/** Tracking for one order: progress bar, current stage, timeline, details and messages. */
@Composable
fun OrderDetailScreen(
    onBack: () -> Unit,
    onOpenDesign: (Long) -> Unit,
    viewModel: OrderDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val order = state.order
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text(order?.reference ?: "Order", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                    actions = {
                        IconButton(onClick = viewModel::refresh) { Icon(Icons.Rounded.Refresh, contentDescription = "Check for updates to this order") }
                    },
                )
            }
        },
    ) { padding ->
        when {
            !state.loaded -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { WoodLoadingIndicator() }
            order == null -> EmptyState(
                icon = Icons.Rounded.Inventory2, title = "Order not found",
                message = "It may have been removed by Woodimension, or cleared from this phone.",
                actionLabel = "Go back", onAction = onBack,
                modifier = Modifier.padding(padding).padding(top = 48.dp),
            )
            else -> OrderDetailContent(order, state, onOpenDesign, viewModel::cancelRequest, viewModel::dismissCancelProblem, Modifier.fadingContent(fade).paddingExceptTop(padding), topInset = padding.calculateTopPadding(), onDemoNextStep = viewModel::demoNextStep)
        }
    }
}

@Composable
private fun OrderDetailContent(
    order: Order, state: OrderDetailUiState, onOpenDesign: (Long) -> Unit, onCancel: () -> Unit, onDismissCancelProblem: () -> Unit,
    modifier: Modifier = Modifier, topInset: Dp = 0.dp, onDemoNextStep: () -> Unit = {},
) {
    val now = Instant.now()
    var confirmingCancel by androidx.compose.runtime.remember(order.reference) { androidx.compose.runtime.mutableStateOf(false) }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // Starts below the bar, but scrolls up under it.
                .padding(top = topInset)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (com.woodimension.app.data.orders.CollectionCode.isShown(order)) CollectionCodeCard(order)
            if (order.isSample) {
                DemoNotice("Sample order from the demo build. It shows how tracking looks; it isn't a real order.")
                // Demo build only: move the sample order on, to show tracking (and a paired watch) changing.
                if (com.woodimension.app.data.content.isDemoBuild && order.issue?.ends != true && order.stage != com.woodimension.app.data.model.OrderStage.Collected) {
                    androidx.compose.material3.FilledTonalButton(onClick = onDemoNextStep, modifier = Modifier.fillMaxWidth()) {
                        Text("Demo: move to the next step")
                    }
                }
            }
            if (order.sentVia.isOffline) {
                DemoNotice("${order.sentVia.label}. Tracking won't update by itself: only Woodimension's online service could move it on, and that isn't set up yet.")
            }
            OrderPhotoCard(order)
            if (order.items.isNotEmpty()) OrderPiecesCard(order)
            if (state.sync is OrderSyncState.Cached || order.isStale(now)) {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Saved copy" + (order.lastSyncedAt?.let { " from ${it.localDateTime()}" } ?: "") + ". It may be out of date; tap refresh when you're online.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            DesignPreview(order.design, Modifier.size(96.dp), holeColor = MaterialTheme.colorScheme.surfaceContainer)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(order.productName, style = MaterialTheme.typography.titleLarge)
                            OrderStatusTag(order)
                        }
                    }
                    // The stage name changes with a crossfade when Woodimension moves the order on.
                    AnimatedContent(order.statusLabel, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "orderStage") { label ->
                        Text(label, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    }
                    Text(
                        order.issue?.let { issueExplanation(it) } ?: if (order.sentVia.isOffline) {
                            // Not sent through the app, so don't say it was.
                            if (order.sentVia == com.woodimension.app.data.model.RequestChannel.Email) "Your request was emailed to Woodimension. Woodimension will reply by email."
                            else "Your request is saved as a PDF. Send it to Woodimension to start."
                        } else order.stage.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val seen = state.seenBefore
                    if (seen != null) {
                        SegmentedOrderProgress(order, animateFrom = seen.animateFrom(order.stage))
                    } else {
                        Spacer(Modifier.height(14.dp))
                    }
                    Text(
                        // A request sent outside the app is only ever "made" here, never updated by Woodimension.
                        (if (order.sentVia.isOffline) "Made " else "Last updated by Woodimension ") + order.updatedAt.localDateTime(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (order.message.isNotBlank()) {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        Icon(Icons.Rounded.Forum, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Message from Woodimension", style = MaterialTheme.typography.titleSmall)
                            Text(order.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("Details", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(6.dp))
                    InfoRow("Order reference", order.reference)
                    InfoRow("Design reference", order.design.reference.ifBlank { "Not recorded" })
                    InfoRow("Material", "${order.design.wood.displayName} wood")
                    InfoRow("Sent", order.submittedAt.localDateTime())
                    if (order.sentVia.isOffline) InfoRow("How it was sent", order.sentVia.label)
                    InfoRow("Estimated collection", order.estimatedCollection?.format(dateFormat) ?: "Not confirmed yet")
                    InfoRow("Price", order.confirmedPriceLabel ?: "Confirmed by Woodimension when the design is approved")
                    InfoRow("Status", if (order.isConfirmedOrder) "Confirmed order" else if (order.issue?.ends == true) "Closed" else "Request (not an order yet)")
                    if (order.customerInstructions.isNotBlank()) InfoRow("Your instructions", order.customerInstructions)
                }
            }

            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("Manufacturing timeline", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(12.dp))
                    OrderTimeline(order)
                }
            }

            order.designId?.let { id ->
                androidx.compose.material3.TextButton(onClick = { onOpenDesign(id) }) {
                    Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (order.issue == com.woodimension.app.data.model.OrderIssue.ChangesRequested) "Edit the design in Creative Studio" else "Open the design in Creative Studio")
                }
            }
            if (order.canCancel) {
                if (state.cancel is CancelState.Failed) {
                    Text(state.cancel.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = { onDismissCancelProblem(); confirmingCancel = true },
                    enabled = state.cancel != CancelState.Working,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (state.cancel == CancelState.Working) "Cancelling…" else "Cancel this request") }
            }
            if (confirmingCancel) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { confirmingCancel = false },
                    title = { Text("Cancel this request?") },
                    text = { Text("Woodimension will be told you don't want this made. You can send a new request any time.") },
                    confirmButton = { androidx.compose.material3.TextButton(onClick = { confirmingCancel = false; onCancel() }) { Text("Cancel request") } },
                    dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmingCancel = false }) { Text("Keep it") } },
                )
            }
            Text(
                "Progress here only changes when Woodimension updates your order. Payment isn't taken in the app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun issueExplanation(issue: com.woodimension.app.data.model.OrderIssue): String = when (issue) {
    com.woodimension.app.data.model.OrderIssue.ChangesRequested -> "Woodimension has asked for a change before approving. See their message below."
    com.woodimension.app.data.model.OrderIssue.Delayed -> "Production is taking longer than planned. It will carry on from this stage."
    com.woodimension.app.data.model.OrderIssue.Declined -> "Woodimension couldn't make this design. See their message for why."
    com.woodimension.app.data.model.OrderIssue.Cancelled -> "This order was cancelled."
}


/** My orders' link to the basket, while it has designs in it. */
@Composable
private fun BasketCard(onOpen: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val basket = (context.applicationContext as com.woodimension.app.WoodimensionApplication).container.basket
    val lines by basket.lines.collectAsStateWithLifecycle()
    if (lines.isEmpty()) return
    val count = lines.sumOf { it.quantity }
    Surface(onClick = onOpen, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ShoppingBasket, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Your basket", style = MaterialTheme.typography.titleMedium)
                Text("$count ${if (count == 1) "piece" else "pieces"} ready to send together", style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}


/** A basket request's pieces: each design and how many of it. */
@Composable
private fun OrderPiecesCard(order: com.woodimension.app.data.model.Order) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${order.pieceCount} pieces in this request", style = MaterialTheme.typography.titleMedium)
            order.items.forEach { piece ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                        com.woodimension.app.ui.studio.DesignPreview(piece.design, Modifier.size(56.dp), holeColor = MaterialTheme.colorScheme.surfaceContainer)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(piece.design.name, style = MaterialTheme.typography.titleSmall)
                        Text(piece.design.category.shortName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("× ${piece.quantity}", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
