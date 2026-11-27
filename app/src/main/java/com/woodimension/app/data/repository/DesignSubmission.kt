package com.woodimension.app.data.repository

import com.woodimension.app.data.model.Design

/**
 * The future path from a saved design to a real manufacturing request.
 *
 * Saving a design (DesignRepository) only stores it on this device. Submitting would send it
 * to Woodimension to be quoted and made, which needs a backend that doesn't exist yet. Until
 * then the app uses [UnavailableDesignSubmissionService], which never pretends to send anything:
 * no fake confirmations, order numbers or payments.
 *
 * A real implementation would: check the design is complete, send the design specification
 * (DesignSpecExporter.toJson) with its local reference over HTTPS, and return the server's own
 * request number. Payment would be handled separately, by the server's flow.
 */
interface DesignSubmissionService {
    /** False while there is no way to send designs to Woodimension. */
    val isAvailable: Boolean

    suspend fun submit(design: Design): DesignSubmissionResult
}

sealed interface DesignSubmissionResult {
    /** The server accepted the request; [requestNumber] comes from Woodimension, never the app. */
    data class Submitted(val requestNumber: String) : DesignSubmissionResult

    /** The design can't be submitted as it is (e.g. no engraving text). */
    data class NotReady(val reason: String) : DesignSubmissionResult

    /** Ordering isn't available in this version. Nothing was sent. */
    data object Unavailable : DesignSubmissionResult
}

/** Used until Woodimension has an ordering backend. Never sends anything. */
class UnavailableDesignSubmissionService : DesignSubmissionService {
    override val isAvailable: Boolean = false
    override suspend fun submit(design: Design): DesignSubmissionResult = DesignSubmissionResult.Unavailable
}
