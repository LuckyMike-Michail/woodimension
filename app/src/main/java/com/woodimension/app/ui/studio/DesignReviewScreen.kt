package com.woodimension.app.ui.studio

import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.material.icons.rounded.PictureAsPdf
import com.woodimension.app.data.orders.OrdersConfig
import com.woodimension.app.data.orders.RequestDocument
import com.woodimension.app.data.model.RequestChannel
import com.woodimension.app.data.model.DesignReference
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.ManufacturingRequest
import com.woodimension.app.data.photos.DesignPhotos
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.remote.failureMessage
import com.woodimension.app.data.repository.CatalogRepository
import com.woodimension.app.data.repository.DesignRepository
import com.woodimension.app.data.repository.OrderRepository
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.EmptyState
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.InfoRow
import com.woodimension.app.designsystem.component.ShapeShuffleIndicator
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.navigation.Routes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DesignReviewUiState(
    val loaded: Boolean = false,
    val design: Design? = null,
    /** The catalogue product for this design: the source of the name, size and price range. */
    val product: CatalogProduct? = null,
    val instructions: String = "",
    val understood: Boolean = false,
    val sending: Boolean = false,
    val availability: ServiceAvailability = ServiceAvailability.Available,
    /** The design has a photo, but the photo file is no longer on this phone. */
    val photosMissing: Boolean = false,
) {
    val problems: List<String>
        get() = buildList {
            val d = design ?: return@buildList
            // With a photo, text is optional.
            if (d.text.isBlank() && !d.hasPhoto && !d.hasBackPhoto) add("Add personalised text or a photo.")
            if (d.category == com.woodimension.app.data.model.ProductCategory.Keychain && d.backCustom &&
                d.backContent == com.woodimension.app.data.model.BackContent.Photo && !d.hasBackPhoto
            ) add("Add a photo for the back, or choose text or a picture for it.")
            if (photosMissing) add("Your photo isn't on this phone any more. Add it again in Creative Studio.")
            if (!d.wood.isAvailable) add("Choose a wood that's available now.")
        }

    val canSend: Boolean get() = design != null && problems.isEmpty() && understood && !sending && availability.canUse

    /** Release builds without the online service: the request goes as a PDF or by email instead. */
    val offline: Boolean get() = availability is ServiceAvailability.NotConfigured
    val canSendOffline: Boolean get() = offline && design != null && problems.isEmpty() && understood && !sending
}

sealed interface ReviewEvent {
    data class Sent(val orderId: Long) : ReviewEvent
    /** Saved in My orders after a PDF was saved or an email was prepared. */
    data class SavedOffline(val orderId: Long, val via: RequestChannel) : ReviewEvent
    data class Failed(val message: String) : ReviewEvent
}

class DesignReviewViewModel(
    savedStateHandle: SavedStateHandle,
    private val designs: DesignRepository,
    catalog: CatalogRepository,
    private val orders: OrderRepository,
) : ViewModel() {
    private val designId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_DESIGN_ID))
    private val _state = MutableStateFlow(DesignReviewUiState(availability = orders.availability))
    val state: StateFlow<DesignReviewUiState> = _state.asStateFlow()
    private val events = Channel<ReviewEvent>(Channel.BUFFERED)
    val eventFlow = events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val design = designs.get(designId)
            // The catalogue is the source of truth for the product's name, size and prices.
            val product = design?.let { d -> catalog.products().firstOrNull { it.category == d.category } }
            _state.update { it.copy(loaded = true, design = design, product = product) }
        }
    }

    /** A request document with a fresh reference, for "Save as PDF" or "Send by email". */
    fun offlineDocument(appVersion: String): RequestDocument? {
        val current = _state.value
        val design = current.design ?: return null
        if (!current.canSendOffline) return null
        val reference = "WDO-" + DesignReference.generate().removePrefix("WDD-")
        return RequestDocument.from(design, current.product, current.instructions, reference, appVersion)
    }

    /** Keeps the request in My orders once its PDF was saved or its email prepared. */
    fun savedOffline(document: RequestDocument, via: RequestChannel) {
        val current = _state.value
        val design = current.design ?: return
        viewModelScope.launch {
            val id = orders.saveOffline(
                ManufacturingRequest(design.copy(isComplete = true), current.product?.id, current.instructions.trim()),
                productName = "${design.category.shortName}: ${design.name}",
                via = via,
                reference = document.reference,
            )
            events.send(ReviewEvent.SavedOffline(id, via))
        }
    }

    fun setInstructions(text: String) = _state.update { it.copy(instructions = text.take(ManufacturingRequest.MAX_INSTRUCTIONS)) }
    fun setUnderstood(value: Boolean) = _state.update { it.copy(understood = value) }
    fun setPhotosMissing(value: Boolean) = _state.update { it.copy(photosMissing = value) }

    fun send() {
        val current = _state.value
        val design = current.design ?: return
        if (!current.canSend) return
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            val result = orders.submit(ManufacturingRequest(design.copy(isComplete = true), current.product?.id, current.instructions.trim()))
            _state.update { it.copy(sending = false) }
            when (result) {
                is RemoteResult.Success -> events.send(ReviewEvent.Sent(result.value))
                else -> events.send(ReviewEvent.Failed(result.failureMessage()))
            }
        }
    }
}

