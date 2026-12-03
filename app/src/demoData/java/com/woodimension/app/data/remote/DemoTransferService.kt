package com.woodimension.app.data.remote

import com.woodimension.app.data.content.CertificateRecord
import com.woodimension.app.data.model.GiftCodes
import com.woodimension.app.data.model.GiftOffer
import com.woodimension.app.data.model.GiftOfferStatus
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.random.Random

/**
 * DEMONSTRATION ONLY: gifting without a server, kept in a file on this phone. Gift codes made
 * here can be "accepted" with a demo-only button, and [SAMPLE_GIFT_CODE] can be received to try
 * the other side. Nothing reaches Woodimension.
 */
class DemoTransferService(private val directory: File) : TransferService {
    override val availability = ServiceAvailability.Sample
    override val canSimulateAccept: Boolean = true

    private val mutex = Mutex()
    private val file get() = File(directory, "gifts.json")

    private suspend fun <T> edit(block: (JSONObject) -> T): T = mutex.withLock {
        withContext(Dispatchers.IO) {
            directory.mkdirs()
            val json = runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }
            val result = block(json)
            file.writeText(json.toString())
            result
        }
    }

    override suspend fun offer(serialNumber: String, registrationCode: String): RemoteResult<GiftOffer> {
        delay(600)
        // The sample never looks at the private code.
        if (serialNumber.isBlank()) return RemoteResult.Rejected("This piece has no serial number on record, so it can't be given in the demo.")
        val offer = GiftOffer(GiftCodes.generate(), serialNumber, Instant.now().plus(Duration.ofDays(OFFER_DAYS)))
        edit { json ->
            json.put(offer.code, JSONObject().put("serial", serialNumber).put("expires", offer.expiresAt.toEpochMilli()).put("status", GiftOfferStatus.Waiting.name))
        }
        return RemoteResult.Success(offer)
    }

    override suspend fun status(code: String): RemoteResult<GiftOfferStatus> = edit { json ->
        val entry = json.optJSONObject(code) ?: return@edit RemoteResult.Rejected("Gift code not found.")
        val status = GiftOfferStatus.valueOf(entry.getString("status"))
        if (status == GiftOfferStatus.Waiting && Instant.ofEpochMilli(entry.getLong("expires")).isBefore(Instant.now())) {
            entry.put("status", GiftOfferStatus.Expired.name)
            RemoteResult.Success(GiftOfferStatus.Expired)
        } else {
            RemoteResult.Success(status)
        }
    }

    override suspend fun cancel(code: String): RemoteResult<Unit> = edit { json ->
        json.optJSONObject(code)?.put("status", GiftOfferStatus.Cancelled.name)
        RemoteResult.Success(Unit)
    }

    override suspend fun simulateAccept(code: String): RemoteResult<Unit> = edit { json ->
        val entry = json.optJSONObject(code) ?: return@edit RemoteResult.Rejected("Gift code not found.")
        if (entry.getString("status") != GiftOfferStatus.Waiting.name) return@edit RemoteResult.Rejected("This gift code can't be accepted any more.")
        entry.put("status", GiftOfferStatus.Accepted.name)
        RemoteResult.Success(Unit)
    }

    override suspend fun receive(code: String): RemoteResult<ReceivedGift> {
        delay(800)
        if (code == SAMPLE_GIFT_CODE) {
            val suffix = (1..4).map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"[Random.nextInt(32)] }.joinToString("")
            val record = CertificateRecord(
                code = "WD-CO-$suffix",
                productName = "Gift Coaster · Heart",
                category = ProductCategory.Coaster,
                modelNumber = "WDM-CO-04",
                woodType = WoodType.Birch,
                manufacturingDate = LocalDate.of(2026, 11, 28),
                personalisation = "\"Happy birthday, Mum\"",
                serialNumber = "WDS-2026-CO-0$suffix",
            )
            return RemoteResult.Success(ReceivedGift(record, record.code))
        }
        val mine = edit { json -> json.has(code) }
        return if (mine) {
            RemoteResult.Rejected("That's a gift code you made on this phone. Give it to the person receiving the piece: it works in their app.")
        } else {
            RemoteResult.Rejected("That gift code wasn't found, or it has already been used.")
        }
    }

    companion object {
        /** A sample gift code anyone can receive in the demo, to try the receiving side. */
        const val SAMPLE_GIFT_CODE = "WDG-GJFT-XMAS"
        const val OFFER_DAYS = 14L
    }
}
