package com.woodimension.app.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.ManufacturingRequest
import com.woodimension.app.data.model.PriceEstimate
import com.woodimension.app.data.model.PriceEstimator
import com.woodimension.app.data.model.RequestPiece
import com.woodimension.app.data.model.RequestPieces
import com.woodimension.app.data.photos.DesignPhotos
import com.woodimension.app.data.preferences.BasketStore
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.remote.failureMessage
import com.woodimension.app.data.repository.CatalogRepository
import com.woodimension.app.data.repository.DesignRepository
import com.woodimension.app.data.repository.OrderRepository
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.EmptyState
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ShapeShuffleIndicator
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.studio.DesignPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A line of the basket with its design. */
data class BasketItem(val design: Design, val quantity: Int)

data class BasketForm(val instructions: String = "", val understood: Boolean = false, val sending: Boolean = false)

/** What's wrong with one design before it can be sent (like Review & request's checks). */
fun basketProblems(d: Design): List<String> = buildList {
    if (d.text.isBlank() && !d.hasPhoto && !d.hasBackPhoto) add("needs text or a photo")
    if (!d.wood.isAvailable) add("needs a wood that's available now")
    if (d.backCustom && d.backContent == com.woodimension.app.data.model.BackContent.Photo && !d.hasBackPhoto) add("needs a photo for the back")
}

