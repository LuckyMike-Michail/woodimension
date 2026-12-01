package com.woodimension.shared

/** What staff type into the News editor. Checked here first, and again by the server. */
data class NewsDraft(
    val title: String,
    val tag: String,
    val summary: String,
    val body: String,
    val featured: Boolean = false,
    val sendPush: Boolean = false,
)

sealed interface CommunityCheck {
    data object Valid : CommunityCheck
    data class Invalid(val message: String) : CommunityCheck
}

object NewsRules {
    const val TITLE_MAX = 80
    const val TAG_MAX = 24
    const val SUMMARY_MAX = 160
    const val BODY_MAX = 4000

    fun check(d: NewsDraft): CommunityCheck {
        val title = d.title.trim()
        return when {
            title.length < 3 -> CommunityCheck.Invalid("Give the post a title of at least 3 characters.")
            title.length > TITLE_MAX -> CommunityCheck.Invalid("The title can be at most $TITLE_MAX characters.")
            d.tag.trim().isEmpty() -> CommunityCheck.Invalid("Add a short tag, like Update or Workshop.")
            d.tag.trim().length > TAG_MAX -> CommunityCheck.Invalid("The tag can be at most $TAG_MAX characters.")
            d.summary.trim().isEmpty() -> CommunityCheck.Invalid("Add a one-line summary.")
            d.summary.trim().length > SUMMARY_MAX -> CommunityCheck.Invalid("The summary can be at most $SUMMARY_MAX characters.")
            d.body.trim().isEmpty() -> CommunityCheck.Invalid("Write the post itself.")
            d.body.trim().length > BODY_MAX -> CommunityCheck.Invalid("The post can be at most $BODY_MAX characters.")
            else -> CommunityCheck.Valid
        }
    }
}

/** What staff type into the Poll editor. [options] are the labels; ids are made from them. */
data class PollDraft(
    val title: String,
    val description: String,
    val topic: String,
    val options: List<String>,
    val closesAtEpochMillis: Long?,
    val sendPush: Boolean = false,
)

object PollRules {
    const val MIN_OPTIONS = 2
    const val MAX_OPTIONS = 6
    val topics = listOf("ProductConcept", "Material", "Pattern", "Shape", "AppFeature", "LimitedEdition")

    /** A stable id for an option: "Dark walnut" becomes "dark-walnut", with a number added for repeats. */
    fun optionIds(labels: List<String>): List<String> {
        val seen = HashMap<String, Int>()
        return labels.map { label ->
            val base = label.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "option" }.take(40)
            val n = (seen[base] ?: 0) + 1
            seen[base] = n
            if (n == 1) base else "$base-$n"
        }
    }

    fun check(d: PollDraft, nowMillis: Long): CommunityCheck {
        val labels = d.options.map { it.trim() }
        return when {
            d.title.trim().length < 3 -> CommunityCheck.Invalid("Give the poll a title of at least 3 characters.")
            d.title.trim().length > 100 -> CommunityCheck.Invalid("The title can be at most 100 characters.")
            d.description.trim().length > 300 -> CommunityCheck.Invalid("The description can be at most 300 characters.")
            d.topic !in topics -> CommunityCheck.Invalid("Choose what the poll is about.")
            labels.size < MIN_OPTIONS -> CommunityCheck.Invalid("A poll needs at least $MIN_OPTIONS options.")
            labels.size > MAX_OPTIONS -> CommunityCheck.Invalid("A poll can have at most $MAX_OPTIONS options.")
            labels.any { it.isEmpty() } -> CommunityCheck.Invalid("Fill in every option or remove the empty ones.")
            labels.any { it.length > 60 } -> CommunityCheck.Invalid("Each option can be at most 60 characters.")
            labels.map { it.lowercase() }.toSet().size != labels.size -> CommunityCheck.Invalid("Two options are the same.")
            d.closesAtEpochMillis == null -> CommunityCheck.Invalid("Choose when the poll closes.")
            d.closesAtEpochMillis <= nowMillis -> CommunityCheck.Invalid("The closing date must be in the future.")
            else -> CommunityCheck.Valid
        }
    }
}
