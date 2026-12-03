package com.woodimension.studio.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.shared.OrderStatus
import com.woodimension.shared.StatusGroup
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.ActionResult
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.data.OrdersRepository
import com.woodimension.studio.data.StatusInput
import com.woodimension.studio.data.StudioOrder
import com.woodimension.studio.data.TimelineEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Which orders the list shows. */
enum class OrderFilter(val label: String, val matches: (StudioOrder) -> Boolean) {
    NeedsAttention("Needs attention", { it.status?.group == StatusGroup.Request }),
    InProduction("In production", { it.status?.group == StatusGroup.Order || it.status?.group == StatusGroup.Manufacturing }),
    Delivery("Ready or shipped", { it.status?.group == StatusGroup.Delivery }),
    Done("Completed", { it.status?.group == StatusGroup.Done }),
    Ended("Declined or cancelled", { it.status?.group == StatusGroup.Ended }),
    All("All", { true }),
}

sealed interface ActionState {
    data object Idle : ActionState
    data object Working : ActionState
    data class Failed(val message: String) : ActionState
}

class OrdersViewModel(cloud: StudioCloud) : ViewModel() {
    private val repository = OrdersRepository(cloud)

    /** How many recent orders to load; waiting requests always load in full. "Show older" raises it a page at a time. */
    private val limit = MutableStateFlow(OrdersRepository.PAGE_SIZE)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val orders: StateFlow<Loadable<List<StudioOrder>>> =
        limit.flatMapLatest { repository.orders(it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)
    /** True when the last page came back full, so there may be older orders. */
    fun mayHaveMore(loaded: Int): Boolean = loaded >= limit.value
    fun showOlder() { limit.value += OrdersRepository.PAGE_SIZE }

    private val _filter = MutableStateFlow(OrderFilter.NeedsAttention)
    val filter: StateFlow<OrderFilter> = _filter.asStateFlow()
    fun setFilter(filter: OrderFilter) { _filter.value = filter }

    private val _selected = MutableStateFlow<String?>(null)
    val selected: StateFlow<String?> = _selected.asStateFlow()
    fun open(reference: String?) { _selected.value = reference; _action.value = ActionState.Idle }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val timeline: StateFlow<Loadable<List<TimelineEntry>>> = _selected
        .flatMapLatest { ref -> if (ref == null) flowOf(Loadable.Loading) else repository.timeline(ref) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)

    private val _action = MutableStateFlow<ActionState>(ActionState.Idle)
    val action: StateFlow<ActionState> = _action.asStateFlow()
    fun clearProblem() { if (_action.value is ActionState.Failed) _action.value = ActionState.Idle }

    /** Calls [onDone] when the server accepted the change. */
    fun move(order: StudioOrder, to: OrderStatus, input: StatusInput, onDone: () -> Unit) {
        if (_action.value == ActionState.Working) return
        _action.value = ActionState.Working
        viewModelScope.launch {
            when (val result = repository.setStatus(order, to, input)) {
                ActionResult.Done -> { _action.value = ActionState.Idle; onDone() }
                is ActionResult.Problem -> _action.value = ActionState.Failed(result.message)
            }
        }
    }
}
