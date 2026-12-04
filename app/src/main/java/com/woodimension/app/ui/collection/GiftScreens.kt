package com.woodimension.app.ui.collection

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.GiftCodes
import com.woodimension.app.data.model.GiftOffer
import com.woodimension.app.data.model.GiftOfferStatus
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.repository.CollectionRepository
import com.woodimension.app.data.repository.GiftRepository
import com.woodimension.app.data.repository.GiftResult
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

data class GiveGiftUiState(
    val loaded: Boolean = false,
    val product: RegisteredProduct? = null,
    val offer: GiftOffer? = null,
    val busy: Boolean = false,
    val message: String? = null,
    /** The gift was received: the piece has left this collection. */
    val given: Boolean = false,
)

class GiveGiftViewModel(
    savedStateHandle: SavedStateHandle,
    collection: CollectionRepository,
    private val gifts: GiftRepository,
) : ViewModel() {
    private val productId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_PRODUCT_ID))
    private val local = MutableStateFlow(GiveGiftUiState())
    private var lastProduct: RegisteredProduct? = null

    val availability: ServiceAvailability get() = gifts.availability
    val canSimulateAccept: Boolean get() = gifts.canSimulateAccept

    val state: StateFlow<GiveGiftUiState> = combine(collection.product(productId), gifts.offers, local) { product, offers, extra ->
        if (product != null) lastProduct = product
        extra.copy(loaded = true, product = product ?: lastProduct, offer = offers[productId])
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GiveGiftUiState())

    private fun run(block: suspend (RegisteredProduct) -> String?) {
        val product = state.value.product ?: return
        if (local.value.busy) return
        local.value = local.value.copy(busy = true, message = null)
        viewModelScope.launch {
            val message = block(product)
            local.value = local.value.copy(busy = false, message = message)
        }
    }

    fun create() = run { product -> (gifts.offer(product) as? GiftResult.Problem)?.message }

    fun check() = run { product ->
        when (val result = gifts.check(product)) {
            is GiftResult.Problem -> result.message
            is GiftResult.Done -> when (result.value) {
                GiftOfferStatus.Accepted -> { local.value = local.value.copy(given = true); null }
                GiftOfferStatus.Waiting -> "Not received yet. Check again later."
                GiftOfferStatus.Cancelled -> "That gift code was cancelled."
                GiftOfferStatus.Expired -> "That gift code expired. You can make a new one."
            }
        }
    }

    fun cancel() = run { product -> (gifts.cancel(product) as? GiftResult.Problem)?.message ?: "Gift code cancelled. The piece stays yours." }

    fun simulateAccept() = run { product ->
        (gifts.simulateAccept(product) as? GiftResult.Problem)?.message ?: "Demo: the other person accepted. Tap \"Check if it's been received\"."
    }
}

