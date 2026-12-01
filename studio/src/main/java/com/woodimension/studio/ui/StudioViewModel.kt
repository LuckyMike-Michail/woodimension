package com.woodimension.studio.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.Source
import com.woodimension.shared.Collections
import com.woodimension.shared.OrderStatus
import com.woodimension.shared.StatusGroup
import com.woodimension.studio.auth.AdminAuthRepository
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.cloud.await
import com.woodimension.studio.data.Loadable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

/** Real order counts, read from the backend. */
data class OrderCounts(val pending: Long, val inProduction: Long, val readyOrShipped: Long, val completed: Long) {
    val total: Long get() = pending + inProduction + readyOrShipped + completed
}

data class BackendStatus(val reachable: Boolean, val latencyMs: Long?, val detail: String)

class StudioViewModel(
    private val cloud: StudioCloud,
    val auth: AdminAuthRepository,
) : ViewModel() {
    private val _counts = MutableStateFlow<Loadable<OrderCounts>>(Loadable.Loading)
    val counts: StateFlow<Loadable<OrderCounts>> = _counts.asStateFlow()

    private val _status = MutableStateFlow<Loadable<BackendStatus>>(Loadable.Loading)
    val status: StateFlow<Loadable<BackendStatus>> = _status.asStateFlow()

    init {
        viewModelScope.launch { auth.resume() }
    }

    private val _refreshing = MutableStateFlow(false)
    /** True while the Overview is being reloaded (drives the pull-to-refresh spinner). */
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /**
     * Reloads the Overview. What is already on screen stays until the new answers arrive (only a screen with nothing yet
     * shows a spinner), so pulling down to refresh doesn't blank the page.
     */
    fun refresh() {
        if (!cloud.isAvailable || _refreshing.value) return
        _refreshing.value = true
        if (_counts.value !is Loadable.Loaded) _counts.value = Loadable.Loading
        if (_status.value !is Loadable.Loaded) _status.value = Loadable.Loading
        viewModelScope.launch {
            val status = async { checkBackend() }
            val counts = async { loadCounts() }
            _status.value = status.await()
            _counts.value = counts.await()
            _refreshing.value = false
        }
    }

    private suspend fun loadCounts(): Loadable<OrderCounts> = try {
        suspend fun count(group: Set<StatusGroup>): Long {
            val ids = OrderStatus.entries.filter { it.group in group && it !in setOf(OrderStatus.Declined, OrderStatus.Cancelled) }.map { it.id }
            return cloud.firestore.collection(Collections.ORDERS).whereIn("status", ids).count().get(AggregateSource.SERVER).await().count
        }
        Loadable.Loaded(
            OrderCounts(
                pending = count(setOf(StatusGroup.Request)),
                inProduction = count(setOf(StatusGroup.Order, StatusGroup.Manufacturing)),
                readyOrShipped = count(setOf(StatusGroup.Delivery)),
                completed = count(setOf(StatusGroup.Done)),
            ),
        )
    } catch (e: Exception) {
        Loadable.Failed(e.message?.take(140) ?: "Couldn't load orders.")
    }

    /** A real round trip to the database: reachable or not, and how long it took. */
    private suspend fun checkBackend(): Loadable<BackendStatus> {
        val started = System.currentTimeMillis()
        return try {
            cloud.firestore.collection(Collections.FEATURE_FLAGS).limit(1).get(Source.SERVER).await()
            Loadable.Loaded(BackendStatus(true, System.currentTimeMillis() - started, "Database answered."))
        } catch (e: Exception) {
            Loadable.Loaded(BackendStatus(false, null, e.message?.take(140) ?: "No answer."))
        }
    }
}
