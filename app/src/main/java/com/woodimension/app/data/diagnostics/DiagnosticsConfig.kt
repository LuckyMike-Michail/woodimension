package com.woodimension.app.data.diagnostics

/**
 * Settings for "Send diagnostics" (Profile › Settings).
 *
 * The app never sends anything itself: it opens the user's own email app with a plain-text
 * report already filled in, and the user reviews it and presses Send.
 *
 * ── To switch on email reports ────────────────────────────────────────────────────────────
 * Put the official Woodimension diagnostics address in [EMAIL_ADDRESS] below, rebuild, and
 * publish a new version. That one line is the only change needed: the Send button, the
 * wording on the Diagnostics screen and the Privacy page all follow it.
 */
object DiagnosticsConfig {
    /**
     * Where reports go. Leave blank until the official address exists: while blank, the Send
     * button is disabled and the screen explains that reports aren't being sent yet.
     *
     * Use a dedicated address or alias for this (not a personal inbox), so it can be filtered
     * separately and switched off or changed without touching anyone's main email.
     */
    const val EMAIL_ADDRESS: String = "woodimensionsupportdiagnostics@gmail.com"

    /** True once [EMAIL_ADDRESS] holds something that looks like an email address. */
    val isEmailConfigured: Boolean
        get() = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(EMAIL_ADDRESS.trim())

    /**
     * Every report's subject starts with this exact tag, followed by the app version and a
     * report ID. Filter on it: anything sent to the diagnostics address without the tag
     * didn't come from the app.
     */
    const val SUBJECT_TAG = "[Woodimension Diagnostics]"

    /** First and last lines of every report body, so genuine reports are easy to recognise. */
    const val BODY_START = "WOODIMENSION-DIAGNOSTICS/1"
    const val BODY_END = "END-WOODIMENSION-DIAGNOSTICS"

    /** Longest optional note a user can add. */
    const val MAX_NOTE_LENGTH = 500

    /** Minimum time between reports from one device, to stop accidental repeat sends. */
    const val COOLDOWN_MILLIS: Long = 5 * 60 * 1000L
}
