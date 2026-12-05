package com.woodimension.app.data.remote

import com.woodimension.app.data.model.ManufacturingRequest
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.Poll
import com.woodimension.app.data.model.Vote

/**
 * Woodimension's online services: ordering, voting and (later) registration and notifications.
 *
 * No backend exists yet. The API the app expects is written down in docs/api/API_CONTRACT.md,
 * and the staff/admin side in docs/ADMIN_SETUP.md. Until a server is set up:
 * - release builds use the "not set up" services below, which never send anything and say so;
 * - debug and demo builds use clearly labelled sample services from `src/demoData` (like the
 *   sample registration codes), so the screens can be tried without a server.
 *
 * Security rules that only a server can enforce (and that the app must never try to enforce
 * by itself): who may see which orders, one vote per customer, single-use registration codes,
 * and staff-only actions. See [AccessRules].
 */
object RemoteConfig {
    /**
     * Base URL of Woodimension's API, e.g. "https://api.woodimension.example/v1". Must be
     * HTTPS. Blank until the server exists. Never put keys or secrets here: the app is public
     * and anything in it can be read.
     */
    const val API_BASE_URL: String = ""

    val isConfigured: Boolean get() = API_BASE_URL.startsWith("https://")
}

/** Whether an online feature can be used right now. */
sealed interface ServiceAvailability {
    data object Available : ServiceAvailability

    /** A sample service in the demo build: works, but nothing reaches Woodimension. */
    data object Sample : ServiceAvailability

    /** No server is set up for this feature. [reason] is shown to the customer. */
    data class NotConfigured(val reason: String) : ServiceAvailability

    val canUse: Boolean get() = this !is NotConfigured
}

/** The outcome of a call to an online service. */
sealed interface RemoteResult<out T> {
    data class Success<T>(val value: T) : RemoteResult<T>

    /** No internet connection, or the server couldn't be reached. */
    data object Offline : RemoteResult<Nothing>

    /** The server refused: the customer may not see or change this (e.g. someone else's order). */
    data object Forbidden : RemoteResult<Nothing>

    /** The server said no for a reason it explained (e.g. the design isn't complete). */
    data class Rejected(val message: String) : RemoteResult<Nothing>

    data class ServerError(val message: String) : RemoteResult<Nothing>

    data object NotConfigured : RemoteResult<Nothing>
}

/**
 * Manufacturing requests and orders. A customer can only ever send requests and read their own
 * orders; approving, pricing and moving orders through production are staff actions done on
 * the server (docs/ADMIN_SETUP.md), so they are deliberately not part of this interface.
 */
interface OrderService {
    val availability: ServiceAvailability

    /** Sends a request. The server checks the design and returns the new order record. */
    suspend fun submit(request: ManufacturingRequest): RemoteResult<Order>

    /** This customer's orders, and only theirs (the server enforces that). */
    suspend fun myOrders(): RemoteResult<List<Order>>

    /** Withdraws one of this customer's own requests, until Woodimension has approved it. */
    suspend fun cancel(reference: String): RemoteResult<Unit> = RemoteResult.NotConfigured

    /**
     * Demo build only: moves one of the sample orders to its next stage, the way Woodimension would, so the tracking,
     * the watch tile and the complication can be shown changing. Real services never do this.
     */
    suspend fun demoNextStep(reference: String): RemoteResult<Unit> = RemoteResult.NotConfigured
}

/** Community polls. Votes are anonymous; one per customer, enforced by the server. */
interface PollService {
    val availability: ServiceAvailability

    suspend fun polls(): RemoteResult<List<Poll>>

    suspend fun vote(vote: Vote): RemoteResult<Poll>
}

/**
 * Push messages from Woodimension (news, polls, order updates). The customer's notification switches decide what the
 * phone signs up for; nothing is registered until Android's notification permission has been granted.
 */
interface PushRegistrar {
    /** False when this build can't receive push messages (demo builds, debug builds, release without a project). */
    val isAvailable: Boolean

