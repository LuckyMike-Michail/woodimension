package com.woodimension.app.data.cloud

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.woodimension.app.data.model.GiftOffer
import com.woodimension.app.data.model.GiftOfferStatus
import com.woodimension.app.data.remote.ReceivedGift
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.remote.TransferService
import com.woodimension.shared.CloudFunctions
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.time.Instant

/**
 * Giving and receiving pieces through Woodimension's service (backend/functions/src/gifts.ts). Making a gift code
 * sends the piece's private code once, over HTTPS, so the server can check the piece is this customer's; the server
 * uses only its hash and stores nothing new about the customer.
 */
class FirebaseTransferService(private val identity: FirebaseGuestIdentity) : TransferService {
    override val availability = ServiceAvailability.Available

    private suspend fun call(name: String, data: Map<String, Any?>): RemoteResult<Map<String, Any?>> = try {
        if (identity.ensureGuest() !is GuestState.Guest) {
            RemoteResult.Offline
        } else {
            val result = withTimeout(CALL_TIMEOUT_MILLIS) {
                FirebaseFunctions.getInstance(identity.app, CloudFunctions.FUNCTIONS_REGION).getHttpsCallable(name).call(data).awaitTask()
            }
            @Suppress("UNCHECKED_CAST")
            RemoteResult.Success(result.data as? Map<String, Any?> ?: emptyMap())
        }
    } catch (e: TimeoutCancellationException) {
        RemoteResult.Offline
    } catch (e: FirebaseFunctionsException) {
        when (e.code) {
            FirebaseFunctionsException.Code.PERMISSION_DENIED -> RemoteResult.Forbidden
            FirebaseFunctionsException.Code.NOT_FOUND -> RemoteResult.Rejected("That gift code wasn't found.")
            FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED -> RemoteResult.Rejected("Too many attempts. Please try again in an hour.")
            FirebaseFunctionsException.Code.UNAVAILABLE, FirebaseFunctionsException.Code.DEADLINE_EXCEEDED -> RemoteResult.Offline
            else -> RemoteResult.ServerError("Woodimension's service couldn't do that right now. Please try again later.")
        }
    }

    override suspend fun offer(serialNumber: String, registrationCode: String): RemoteResult<GiftOffer> =
        when (val r = call(CloudFunctions.OFFER_GIFT, mapOf("code" to registrationCode))) {
            is RemoteResult.Success -> {
                val code = r.value["giftCode"] as? String
                val expires = (r.value["expiresAt"] as? String)?.let { runCatching { Instant.parse(it) }.getOrNull() }
                if (code == null || expires == null) RemoteResult.ServerError("Woodimension sent an answer the app doesn't understand.")
                else RemoteResult.Success(GiftOffer(code, serialNumber, expires))
            }
            is RemoteResult.Offline -> r
            is RemoteResult.Forbidden -> r
            is RemoteResult.Rejected -> r
            is RemoteResult.ServerError -> r
            RemoteResult.NotConfigured -> RemoteResult.NotConfigured
        }

    override suspend fun status(code: String): RemoteResult<GiftOfferStatus> = when (val r = call(CloudFunctions.GIFT_STATUS, mapOf("giftCode" to code))) {
        is RemoteResult.Success -> statusOf(r.value["status"])?.let { RemoteResult.Success(it) } ?: RemoteResult.ServerError("Unknown gift status.")
        else -> r.withoutValue()
    }

    override suspend fun cancel(code: String): RemoteResult<Unit> = when (val r = call(CloudFunctions.CANCEL_GIFT, mapOf("giftCode" to code))) {
        is RemoteResult.Success -> RemoteResult.Success(Unit)
        else -> r.withoutValue()
    }

    override suspend fun receive(code: String): RemoteResult<ReceivedGift> = when (val r = call(CloudFunctions.RECEIVE_GIFT, mapOf("giftCode" to code))) {
        is RemoteResult.Success -> when (r.value["status"]) {
            "valid" -> {
                val newCode = r.value["code"] as? String
                val record = newCode?.let { CloudCommunityMapper.certificate(it, r.value) }
                if (record == null) RemoteResult.ServerError("Woodimension sent a product the app doesn't know yet. Update the app and try again.")
                else RemoteResult.Success(ReceivedGift(record, newCode))
            }
            "own_gift" -> RemoteResult.Rejected("That's a gift code you made. Give it to the person receiving the piece: it works in their app.")
            "accepted" -> RemoteResult.Rejected("That gift code has already been used.")
            "cancelled" -> RemoteResult.Rejected("The giver cancelled that gift code.")
            "expired" -> RemoteResult.Rejected("That gift code has expired. Ask the giver for a new one.")
            else -> RemoteResult.Rejected("That gift code wasn't found. Check it and try again.")
        }
        else -> r.withoutValue()
    }

    private fun statusOf(value: Any?): GiftOfferStatus? = when (value) {
        "waiting" -> GiftOfferStatus.Waiting
        "accepted" -> GiftOfferStatus.Accepted
        "cancelled" -> GiftOfferStatus.Cancelled
        "expired" -> GiftOfferStatus.Expired
        else -> null
    }

    private fun <T> RemoteResult<*>.withoutValue(): RemoteResult<T> = when (this) {
        is RemoteResult.Success -> RemoteResult.ServerError("Unexpected answer.")
        RemoteResult.Offline -> RemoteResult.Offline
        RemoteResult.Forbidden -> RemoteResult.Forbidden
        is RemoteResult.Rejected -> this
        is RemoteResult.ServerError -> this
        RemoteResult.NotConfigured -> RemoteResult.NotConfigured
    }
}