/**
 * Review before requesting manufacturing: everything about the design in one place, an
 * optional note to Woodimension, and a clear statement that this is a request, not an order.
 */
@Composable
fun DesignReviewScreen(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onSent: (orderId: Long) -> Unit,
    onOpenBasket: () -> Unit = {},
    viewModel: DesignReviewViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    // A design's photo lives only on this phone: check it's still here before it can be requested.
    LaunchedEffect(state.design) {
        val d = state.design ?: return@LaunchedEffect
        viewModel.setPhotosMissing(
            (d.hasPhoto && DesignPhotos.file(context, d.photo) == null) || (d.hasBackPhoto && DesignPhotos.file(context, d.backPhoto) == null),
        )
    }
    val haptics = rememberWoodHaptics()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ReviewEvent.Sent -> {
                    state.design?.let { DesignPhotos.keepForOrder(context, it, event.orderId) }
                    haptics.confirm()
                    onSent(event.orderId)
                }
                is ReviewEvent.Failed -> {
                    haptics.reject()
                    snackbar.showSnackbar(event.message)
                }
                is ReviewEvent.SavedOffline -> {
                    state.design?.let { DesignPhotos.keepForOrder(context, it, event.orderId) }
                    haptics.confirm()
                    onSent(event.orderId)
                }
            }
        }
    }
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Review your design", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val design = state.design
        when {
            !state.loaded -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { WoodLoadingIndicator() }
            design == null -> EmptyState(
                icon = Icons.Rounded.Brush, title = "Design not found",
                message = "Save the design in Creative Studio first.", actionLabel = "Go back", onAction = onBack,
                modifier = Modifier.padding(padding).padding(top = 48.dp),
            )
            else -> ReviewContent(state, design, viewModel, onEdit, onOpenBasket, Modifier.fadingContent(fade).paddingExceptTop(padding), topInset = padding.calculateTopPadding())
        }
    }
}

