package com.woodimension.shared

/**
 * What a pickup QR code holds: the order reference, and once the order is ready to collect, a one-time pickup
 * secret that only the customer's app can read (`orders/<ref>.pickupSecret`, made by the server or Studio when the
 * order becomes "ready_for_collection"). Studio scans it and the server hands the piece over only if the secret
 * matches, once. Nothing personal is in it.
 *
 * Text form: `WDO-AB12-CD34` (older apps, or before the secret arrives) or `WDO-AB12-CD34/K7P2M9QX`.
 * Mirrored in backend/functions/src/handover.ts.
 */
object PickupCode {
    /** Letters and digits that can't be mistaken for each other (no I, O, 0 or 1). */
    const val SECRET_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val SECRET_LENGTH = 8
    private val REFERENCE = Regex("^WDO-[A-Z0-9]{4}-[A-Z0-9]{4}$")
    private val SECRET = Regex("^[$SECRET_ALPHABET]{$SECRET_LENGTH}$")

    data class Scanned(val reference: String, val secret: String?)

    fun isSecret(text: String?): Boolean = text != null && SECRET.matches(text)

    /** The QR code's text for an order. A malformed secret is left out rather than shown. */
    fun format(reference: String, secret: String?): String =
        reference.trim() + (secret?.takeIf(::isSecret)?.let { "/$it" } ?: "")

    /** What Studio read from a scan or typed in; null if it isn't a Woodimension pickup code. Typing is forgiving. */
    fun parse(text: String): Scanned? {
        val cleaned = text.trim().uppercase().replace(" ", "")
        val reference = cleaned.substringBefore('/')
        if (!REFERENCE.matches(reference)) return null
        val rest = cleaned.substringAfter('/', missingDelimiterValue = "")
        return when {
            rest.isEmpty() -> Scanned(reference, null)
            isSecret(rest) -> Scanned(reference, rest)
            else -> null
        }
    }

    fun newSecret(random: java.util.Random): String = String(CharArray(SECRET_LENGTH) { SECRET_ALPHABET[random.nextInt(SECRET_ALPHABET.length)] })
}