    /** Makes the phone's sign-ups match [preferences]: joins or leaves the news/polls topics, saves or deletes its order address. */
    suspend fun sync(preferences: com.woodimension.app.data.model.NotificationPreferences, permissionGranted: Boolean)
}

object NoPushRegistrar : PushRegistrar {
    override val isAvailable: Boolean = false
    override suspend fun sync(preferences: com.woodimension.app.data.model.NotificationPreferences, permissionGranted: Boolean) = Unit
}

/**
 * Writing to Woodimension. Optional, and only ever what the customer typed and chose to send: no device details, logs or
 * location are attached. The customer can read their conversations and delete any of them.
 */
interface SupportService {
    val availability: ServiceAvailability

    /** This customer's conversations. Looking never creates an account: with none yet, the list is empty. */
    suspend fun tickets(): RemoteResult<List<com.woodimension.app.data.model.SupportTicket>>

    suspend fun messages(ticketId: String): RemoteResult<List<com.woodimension.app.data.model.SupportMessage>>

    /** Starts a conversation ([ticketId] null, with a subject) or adds to one. Returns the conversation's id. */
    suspend fun send(ticketId: String?, kind: com.woodimension.shared.SupportKind, subject: String, text: String): RemoteResult<String>

    /** Deletes a conversation and every message in it. */
    suspend fun delete(ticketId: String): RemoteResult<Unit>
}

/** Used where there is no online service (demo builds, or a release without a project). Never sends anything. */
class UnavailableSupportService : SupportService {
    override val availability = ServiceAvailability.NotConfigured(
        "Messaging Woodimension needs its online service, which this version doesn't have. Nothing is sent from here.",
    )
    override suspend fun tickets(): RemoteResult<List<com.woodimension.app.data.model.SupportTicket>> = RemoteResult.NotConfigured
    override suspend fun messages(ticketId: String): RemoteResult<List<com.woodimension.app.data.model.SupportMessage>> = RemoteResult.NotConfigured
    override suspend fun send(ticketId: String?, kind: com.woodimension.shared.SupportKind, subject: String, text: String): RemoteResult<String> = RemoteResult.NotConfigured
    override suspend fun delete(ticketId: String): RemoteResult<Unit> = RemoteResult.NotConfigured
}

private const val NoServerReason =
    "Woodimension's online service isn't set up yet, so this can't be used in this version."

/** Used while there is no ordering server. Never sends anything. */
class UnavailableOrderService : OrderService {
    override val availability = ServiceAvailability.NotConfigured(
        "Woodimension's online ordering service isn't set up yet. Until it is, you can save a manufacturing request as a PDF to send to Woodimension yourself. Your designs stay saved on this phone.",
    )

    override suspend fun submit(request: ManufacturingRequest): RemoteResult<Order> = RemoteResult.NotConfigured
    override suspend fun myOrders(): RemoteResult<List<Order>> = RemoteResult.NotConfigured
}

/** Used while there is no voting server. Shows no polls rather than made-up ones. */
class UnavailablePollService : PollService {
    override val availability = ServiceAvailability.NotConfigured(
        "Community voting opens when Woodimension's online service launches. No votes or results are shown until then.",
    )

    override suspend fun polls(): RemoteResult<List<Poll>> = RemoteResult.NotConfigured
    override suspend fun vote(vote: Vote): RemoteResult<Poll> = RemoteResult.NotConfigured
}

/** Message for a [RemoteResult] that isn't a success. */
fun RemoteResult<*>.failureMessage(): String = when (this) {
    is RemoteResult.Success -> ""
    RemoteResult.Offline -> "You're offline, or Woodimension couldn't be reached. Showing what was saved on this phone."
    RemoteResult.Forbidden -> "You don't have access to this."
    is RemoteResult.Rejected -> message
    is RemoteResult.ServerError -> "Woodimension's service had a problem ($message). Please try again later."
    RemoteResult.NotConfigured -> NoServerReason
}
