package com.woodimension.app.data.model

import java.time.Instant

/**
 * Giving a registered piece to someone else.
 *
 * The giver asks Woodimension's service for a one-time gift code. The service checks the piece is
 * theirs with its private registration code, sent once over HTTPS as at registration and never
 * stored or shared anywhere else (sample services use the public serial number). The person receiving it enters
 * the code in their own app; the service then gives them a NEW private registration code and
 * the giver's old one stops working. Only the service can do this safely, so the app never
 * decides on its own who owns what.
 */
data class GiftOffer(
    val code: String,
    val serialNumber: String,
    val expiresAt: Instant,
)

enum class GiftOfferStatus(val label: String) {
    Waiting("Waiting for the new owner"),
    Accepted("Received by the new owner"),
    Cancelled("Cancelled"),
    Expired("Expired"),
}

object GiftCodes {
    const val PREFIX = "WDG-"
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val pattern = Regex("^WDG-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$")

    /** Upper case, no spaces, dashes put back: "wdg abcd efgh" → "WDG-ABCD-EFGH". */
    fun normalise(raw: String): String {
        val chars = raw.uppercase().filter { it.isLetterOrDigit() }.removePrefix("WDG")
        if (chars.length != 8) return raw.trim().uppercase()
        return PREFIX + chars.take(4) + "-" + chars.drop(4)
    }

    fun isValid(code: String): Boolean = pattern.matches(code)

    fun generate(random: kotlin.random.Random = kotlin.random.Random.Default): String {
        val chars = (1..8).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")
        return PREFIX + chars.take(4) + "-" + chars.drop(4)
    }

    /** What the giver shares with the new owner: the code and how to use it. Nothing private. */
    fun shareText(offer: GiftOffer, productName: String): String =
        "I'm giving you my Woodimension piece: $productName.\n\n" +
            "To add it to your collection, open the Woodimension app, go to My collection › Register a product › Received a gift, " +
            "and enter this gift code:\n\n${offer.code}"
}
