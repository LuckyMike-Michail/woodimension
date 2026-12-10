package com.woodimension.app.data.repository

import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.data.local.OrderDao
import com.woodimension.app.data.local.OrderEntity
import com.woodimension.app.data.local.ProductionEventEntity
import com.woodimension.app.data.model.ManufacturingRequest
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.RequestChannel
import com.woodimension.app.data.model.ProductionEvent
import com.woodimension.app.data.remote.OrderService
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.remote.WireFormat
import com.woodimension.app.data.remote.failureMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate

/** Whether the orders on screen are fresh from Woodimension or the copy saved on the phone. */
sealed interface OrderSyncState {
    data object Idle : OrderSyncState
    data object Refreshing : OrderSyncState
    data class Current(val at: Instant) : OrderSyncState

    /** Couldn't refresh; what's shown is the saved copy from [lastSynced] (if any). */
    data class Cached(val message: String, val lastSynced: Instant?) : OrderSyncState
    data class NotAvailable(val message: String) : OrderSyncState
}

/**
 * Manufacturing requests and orders.
 *
 * Woodimension's ordering service is the source of truth. This repository sends requests,
 * fetches the customer's orders and keeps a copy in Room so they can be read offline. It never
 * moves an order forward, confirms an order or sets a price by itself: those come only from
 * the service (that is, from Woodimension staff).
 */