class BasketViewModel(
    private val basket: BasketStore,
    designs: DesignRepository,
    private val catalog: CatalogRepository,
    private val orders: OrderRepository,
) : ViewModel() {
    val availability: ServiceAvailability = orders.availability
    val items: StateFlow<List<BasketItem>?> = combine(basket.lines, designs.designs) { lines, all ->
        lines.mapNotNull { line -> all.firstOrNull { it.id == line.designId }?.let { BasketItem(it, line.quantity) } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _form = MutableStateFlow(BasketForm())
    val form: StateFlow<BasketForm> = _form
    private val events = Channel<BasketEvent>(Channel.BUFFERED)
    val eventFlow = events.receiveAsFlow()

    fun setQuantity(item: BasketItem, quantity: Int) = basket.setQuantity(item.design.id, quantity)
    fun remove(item: BasketItem) = basket.remove(item.design.id)
    fun setInstructions(text: String) = _form.update { it.copy(instructions = text.take(ManufacturingRequest.MAX_INSTRUCTIONS)) }
    fun setUnderstood(value: Boolean) = _form.update { it.copy(understood = value) }

    fun send(photosMissing: Boolean) {
        val list = items.value.orEmpty()
        val form = _form.value
        if (list.isEmpty() || form.sending || !form.understood || photosMissing || list.any { basketProblems(it.design).isNotEmpty() }) return
        _form.update { it.copy(sending = true) }
        viewModelScope.launch {
            val products = catalog.products()
            val pieces = list.map { item ->
                val design = item.design.copy(isComplete = true)
                RequestPiece(design, products.firstOrNull { it.category == design.category }?.id ?: design.category.id, RequestPieces.productNameFor(design), item.quantity)
            }
            val first = pieces.first()
            val result = orders.submit(ManufacturingRequest(first.design, first.productId, form.instructions.trim(), basket = pieces))
            _form.update { it.copy(sending = false) }
            when (result) {
                is RemoteResult.Success -> {
                    basket.clear()
                    _form.value = BasketForm()
                    events.send(BasketEvent.Sent(result.value, pieces.map { it.design }))
                }
                else -> events.send(BasketEvent.Failed(result.failureMessage()))
            }
        }
    }
}

sealed interface BasketEvent {
    data class Sent(val orderId: Long, val designs: List<Design>) : BasketEvent
    data class Failed(val message: String) : BasketEvent
}

/**
 * The basket: several designs sent as one request, with one price and one collection. Quantities let a customer
 * order, say, four coasters of the same design.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasketScreen(onBack: () -> Unit, onSent: (orderId: Long) -> Unit, onOpenStudio: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as WoodimensionApplication).container
    val viewModel: BasketViewModel = viewModel(factory = viewModelFactory { initializer { BasketViewModel(container.basket, container.designs, container.catalog, container.orders) } })
    val items by viewModel.items.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val haptics = rememberWoodHaptics()
    val fade = rememberScreenFade()
    val snackbar = remember { SnackbarHostState() }
    // Photos live only on this phone: every one must still be here before the basket can be sent.
    var photosMissing by remember { mutableStateOf(false) }
    LaunchedEffect(items) {
        photosMissing = items.orEmpty().any { (d) ->
            (d.hasPhoto && DesignPhotos.file(context, d.photo) == null) || (d.hasBackPhoto && DesignPhotos.file(context, d.backPhoto) == null)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is BasketEvent.Sent -> {
                    event.designs.forEachIndexed { i, d -> DesignPhotos.keepForOrder(context, d, event.orderId, piece = i) }
                    haptics.confirm()
                    onSent(event.orderId)
                }
                is BasketEvent.Failed -> {
                    haptics.reject()
                    snackbar.showSnackbar(event.message)
                }
            }
        }
    }
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(colors = fade.barColors(), title = { Text("Basket", modifier = Modifier.padding(start = 8.dp)) }, navigationIcon = { CircleBackButton(onBack) })
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val list = items ?: return@Scaffold
        if (list.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.ShoppingBasket, title = "Your basket is empty",
                message = "On a design's Review & request page, choose Add to basket to send several designs together: one request, one price, one collection.",
                actionLabel = "Open Creative Studio", onAction = onOpenStudio,
                modifier = Modifier.padding(padding).padding(top = 48.dp),
            )
            return@Scaffold
        }
        val pieceCount = list.sumOf { it.quantity }
        val total = list.sumOf { PriceEstimator.estimate(it.design).cents * it.quantity }
        val problems = list.flatMap { item -> basketProblems(item.design).map { "${item.design.name} ${it}." } } +
            (if (photosMissing) listOf("A photo isn't on this phone any more. Add it again in Creative Studio.") else emptyList())
        val canSend = form.understood && !form.sending && problems.isEmpty() && viewModel.availability.canUse
        LazyColumn(
            modifier = Modifier.fillMaxSize().fadingContent(fade),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Sent together as one request: one price and one collection. Woodimension confirms the price before anything is made.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(list, key = { it.design.id }) { item -> BasketRow(item, onQuantity = { haptics.tick(); viewModel.setQuantity(item, it) }, onRemove = { haptics.tick(); viewModel.remove(item) }) }
            item { BasketTotals(pieceCount, total, list.map { it.design.category.id to it.quantity }) }
            item {
                OutlinedTextField(
                    value = form.instructions, onValueChange = viewModel::setInstructions,
                    label = { Text("Instructions for Woodimension (optional)") },
                    supportingText = { Text("${form.instructions.length}/${ManufacturingRequest.MAX_INSTRUCTIONS}. Please don't include addresses or other personal details.") },
                    minLines = 3, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(value = form.understood, role = Role.Checkbox, onValueChange = viewModel::setUnderstood),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = form.understood, onCheckedChange = null)
                    Spacer(Modifier.width(12.dp))
                    Text("I understand this is a request, not an order. Woodimension checks each design and confirms the final price before anything is made. No payment is taken in the app.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (list.any { it.design.hasPhoto || it.design.hasBackPhoto }) {
                item {
                    Text(
                        "Photos aren't sent with the request: Woodimension doesn't collect photos. After sending, email them yourself from the request's page in My orders.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            when (val a = viewModel.availability) {
                is ServiceAvailability.NotConfigured -> item { DemoNotice("Sending a basket needs Woodimension's online service, which this build doesn't have. Send each design from its own Review & request page instead.") }
                ServiceAvailability.Sample -> item { DemoNotice("Demo build: the request goes to a sample service on this phone, not to Woodimension.") }
                ServiceAvailability.Available -> Unit
            }
            items(problems) { Text("•  $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
            item {
                ExpressiveButton(
                    text = if (form.sending) "Sending request…" else "Request $pieceCount ${if (pieceCount == 1) "piece" else "pieces"}",
                    onClick = { viewModel.send(photosMissing) },
                    enabled = canSend,
                    large = true,
                    leading = if (form.sending) ({ ShapeShuffleIndicator(active = true) }) else null,
                    icon = Icons.AutoMirrored.Rounded.Send,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun BasketRow(item: BasketItem, onQuantity: (Int) -> Unit, onRemove: () -> Unit) {
    val estimate = PriceEstimator.estimate(item.design)
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                DesignPreview(item.design, Modifier.size(88.dp), holeColor = MaterialTheme.colorScheme.surfaceContainer)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.design.name, style = MaterialTheme.typography.titleSmall)
                Text(item.design.category.shortName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${estimate.label} each", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onQuantity(item.quantity - 1) }, enabled = item.quantity > 1) { Icon(Icons.Rounded.Remove, contentDescription = "One fewer") }
                    Text("${item.quantity}", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { onQuantity(item.quantity + 1) }, enabled = item.quantity < RequestPieces.MAX_QUANTITY) { Icon(Icons.Rounded.Add, contentDescription = "One more") }
                }
            }
            IconButton(onClick = onRemove) { Icon(Icons.Rounded.Delete, contentDescription = "Remove ${item.design.name} from the basket") }
        }
    }
}


/** The basket's total, its multi-piece discount (pricing.json), the next discount step, and how long it usually takes. */
@Composable
private fun BasketTotals(pieces: Int, totalCents: Int, kinds: List<Pair<String, Int>>) {
    val off = com.woodimension.app.data.model.MultiPiece.percentOff(pieces)
    val after = com.woodimension.app.data.model.MultiPiece.discounted(totalCents, pieces)
    val next = com.woodimension.app.data.model.MultiPiece.nextStep(pieces)
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("$pieces ${if (pieces == 1) "piece" else "pieces"}", style = MaterialTheme.typography.titleMedium)
            if (off > 0) {
                Text("About ${PriceEstimate.euros(totalCents)} before the discount", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$off% off for $pieces pieces: about ${PriceEstimate.euros(after)} in all", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            } else {
                Text("About ${PriceEstimate.euros(totalCents)} in all", style = MaterialTheme.typography.titleMedium)
            }
            next?.let { (need, pct) ->
                val more = need - pieces
                Text("Add $more more ${if (more == 1) "piece" else "pieces"} for $pct% off the whole request.", style = MaterialTheme.typography.bodySmall)
            }
            com.woodimension.app.data.model.MultiPiece.separateNote(kinds)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            com.woodimension.app.data.model.MultiPiece.readyLabel(pieces, kinds.map { it.first })?.let {
                Text("$it. Woodimension confirms the price and the date.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
