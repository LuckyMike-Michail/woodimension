package com.woodimension.app.data.repository

import android.content.SharedPreferences
import android.database.sqlite.SQLiteConstraintException
import com.woodimension.app.data.local.RegisteredProductDao
import com.woodimension.app.data.local.RegisteredProductEntity
import com.woodimension.app.data.model.GiftCodes
import com.woodimension.app.data.model.GiftOffer
import com.woodimension.app.data.model.GiftOfferStatus
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.VerificationSource
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.remote.TransferService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

sealed interface GiftResult<out T> {
    data class Done<T>(val value: T) : GiftResult<T>
    data class Problem(val message: String) : GiftResult<Nothing>
}

/**
 * Giving pieces away and receiving them (see [GiftOffer]). Gift codes this phone is waiting on
 * are remembered on the phone, so the giver can come back to them. When a gift is received,
 * the piece leaves the giver's collection.
 */
class GiftRepository(
    private val service: TransferService,
    private val dao: RegisteredProductDao,
    private val collection: CollectionRepository,
    private val pending: SharedPreferences,
    private val onReceived: suspend () -> Unit = {},
) {
    val availability: ServiceAvailability get() = service.availability
    val canSimulateAccept: Boolean get() = service.canSimulateAccept

    private val _offers = MutableStateFlow(readAll())
    /** Gift codes waiting to be received, by piece id. */
    val offers: StateFlow<Map<Long, GiftOffer>> = _offers.asStateFlow()

    // Kept in a field: SharedPreferences only holds listeners weakly. Picks up "Delete all my data".
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> _offers.value = readAll() }
    init { pending.registerOnSharedPreferenceChangeListener(listener) }

    private fun readAll(): Map<Long, GiftOffer> = pending.all.mapNotNull { (key, value) ->
        val parts = (value as? String)?.split('|') ?: return@mapNotNull null
        val id = key.toLongOrNull() ?: return@mapNotNull null
        if (parts.size != 3) return@mapNotNull null
        id to GiftOffer(parts[0], parts[1], Instant.ofEpochMilli(parts[2].toLongOrNull() ?: 0L))
    }.toMap()

    private fun save(productId: Long, offer: GiftOffer?) {
        pending.edit().apply {
            if (offer == null) remove(productId.toString()) else putString(productId.toString(), "${offer.code}|${offer.serialNumber}|${offer.expiresAt.toEpochMilli()}")
        }.apply()
        _offers.value = readAll()
    }

    suspend fun offer(product: RegisteredProduct): GiftResult<GiftOffer> {
        if (product.serialNumber.isBlank()) return GiftResult.Problem("This piece has no serial number on record, so it can't be given in the app.")
        return when (val result = service.offer(product.serialNumber)) {
            is RemoteResult.Success -> GiftResult.Done(result.value.also { save(product.id, it) })
            else -> GiftResult.Problem(message(result))
        }
    }

    /**
     * Asks whether the gift has been received. When it has, the piece is removed from this
     * collection (it now belongs to someone else); a cancelled or expired code is forgotten.
     */
    suspend fun check(product: RegisteredProduct): GiftResult<GiftOfferStatus> {
        val offer = _offers.value[product.id] ?: return GiftResult.Problem("There's no gift code for this piece.")
        return when (val result = service.status(offer.code)) {
            is RemoteResult.Success -> {
                when (result.value) {
                    GiftOfferStatus.Accepted -> { save(product.id, null); collection.remove(product.id) }
                    GiftOfferStatus.Cancelled, GiftOfferStatus.Expired -> save(product.id, null)
                    GiftOfferStatus.Waiting -> Unit
                }
                GiftResult.Done(result.value)
            }
            else -> GiftResult.Problem(message(result))
        }
    }

    suspend fun cancel(product: RegisteredProduct): GiftResult<Unit> {
        val offer = _offers.value[product.id] ?: return GiftResult.Done(Unit)
        return when (val result = service.cancel(offer.code)) {
            is RemoteResult.Success -> GiftResult.Done(Unit.also { save(product.id, null) })
            else -> GiftResult.Problem(message(result))
        }
    }

    /** Demo builds only. */
    suspend fun simulateAccept(product: RegisteredProduct): GiftResult<Unit> {
        val offer = _offers.value[product.id] ?: return GiftResult.Problem("There's no gift code for this piece.")
        return when (val result = service.simulateAccept(offer.code)) {
            is RemoteResult.Success -> GiftResult.Done(Unit)
            else -> GiftResult.Problem(message(result))
        }
    }

    /** Receives a gift code; on success returns the new piece's id in this collection. */
    suspend fun receive(rawCode: String): GiftResult<Long> {
        val code = GiftCodes.normalise(rawCode)
        if (!GiftCodes.isValid(code)) return GiftResult.Problem("Gift codes look like WDG-ABCD-EFGH. Check the code you were given.")
        if (_offers.value.values.any { it.code == code }) {
            return GiftResult.Problem("That's a gift code you made on this phone. Give it to the person receiving the piece: it works in their app.")
        }
        return when (val result = service.receive(code)) {
            is RemoteResult.Success -> {
                val gift = result.value
                if (dao.exists(gift.registrationCode)) return GiftResult.Problem("This piece is already in your collection.")
                val record = gift.record
                val entity = RegisteredProductEntity(
                    registrationCode = gift.registrationCode,
                    productName = record.productName,
                    categoryId = record.category.id,
                    modelNumber = record.modelNumber,
                    woodTypeId = record.woodType.id,
                    manufacturedEpochDay = record.manufacturingDate?.toEpochDay(),
                    registeredAt = System.currentTimeMillis(),
                    personalisation = record.personalisation,
                    shelfId = null,
                    isFavourite = false,
                    verificationSource = (if (service.availability == ServiceAvailability.Available) VerificationSource.Server else VerificationSource.DemoLocal).id,
                    serialNumber = record.serialNumber,
                )
                val id = try {
                    dao.insert(entity)
                } catch (e: SQLiteConstraintException) {
                    return GiftResult.Problem("This piece is already in your collection.")
                }
                onReceived()
                GiftResult.Done(id)
            }
            else -> GiftResult.Problem(message(result))
        }
    }

    private fun message(result: RemoteResult<*>): String = when (result) {
        is RemoteResult.Rejected -> result.message
        is RemoteResult.ServerError -> result.message
        RemoteResult.Offline -> "You're offline. Connect to the internet and try again."
        RemoteResult.Forbidden -> "Only the owner of a piece can give it away."
        RemoteResult.NotConfigured -> (service.availability as? ServiceAvailability.NotConfigured)?.reason ?: "Gifting isn't available yet."
        is RemoteResult.Success -> ""
    }
}