@Composable
private fun ReviewContent(state: DesignReviewUiState, design: Design, viewModel: DesignReviewViewModel, onEdit: () -> Unit, onOpenBasket: () -> Unit, modifier: Modifier, topInset: Dp = 0.dp) {
    val product = state.product
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val previewLayer = rememberGraphicsLayer()
    val appVersion = remember(context) { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    var pdfDocument by remember { mutableStateOf<RequestDocument?>(null) }
    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val document = pdfDocument ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = RequestFiles.writeToUri(context, uri, document, RequestFiles.capture(previewLayer))
            if (ok) viewModel.savedOffline(document, RequestChannel.Pdf)
        }
    }
    Box(modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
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
            Surface(shape = RoundedCornerShape(36.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                DesignPreview(
                    design,
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.4f)
                        .padding(12.dp)
                        // Recorded as it's drawn, for the preview in the request PDF.
                        .drawWithContent {
                            previewLayer.record { this@drawWithContent.drawContent() }
                            drawLayer(previewLayer)
                        },
                    holeColor = MaterialTheme.colorScheme.surfaceContainer,
                )
            }
            Text(product?.name ?: design.category.displayName, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text(design.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    InfoRow("Design reference", design.reference.ifBlank { "Given when saved" })
                    InfoRow("Material", "${design.wood.displayName} wood")
                    val unit = com.woodimension.app.designsystem.LocalMeasurementUnit.current
                    InfoRow("Dimensions", design.dimensionsFor(product, unit))
                    InfoRow("Estimated price", design.priceFor(product))
                    design.summaryRows(unit).filterNot { it.first in setOf("Material", "Dimensions", "Estimated price", "Product") }.forEach { (label, value) -> InfoRow(label, value) }
                }
            }
            TextButton(onClick = onEdit) {
                Icon(Icons.Rounded.Brush, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Edit the design")
            }

            // How long one piece usually takes, and the multi-piece discount a basket would get.
            val firstStep = com.woodimension.app.data.model.MultiPiece.nextStep(1)
            Text(
                listOfNotNull(
                    com.woodimension.app.data.model.MultiPiece.readyLabel(1, listOfNotNull(state.design?.category?.id))?.let { "$it (Woodimension confirms the date)." },
                    firstStep?.let { (n, pct) -> "Ordering more? Put $n or more pieces in a basket for $pct% off." },
                ).joinToString(" "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = state.instructions,
                onValueChange = viewModel::setInstructions,
                label = { Text("Instructions for Woodimension (optional)") },
                placeholder = { Text("For example: centre the text a little lower") },
                supportingText = { Text("${state.instructions.length}/${ManufacturingRequest.MAX_INSTRUCTIONS}. Please don't include addresses or other personal details.") },
                minLines = 3,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(value = state.understood, role = Role.Checkbox, onValueChange = viewModel::setUnderstood)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = state.understood, onCheckedChange = null)
                Spacer(Modifier.width(12.dp))
                Text(
                    "I understand this is a request, not an order. Woodimension checks the design and how it can be made, and confirms the final price before anything is made. No payment is taken in the app.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            when (val availability = state.availability) {
                is ServiceAvailability.NotConfigured -> DemoNotice(availability.reason)
                ServiceAvailability.Sample -> DemoNotice("Demo build: the request goes to a sample service on this phone, not to Woodimension.")
                ServiceAvailability.Available -> Text(
                    "Pressing Send sends this design and your note to Woodimension's online service, with a random guest identity (no name, email or phone number). " +
                        "Please don't put personal details in the note. See Profile › Privacy information.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (design.hasPhoto || design.hasBackPhoto) {
                Text(
                    if (state.offline) "Your photo is attached to the email for you to send. It isn't uploaded anywhere."
                    else "Your photo isn't sent with the request: Woodimension doesn't collect photos. After sending, email it to Woodimension yourself from the request's page in My orders. Woodimension checks every photo before engraving and deletes it once your request ends.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            state.problems.forEach { problem ->
                Text("•  $problem", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }

            if (state.offline) {
                // No online ordering service yet: send the request as a PDF or by email instead.
                Text(
                    "Until Woodimension's online service is ready, send your request as a PDF" +
                        (if (OrdersConfig.emailAvailable) " or by email" else "") +
                        ". It's kept in My orders, but its tracking won't update by itself.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (OrdersConfig.emailAvailable) {
                    ExpressiveButton(
                        text = "Send by email",
                        onClick = {
                            val document = viewModel.offlineDocument(appVersion) ?: return@ExpressiveButton
                            scope.launch {
                                if (RequestFiles.email(context, document, RequestFiles.capture(previewLayer), photos = DesignPhotos.croppedForEmail(context, design))) viewModel.savedOffline(document, RequestChannel.Email)
                            }
                        },
                        enabled = state.canSendOffline,
                        large = true,
                        icon = Icons.AutoMirrored.Rounded.Send,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                ExpressiveButton(
                    text = "Save as PDF",
                    onClick = {
                        val document = viewModel.offlineDocument(appVersion) ?: return@ExpressiveButton
                        pdfDocument = document
                        savePdf.launch("Woodimension request ${document.reference}.pdf")
                    },
                    enabled = state.canSendOffline,
                    large = !OrdersConfig.emailAvailable,
                    style = if (OrdersConfig.emailAvailable) ExpressiveButtonStyle.Tonal else ExpressiveButtonStyle.Filled,
                    icon = Icons.Rounded.PictureAsPdf,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                ExpressiveButton(
                    text = if (state.sending) "Sending request…" else "Request manufacturing",
                    onClick = viewModel::send,
                    enabled = state.canSend,
                    large = true,
                    leading = if (state.sending) ({ ShapeShuffleIndicator(active = true) }) else null,
                    icon = Icons.AutoMirrored.Rounded.Send,
                    modifier = Modifier.fillMaxWidth(),
                )
                // Or send it together with other designs: one request, one price, one collection.
                val basket = (context.applicationContext as com.woodimension.app.WoodimensionApplication).container.basket
                var basketFull by remember { mutableStateOf(false) }
                ExpressiveButton(
                    text = "Add to basket",
                    onClick = { if (basket.add(design.id)) onOpenBasket() else basketFull = true },
                    enabled = state.problems.isEmpty() && !state.sending && design.isSaved,
                    style = ExpressiveButtonStyle.Tonal,
                    icon = Icons.Rounded.ShoppingBasket,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (basketFull) {
                    Text("The basket holds up to ${com.woodimension.app.data.model.RequestPieces.MAX_PIECES} different designs. Send it first, then start another.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
