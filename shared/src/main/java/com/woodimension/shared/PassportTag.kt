package com.woodimension.shared

/**
 * What goes on a piece's NFC tag: a link holding the PUBLIC serial number only, e.g.
 * `woodimension://passport/WDS-2026-BK-00142`. Never the private registration code. Tapping a
 * phone with the Woodimension app on the tag opens that piece's passport; other phones ignore it.
 */
object PassportTag {
    const val SCHEME = "woodimension"
    const val HOST = "passport"

    /** Serial numbers: "WDS-", then capital letters, digits and dashes. */
    private val serialPattern = Regex("^WDS-[A-Z0-9]+(-[A-Z0-9]+)*$")

    fun isSerial(text: String): Boolean = text.length in 8..40 && serialPattern.matches(text)

    /** Upper case without spaces, so "wds-2026-bk-00142 " is accepted. */
    fun normaliseSerial(raw: String): String = raw.trim().uppercase().replace(" ", "")

    fun uri(serial: String): String {
        val clean = normaliseSerial(serial)
        require(isSerial(clean)) { "Not a serial number" }
        return "$SCHEME://$HOST/$clean"
    }

    /** The serial in a tag's link, or null when the link isn't a Woodimension passport link. */
    fun serialFrom(uri: String?): String? {
        val text = uri?.trim() ?: return null
        val prefix = "$SCHEME://$HOST/"
        if (!text.startsWith(prefix, ignoreCase = true)) return null
        val serial = normaliseSerial(text.substring(prefix.length).substringBefore('?').substringBefore('#').trimEnd('/'))
        return serial.takeIf(::isSerial)
    }
}