/** Give this piece to someone (from its passport). */
@Composable
fun GiveGiftScreen(
    onBack: () -> Unit,
    onGiven: () -> Unit,
    viewModel: GiveGiftViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = rememberWoodHaptics()
    var confirmCancel by remember { mutableStateOf(false) }
    val availability = viewModel.availability
    GiftScaffold("Give this piece", onBack) {
        val product = state.product
        if (!state.loaded) return@GiftScaffold
        if (product == null) {
            Text("This piece is no longer in your collection.")
            return@GiftScaffold
        }
        if (state.given) {
            LaunchedEffect(Unit) { haptics.confirm() }
            Text("Given to its new owner", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text("${product.productName} is now in their collection, with its passport. It has left yours, and your old registration code no longer works.")
            ExpressiveButton(text = "Done", onClick = onGiven, modifier = Modifier.fillMaxWidth())
            return@GiftScaffold
        }
        Text(product.productName, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text(
            "Give this piece to someone and it moves to their collection, passport and all. You get a gift code to pass on; " +
                "when they enter it in their Woodimension app, they become the owner.",
            style = MaterialTheme.typography.bodyLarge,
        )
        when (availability) {
            is ServiceAvailability.NotConfigured -> DemoNotice(availability.reason)
            ServiceAvailability.Sample -> DemoNotice("Demo: gift codes stay on this phone and nothing reaches Woodimension.")
            ServiceAvailability.Available -> Unit
        }
        val offer = state.offer
        if (offer == null) {
            ExpressiveButton(
                text = if (state.busy) "Making a gift code… this can take a moment" else "Make a gift code",
                icon = Icons.Rounded.Redeem,
                large = true,
                enabled = !state.busy && availability.canUse,
                onClick = { haptics.click(); viewModel.create() },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                if (availability == ServiceAvailability.Available) {
                    "To check the piece is yours, its private code is sent once to Woodimension's service, as when you registered it. " +
                        "It isn't stored or shown to anyone, and the person you give it to gets their own new code."
                } else {
                    "Only the piece's public serial number (${product.serialLabel}) is used to make the code."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gift code", style = MaterialTheme.typography.labelLarge)
                    Text(offer.code, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = 2.sp))
                    Text(
                        "Works once, until ${offer.expiresAt.atZone(ZoneId.systemDefault()).toLocalDate().format(com.woodimension.app.ui.common.IrishDates.date)}.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            ExpressiveButton(
                text = "Send the code",
                icon = Icons.Rounded.Share,
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, GiftCodes.shareText(offer, product.productName))
                    }
                    context.startActivity(Intent.createChooser(send, "Send the gift code"))
                },
                modifier = Modifier.fillMaxWidth(),
            )
            ExpressiveButton(
                text = "Check if it's been received",
                icon = Icons.Rounded.Refresh,
                style = ExpressiveButtonStyle.Tonal,
                enabled = !state.busy,
                onClick = viewModel::check,
                modifier = Modifier.fillMaxWidth(),
            )
            if (viewModel.canSimulateAccept) {
                TextButton(onClick = viewModel::simulateAccept, enabled = !state.busy) { Text("Demo: pretend the other person accepted") }
            }
            TextButton(onClick = { confirmCancel = true }, enabled = !state.busy) { Text("Cancel the gift") }
            Text(
                "The piece stays yours until they've entered the code. Until then you can cancel it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
    }
    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("Cancel the gift?") },
            text = { Text("The gift code stops working and the piece stays in your collection.") },
            confirmButton = { TextButton(onClick = { confirmCancel = false; viewModel.cancel() }) { Text("Cancel the gift") } },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Keep it") } },
        )
    }
}

class ReceiveGiftViewModel(private val gifts: GiftRepository) : ViewModel() {
    val availability: ServiceAvailability get() = gifts.availability
    var code by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var problem by mutableStateOf<String?>(null)
        private set
    var receivedId by mutableStateOf<Long?>(null)
        private set

    fun updateCode(value: String) {
        code = value.uppercase().take(16)
        problem = null
    }

    fun receive() {
        if (busy) return
        busy = true
        problem = null
        viewModelScope.launch {
            when (val result = gifts.receive(code)) {
                is GiftResult.Done -> receivedId = result.value
                is GiftResult.Problem -> problem = result.message
            }
            busy = false
        }
    }
}

/** Register › Received a gift: enter a gift code to add the piece to this collection. */
@Composable
fun ReceiveGiftScreen(
    onBack: () -> Unit,
    onReceived: (productId: Long) -> Unit,
    viewModel: ReceiveGiftViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val haptics = rememberWoodHaptics()
    LaunchedEffect(viewModel.receivedId) {
        viewModel.receivedId?.let { haptics.confirm(); onReceived(it) }
    }
    val availability = viewModel.availability
    GiftScaffold("Received a gift", onBack) {
        Text("Add a piece you were given", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text(
            "Enter the gift code the giver sent you. The piece joins your collection with its passport, and Woodimension gives you your own private registration code.",
            style = MaterialTheme.typography.bodyLarge,
        )
        when (availability) {
            is ServiceAvailability.NotConfigured -> DemoNotice(availability.reason)
            ServiceAvailability.Sample -> DemoNotice(
                "Demo: try the sample gift code" + (com.woodimension.app.data.remote.DemoServices.sampleGiftCode?.let { " $it" } ?: "") + ". Nothing reaches Woodimension.",
            )
            ServiceAvailability.Available -> Unit
        }
        OutlinedTextField(
            value = viewModel.code,
            onValueChange = viewModel::updateCode,
            label = { Text("Gift code") },
            placeholder = { Text("WDG-ABCD-EFGH") },
            singleLine = true,
            isError = viewModel.problem != null,
            supportingText = viewModel.problem?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        ExpressiveButton(
            text = if (viewModel.busy) "Checking… this can take a moment" else "Add to my collection",
            icon = Icons.Rounded.Redeem,
            large = true,
            enabled = !viewModel.busy && availability.canUse && viewModel.code.isNotBlank(),
            onClick = viewModel::receive,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GiftScaffold(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, modifier = Modifier.padding(start = 8.dp)) },
                navigationIcon = { CircleBackButton(onBack) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                content()
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
