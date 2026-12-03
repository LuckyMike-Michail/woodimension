package com.woodimension.app.data.remote

import com.woodimension.app.data.content.CertificateRecord
import com.woodimension.app.data.model.GiftOffer
import com.woodimension.app.data.model.GiftOfferStatus

/** A piece received as a gift: its details, and the NEW private registration code issued to the new owner. */
data class ReceivedGift(val record: CertificateRecord, val registrationCode: String)

/**
 * Moving a registered piece to a new owner. The server must check that the caller owns the
 * piece before making a gift code, make each code single-use and short-lived, and
 * cancel the giver's registration code once the gift is received. The app only asks.
 */
interface TransferService {
    val availability: ServiceAvailability

    /**
     * Asks for a gift code for one of this customer's pieces. Woodimension's service is sent the piece's private
     * [registrationCode] once, to prove it's this customer's (as when it was registered); it isn't stored and goes
     * nowhere else. Sample services use the public [serialNumber] only.
     */
    suspend fun offer(serialNumber: String, registrationCode: String): RemoteResult<GiftOffer>

    suspend fun status(code: String): RemoteResult<GiftOfferStatus>

    suspend fun cancel(code: String): RemoteResult<Unit>

    /** Accepts a gift code given to this customer. */
    suspend fun receive(code: String): RemoteResult<ReceivedGift>

    /** Demo builds only: pretend the other person accepted, so the whole flow can be tried on one phone. */
    val canSimulateAccept: Boolean get() = false
    suspend fun simulateAccept(code: String): RemoteResult<Unit> = RemoteResult.NotConfigured
}

/** Used until Woodimension's service can transfer pieces. Never sends anything. */
class UnavailableTransferService : TransferService {
    override val availability = ServiceAvailability.NotConfigured(
        "Giving a piece to someone needs Woodimension's online service to move the registration safely. That isn't set up yet, so nothing is sent from here.",
    )
    override suspend fun offer(serialNumber: String, registrationCode: String): RemoteResult<GiftOffer> = RemoteResult.NotConfigured
    override suspend fun status(code: String): RemoteResult<GiftOfferStatus> = RemoteResult.NotConfigured
    override suspend fun cancel(code: String): RemoteResult<Unit> = RemoteResult.NotConfigured
    override suspend fun receive(code: String): RemoteResult<ReceivedGift> = RemoteResult.NotConfigured
}
