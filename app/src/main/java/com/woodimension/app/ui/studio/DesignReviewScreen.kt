package com.woodimension.app.ui.studio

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
) {
    val problems: List<String>
        get() = buildList {
            val d = design ?: return@buildList
            if (d.text.isBlank()) add("Add personalised text.")
            if (!d.wood.isAvailable) add("Choose a wood that's available now.")
        }

    val canSend: Boolean get() = design != null && problems.isEmpty() && understood && !sending && availability.canUse
}

sealed interface ReviewEvent {
    data class Sent(val orderId: Long) : ReviewEvent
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

    fun setInstructions(text: String) = _state.update { it.copy(instructions = text.take(ManufacturingRequest.MAX_INSTRUCTIONS)) }
    fun setUnderstood(value: Boolean) = _state.update { it.copy(understood = value) }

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
    viewModel: DesignReviewViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val haptics = rememberWoodHaptics()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ReviewEvent.Sent -> {
                    haptics.confirm()
                    onSent(event.orderId)
                }
                is ReviewEvent.Failed -> {
                    haptics.reject()
                    snackbar.showSnackbar(event.message)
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
            else -> ReviewContent(state, design, viewModel, onEdit, Modifier.fadingContent(fade).paddingExceptTop(padding), topInset = padding.calculateTopPadding())
        }
    }
}

@Composable
private fun ReviewContent(state: DesignReviewUiState, design: Design, viewModel: DesignReviewViewModel, onEdit: () -> Unit, modifier: Modifier, topInset: Dp = 0.dp) {
    val product = state.product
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
                    design, Modifier.fillMaxWidth().aspectRatio(1.4f).padding(12.dp),
                    holeColor = MaterialTheme.colorScheme.surfaceContainer,
                )
            }
            Text(product?.name ?: design.category.displayName, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text(design.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    InfoRow("Design reference", design.reference.ifBlank { "Given when saved" })
                    InfoRow("Material", "${design.wood.displayName} wood")
                    InfoRow("Dimensions", product?.dimensionsLabel ?: "Not published yet")
                    InfoRow("Estimated price", product?.let { "${it.priceLabel} (catalogue range; Woodimension confirms the final price)" } ?: "Confirmed by Woodimension")
                    design.summaryRows().filterNot { it.first in setOf("Material", "Dimensions", "Product") }.forEach { (label, value) -> InfoRow(label, value) }
                }
            }
            TextButton(onClick = onEdit) {
                Icon(Icons.Rounded.Brush, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Edit the design")
            }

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
                ServiceAvailability.Available -> Unit
            }
            state.problems.forEach { problem ->
                Text("•  $problem", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }

            ExpressiveButton(
                text = if (state.sending) "Sending request…" else "Request manufacturing",
                onClick = viewModel::send,
                enabled = state.canSend,
                large = true,
                leading = if (state.sending) ({ ShapeShuffleIndicator(active = true) }) else null,
                icon = Icons.AutoMirrored.Rounded.Send,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
