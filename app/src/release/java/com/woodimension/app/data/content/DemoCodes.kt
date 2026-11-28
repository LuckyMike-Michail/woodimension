package com.woodimension.app.data.content

/**
 * Release builds contain no demonstration codes (the real list is in `src/demoData`, used by
 * the debug and demo builds only). With no codes, the app reports that registration isn't
 * available yet instead of accepting anything, until a server-backed verifier is added.
 */
object DemoCodes {
    val records: Map<String, CertificateRecord> = emptyMap()

    val claimedElsewhere: Set<String> = emptySet()

    val codes: List<String> get() = records.keys.toList()
}