class OrderRepository(
    private val dao: OrderDao,
    private val service: OrderService,
    /** Called after each successful refresh (re-checks the From Concept to Reality badge). */
    private val onOrdersRefreshed: suspend (List<Order>) -> Unit = {},
) {
    val availability: ServiceAvailability get() = service.availability

    private val _sync = MutableStateFlow<OrderSyncState>(
        (service.availability as? ServiceAvailability.NotConfigured)?.let { OrderSyncState.NotAvailable(it.reason) } ?: OrderSyncState.Idle,
    )
    val sync: StateFlow<OrderSyncState> = _sync.asStateFlow()

    /** When the last refresh succeeded in this session. */
    @Volatile private var lastSuccess: Instant? = null

    val orders: Flow<List<Order>> = combine(dao.observeAll(), dao.observeAllEvents()) { rows, events ->
        val byOrder = events.groupBy { it.orderId }
        rows.map { it.toDomain(byOrder[it.id].orEmpty()) }
    }

    fun order(id: Long): Flow<Order?> = combine(dao.observeById(id), dao.observeEvents(id)) { row, events ->
        row?.toDomain(events)
    }

    /** Fetches the latest from Woodimension. On failure the saved copy stays and is marked as such. */
    suspend fun refresh(): RemoteResult<List<Order>> {
        val availability = service.availability
        if (availability is ServiceAvailability.NotConfigured) {
            _sync.value = OrderSyncState.NotAvailable(availability.reason)
            return RemoteResult.NotConfigured
        }
        _sync.value = OrderSyncState.Refreshing
        val result = try {
            service.myOrders()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppErrorLog.record("Orders refresh", e)
            RemoteResult.ServerError(e.javaClass.simpleName)
        }
        val now = Instant.now()
        when (result) {
            is RemoteResult.Success -> {
                result.value.forEach { store(it, syncedAt = now) }
                dao.deleteMissing(result.value.map { it.reference }.ifEmpty { listOf("") })
                lastSuccess = now
                _sync.value = OrderSyncState.Current(now)
                onOrdersRefreshed(result.value)
            }
            else -> _sync.value = OrderSyncState.Cached(result.failureMessage(), lastSynced = lastSuccess)
        }
        return result
    }

    /**
     * Sends a manufacturing request. On success the new request is saved and its local id
     * returned. It is a request, not an order, until Woodimension approves it.
     */
    suspend fun submit(request: ManufacturingRequest): RemoteResult<Long> {
        if (service.availability is ServiceAvailability.NotConfigured) return RemoteResult.NotConfigured
        val result = try {
            service.submit(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppErrorLog.record("Order submit", e)
            RemoteResult.ServerError(e.javaClass.simpleName)
        }
        return when (result) {
            is RemoteResult.Success -> RemoteResult.Success(store(result.value.copy(designId = request.design.id), Instant.now()))
            RemoteResult.Offline -> RemoteResult.Offline
            RemoteResult.Forbidden -> RemoteResult.Forbidden
            is RemoteResult.Rejected -> RemoteResult.Rejected(result.message)
            is RemoteResult.ServerError -> RemoteResult.ServerError(result.message)
            RemoteResult.NotConfigured -> RemoteResult.NotConfigured
        }
    }

    /** Demo build only: moves a sample order to its next stage, then fetches the orders again. */
    suspend fun demoNextStep(order: Order): RemoteResult<Unit> {
        val result = runCatching { service.demoNextStep(order.reference) }.getOrElse { RemoteResult.ServerError(it.javaClass.simpleName) }
        if (result is RemoteResult.Success) refresh()
        return result
    }

    /** Withdraws a request that hasn't been approved yet, then fetches the order again so the screen shows what the server has. */
    suspend fun cancel(order: Order): RemoteResult<Unit> {
        if (!order.canCancel) return RemoteResult.Rejected("This request can't be cancelled any more.")
        val result = try {
            service.cancel(order.reference)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppErrorLog.record("Order cancel", e)
            RemoteResult.ServerError(e.javaClass.simpleName)
        }
        if (result is RemoteResult.Success) refresh()
        return result
    }

    /**
     * Keeps a request that was emailed or saved as a PDF (while the online service isn't set
     * up) in My orders, at "Design submitted". It never moves on by itself: only Woodimension's
     * service could update it, and there isn't one yet.
     */
    suspend fun saveOffline(request: ManufacturingRequest, productName: String, via: RequestChannel, reference: String): Long {
        val now = Instant.now()
        return store(
            Order(
                reference = reference,
                designId = request.design.id,
                design = request.design,
                productName = productName,
                stage = OrderStage.Submitted,
                submittedAt = now,
                customerInstructions = request.customerInstructions,
                message = if (via == RequestChannel.Email) {
                    "Sent by email. Woodimension will reply by email; this page won't update by itself until the app's online service exists."
                } else {
                    "Saved as a PDF to send to Woodimension yourself. This page won't update by itself until the app's online service exists."
                },
                events = listOf(ProductionEvent(OrderStage.Submitted, null, now)),
                updatedAt = now,
                sentVia = via,
            ),
            now,
        )
    }

    /** Remembers which stage the customer has seen, so only later changes are animated. */
    suspend fun markSeen(order: Order) {
        if (order.lastSeenStage != order.stage) dao.markSeen(order.localId, order.stage.id)
    }

    suspend fun clear() = dao.clear()

    private suspend fun store(order: Order, syncedAt: Instant): Long = dao.replace(
        OrderEntity(
            reference = order.reference,
            designId = order.designId,
            designJson = WireFormat.designToJson(order.design).toString(),
            productName = order.productName,
            stage = order.stage.id,
            issue = order.issue?.id,
            submittedAt = order.submittedAt.toEpochMilli(),
            estimatedCollectionEpochDay = order.estimatedCollection?.toEpochDay(),
            confirmedPriceCents = order.confirmedPriceCents,
            currency = order.currency,
            customerInstructions = order.customerInstructions,
            message = order.message,
            updatedAt = order.updatedAt.toEpochMilli(),
            lastSyncedAt = syncedAt.toEpochMilli(),
            isSample = order.isSample,
            lastSeenStage = null,
            sentVia = order.sentVia.id,
            pickupSecret = order.pickupSecret,
            itemsJson = if (order.items.isEmpty()) "" else com.woodimension.app.data.model.RequestPieces.toJson(order.items).toString(),
        ),
        order.events.map { e ->
            ProductionEventEntity(orderId = 0, stage = e.stage?.id, issue = e.issue?.id, at = e.at.toEpochMilli(), message = e.message)
        },
    )
}

internal fun OrderEntity.toDomain(events: List<ProductionEventEntity>) = Order(
    localId = id,
    reference = reference,
    designId = designId,
    design = WireFormat.designFromJson(runCatching { JSONObject(designJson) }.getOrDefault(JSONObject()), designId ?: 0),
    productName = productName,
    stage = OrderStage.fromId(stage) ?: OrderStage.Submitted,
    issue = OrderIssue.fromId(issue),
    submittedAt = Instant.ofEpochMilli(submittedAt),
    estimatedCollection = estimatedCollectionEpochDay?.let(LocalDate::ofEpochDay),
    confirmedPriceCents = confirmedPriceCents,
    currency = currency,
    customerInstructions = customerInstructions,
    message = message,
    events = events.map { ProductionEvent(OrderStage.fromId(it.stage), OrderIssue.fromId(it.issue), Instant.ofEpochMilli(it.at), it.message) },
    updatedAt = Instant.ofEpochMilli(updatedAt),
    lastSyncedAt = lastSyncedAt?.let(Instant::ofEpochMilli),
    isSample = isSample,
    lastSeenStage = OrderStage.fromId(lastSeenStage),
    sentVia = RequestChannel.fromId(sentVia),
    pickupSecret = pickupSecret,
    items = if (itemsJson.isBlank()) emptyList() else com.woodimension.app.data.model.RequestPieces.fromJson(runCatching { org.json.JSONArray(itemsJson) }.getOrNull()),
)
