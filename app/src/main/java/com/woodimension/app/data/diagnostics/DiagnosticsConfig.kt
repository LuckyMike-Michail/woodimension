package com.woodimension.app.data.diagnostics

/**
 * Settings for "Send diagnostics" (Profile › Settings).
 *
 * The app never sends anything itself: it opens the user's own email app with a plain-text
 * report already filled in, and the user reviews it and presses Send.
 */
object DiagnosticsConfig {
    /**
     * Where reports go. Leave blank until you've set one up: while blank, the Send button is
     * disabled and the screen explains that diagnostics aren't set up in this build.
     *
     * Use a dedicated address or alias for this (not your personal inbox), so you can filter
     * it separately and switch it off or change it without touching your main email.
     */
    const val EMAIL_ADDRESS: String = ""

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
