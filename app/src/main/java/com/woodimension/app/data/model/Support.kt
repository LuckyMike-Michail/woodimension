package com.woodimension.app.data.model

import com.woodimension.shared.SupportKind
import java.time.Instant

/** A conversation the customer started with Woodimension. Only what they typed is in it. */
data class SupportTicket(
    val id: String,
    val kind: SupportKind,
    val subject: String,
    val open: Boolean,
    val updatedAt: Instant?,
)

/** One message in a conversation: the customer's own, or Woodimension's reply. */
data class SupportMessage(
    val id: String,
    val fromStaff: Boolean,
    val text: String,
    val at: Instant?,
)
