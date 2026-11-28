package com.woodimension.app.data.model

import java.time.Instant

/** What a community poll is about. */
enum class PollTopic(val label: String) {
    ProductConcept("Product concept"),
    Material("New wood"),
    Pattern("Engraving pattern"),
    Shape("Product shape"),
    AppFeature("App feature"),
    LimitedEdition("Limited edition"),
}

data class PollOption(
    val id: String,
    val label: String,
    val description: String = "",
    /** Vote count, only when Woodimension publishes results. */
    val votes: Int? = null,
)

/**
 * A community poll in Woodimension Labs. Votes are anonymous: no profiles, comments or
 * messages. One vote per customer is enforced by the voting service, not the app.
 */
data class Poll(
    val id: String,
    val title: String,
    val description: String,
    val topic: PollTopic,
    val options: List<PollOption>,
    val closesAt: Instant,
    /** True once Woodimension has published results ([PollOption.votes]). */
    val resultsPublished: Boolean = false,
    /** The option this customer chose, if they voted. */
    val myVote: String? = null,
    /** Demo build sample poll: votes stay on the phone and there are no results. */
    val isSample: Boolean = false,
) {
    fun isOpen(now: Instant): Boolean = now.isBefore(closesAt)
    val totalVotes: Int? get() = if (resultsPublished) options.sumOf { it.votes ?: 0 } else null
}

/** A customer's vote, as sent to the voting service. */
data class Vote(val pollId: String, val optionId: String)
