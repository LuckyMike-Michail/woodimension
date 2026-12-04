package com.woodimension.studio.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.cloud.await
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import java.time.Instant

/** Who has a piece now, as far as Studio can tell (never a name: only the last four characters of a guest id). */
sealed interface PieceOwner {
    data object NotRegistered : PieceOwner
    data class Registered(val guestTag: String, val at: Instant?) : PieceOwner
    /** Given away: this code was retired, and the piece lives on under a new code. */
    data class Gifted(val at: Instant?) : PieceOwner
}

/** One certificate code's record (redemptionCodes), as staff see it. The private code itself is never stored. */
data class StudioPiece(
    val id: String,
    val serial: String,
    val categoryId: String,
    val productName: String?,
    val woodId: String?,
    val batch: String?,
    val madeAt: Instant?,
    val owner: PieceOwner,
    /** Set on a code made by a gift: the giver's (retired) code record. */
    val giftedFrom: String?,
) {
    val title: String get() = productName?.takeIf { it.isNotBlank() } ?: categoryId.replace('_', ' ').replaceFirstChar(Char::uppercase)

    companion object {
        fun from(id: String, data: Map<String, Any?>, toInstant: (Any?) -> Instant?): StudioPiece {
            val owner = when (val by = data["redeemedBy"] as? String) {
                null -> PieceOwner.NotRegistered
                "gifted" -> PieceOwner.Gifted(toInstant(data["giftedAt"]))
                else -> PieceOwner.Registered(by.takeLast(4), toInstant(data["redeemedAt"]))
            }
            return StudioPiece(
                id = id,
                serial = data["serial"] as? String ?: "",
                categoryId = data["categoryId"] as? String ?: "",
                productName = data["productName"] as? String,
                woodId = data["woodId"] as? String,
                batch = (data["batch"] as? String)?.takeIf { it.isNotBlank() },
                madeAt = toInstant(data["createdAt"]),
                owner = owner,
                giftedFrom = data["giftedFrom"] as? String,
            )
        }
    }
}

enum class GiftState(val label: String) { Waiting("Waiting"), Received("Received"), Cancelled("Cancelled"), Expired("Expired") }

/** A gift code (gifts/<code>): who gave it (guest tag), its state and dates, and the piece it's for. */
data class StudioGift(
    val code: String,
    val state: GiftState,
    val fromTag: String,
    val toTag: String?,
    val createdAt: Instant?,
    val expiresAt: Instant?,
    val acceptedAt: Instant?,
    val codeHash: String,
    val piece: StudioPiece? = null,
) {
    companion object {
        /** A waiting gift past its end date is Expired, whatever the stored status says. */
        fun stateOf(status: String?, expiresAt: Instant?, now: Instant): GiftState = when (status) {
            "accepted" -> GiftState.Received
            "cancelled" -> GiftState.Cancelled
            "expired" -> GiftState.Expired
            else -> if (expiresAt != null && expiresAt.isBefore(now)) GiftState.Expired else GiftState.Waiting
        }

        fun from(id: String, data: Map<String, Any?>, toInstant: (Any?) -> Instant?, now: Instant = Instant.now()): StudioGift {
            val expires = toInstant(data["expiresAt"])
            return StudioGift(
                code = id,
                state = stateOf(data["status"] as? String, expires, now),
                fromTag = (data["fromUid"] as? String).orEmpty().takeLast(4),
                toTag = (data["toUid"] as? String)?.takeLast(4),
                createdAt = toInstant(data["createdAt"]),
                expiresAt = expires,
                acceptedAt = toInstant(data["acceptedAt"]),
                codeHash = data["codeHash"] as? String ?: "",
            )
        }
    }
}

/** Reads certificate codes and gift codes for the Passport & codes helpers. Read-only. */
class PiecesRepository(private val cloud: StudioCloud) {
    private val codes get() = cloud.firestore.collection("redemptionCodes")

    /** The most recently made codes, newest first. */
    fun recent(limit: Long = 40): Flow<Loadable<List<StudioPiece>>> = callbackFlow {
        val reg = codes.orderBy("createdAt", Query.Direction.DESCENDING).limit(limit).addSnapshotListener { s, e ->
            if (e != null) trySend(Loadable.Failed(describeCloudError(e)))
            else if (s != null) trySend(Loadable.Loaded(s.documents.map { it.toPiece() }.filter { it.serial.isNotBlank() }))
        }
        awaitClose { reg.remove() }
    }

    /**
     * Every record with this serial, newest owner first. A piece given away has two: the giver's retired code and the
     * receiver's new one (and more after further gifts).
     */
    suspend fun bySerial(serial: String): Loadable<List<StudioPiece>> = try {
        val found = codes.whereEqualTo("serial", serial).get().await().documents.map { it.toPiece() }
        Loadable.Loaded(found.sortedWith(compareBy<StudioPiece> { it.owner is PieceOwner.Gifted }.thenByDescending { it.madeAt ?: Instant.EPOCH }))
    } catch (e: Exception) {
        Loadable.Failed(describeCloudError(e))
    }

    /** Gift codes, newest first, each with the piece it's for. */
    fun gifts(limit: Long = 100): Flow<Loadable<List<StudioGift>>> = callbackFlow {
        val reg = cloud.firestore.collection("gifts").orderBy("createdAt", Query.Direction.DESCENDING).limit(limit).addSnapshotListener { s, e ->
            if (e != null) { trySend(Loadable.Failed(describeCloudError(e))); return@addSnapshotListener }
            val gifts = s?.documents?.mapNotNull { d -> d.data?.let { StudioGift.from(d.id, it, ::toInstant) } } ?: return@addSnapshotListener
            trySend(Loadable.Loaded(gifts))
            // Then fill in each gift's piece (one read each; there are only ever a few gifts).
            launch {
                val withPieces = gifts.map { g ->
                    val piece = runCatching { codes.document(g.codeHash).get().await().takeIf { it.exists() }?.toPiece() }.getOrNull()
                    g.copy(piece = piece)
                }
                trySend(Loadable.Loaded(withPieces))
            }
        }
        awaitClose { reg.remove() }
    }

    private fun DocumentSnapshot.toPiece(): StudioPiece = StudioPiece.from(id, data.orEmpty(), ::toInstant)

    private fun toInstant(v: Any?): Instant? = (v as? Timestamp)?.let { Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong()) }
}

/** Serials are typed forgivingly: "wds 2026 bk 1" finds WDS-2026-BK-00001. */
object SerialSearch {
    private val full = Regex("""^WDS-(\d{4})-([A-Z]{2})-(\d{1,5})$""")

    fun normalise(input: String): String? {
        val t = input.trim().uppercase().replace(Regex("""[\s_]+"""), "-").replace(Regex("-+"), "-")
        val m = full.matchEntire(if (t.startsWith("WDS")) t else "WDS-$t") ?: return null
        val (year, type, number) = m.destructured
        return "WDS-$year-$type-${number.padStart(5, '0')}"
    }
}
