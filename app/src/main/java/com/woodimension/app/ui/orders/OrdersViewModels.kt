package com.woodimension.app.ui.orders

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderCategory
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.repository.DesignRepository
import com.woodimension.app.data.repository.OrderRepository
import com.woodimension.app.data.repository.OrderSyncState
import com.woodimension.app.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OrdersUiState(
    val loaded: Boolean = false,
    val drafts: List<Design> = emptyList(),
    val orders: List<Order> = emptyList(),
    val selected: OrderCategory = OrderCategory.AwaitingApproval,
    val sync: OrderSyncState = OrderSyncState.Idle,
    val availability: ServiceAvailability = ServiceAvailability.Available,
) {
    fun count(category: OrderCategory): Int =
        if (category == OrderCategory.Drafts) drafts.size else orders.count { it.category == category }

    val visibleOrders: List<Order> get() = orders.filter { it.category == selected }
}

class OrdersViewModel(
    private val orders: OrderRepository,
    designs: DesignRepository,
) : ViewModel() {
    private val selected = MutableStateFlow<OrderCategory?>(null)

    val uiState: StateFlow<OrdersUiState> = combine(orders.orders, designs.designs, orders.sync, selected) { list, drafts, sync, chosen ->
        OrdersUiState(
            loaded = true,
            drafts = drafts,
            orders = list,
            // Open on the first group that has something in it, so the screen isn't empty.
            selected = chosen ?: OrderCategory.entries.firstOrNull { c ->
                if (c == OrderCategory.Drafts) false else list.any { it.category == c }
            } ?: if (drafts.isNotEmpty()) OrderCategory.Drafts else OrderCategory.AwaitingApproval,
            sync = sync,
            availability = orders.availability,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrdersUiState(availability = orders.availability))

    init {
        refresh()
    }

    fun select(category: OrderCategory) {
        selected.value = category
    }

    fun refresh() {
        viewModelScope.launch { orders.refresh() }
    }
}

/** What the customer had already seen of an order when they opened it. */
data class SeenBefore(val stage: OrderStage?) {
    /**
     * Where the progress bar starts filling from (in segments): from empty the first time an
     * order is opened, from the last stage seen if Woodimension has moved it on since, or
     * already full if nothing changed.
     */
    fun animateFrom(current: OrderStage): Float = when {
        stage == null -> 0f
        stage.ordinal < current.ordinal -> stage.ordinal + 1f
        else -> current.ordinal + 1f
    }
}

data class OrderDetailUiState(
    val loaded: Boolean = false,
    val order: Order? = null,
    /** Null until worked out; the progress bar waits for it so it animates only what's new. */
    val seenBefore: SeenBefore? = null,
    val sync: OrderSyncState = OrderSyncState.Idle,
    val cancel: CancelState = CancelState.Idle,
)

/** Where cancelling a request has got to. Only the server's answer counts: nothing is shown as cancelled until it says so. */
sealed interface CancelState {
    data object Idle : CancelState
    data object Working : CancelState
    data class Failed(val message: String) : CancelState
}

class OrderDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val orders: OrderRepository,
) : ViewModel() {
    private val orderId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_ORDER_ID))
    private val seenBefore = MutableStateFlow<SeenBefore?>(null)

    private val cancelState = MutableStateFlow<CancelState>(CancelState.Idle)

    val uiState: StateFlow<OrderDetailUiState> = combine(orders.order(orderId), seenBefore, orders.sync, cancelState) { order, seen, sync, cancel ->
        OrderDetailUiState(loaded = true, order = order, seenBefore = seen, sync = sync, cancel = cancel)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderDetailUiState())

    init {
        viewModelScope.launch {
            val first = orders.order(orderId).first() ?: return@launch
            seenBefore.value = SeenBefore(first.lastSeenStage)
            orders.markSeen(first)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            orders.refresh()
            orders.order(orderId).first()?.let { orders.markSeen(it) }
        }
    }

    fun cancelRequest() {
        if (cancelState.value == CancelState.Working) return
        viewModelScope.launch {
            val order = orders.order(orderId).first() ?: return@launch
            cancelState.value = CancelState.Working
            val result = orders.cancel(order)
            cancelState.value = when (result) {
                is RemoteResult.Success -> CancelState.Idle
                is RemoteResult.Rejected -> CancelState.Failed(result.message)
                RemoteResult.Offline -> CancelState.Failed("Couldn't reach Woodimension. Check your connection and try again; nothing was cancelled.")
                else -> CancelState.Failed("Couldn't cancel the request. Nothing was changed; please try again.")
            }
        }
    }

    /** Demo build only: moves this sample order on (see OrderService.demoNextStep). */
    fun demoNextStep() {
        viewModelScope.launch {
            val order = orders.order(orderId).first() ?: return@launch
            orders.demoNextStep(order)
            orders.order(orderId).first()?.let { orders.markSeen(it) }
        }
    }

    fun dismissCancelProblem() {
        if (cancelState.value is CancelState.Failed) cancelState.value = CancelState.Idle
    }
}
