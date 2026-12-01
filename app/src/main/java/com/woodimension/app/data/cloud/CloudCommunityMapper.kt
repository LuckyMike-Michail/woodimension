package com.woodimension.app.data.cloud

import com.woodimension.app.data.content.CertificateRecord
import com.woodimension.app.data.model.Announcement
import com.woodimension.app.data.model.Poll
import com.woodimension.app.data.model.PollOption
import com.woodimension.app.data.model.PollTopic
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodType
import java.time.Instant
import java.time.LocalDate

/**
 * Turns what Woodimension publishes online (news, polls, a verified certificate code) into the app's own models.
 * Pure, so it's unit tested on the JVM. Anything the app can't understand is skipped, never guessed.
 */
object CloudCommunityMapper {
    fun announcement(id: String, data: Map<String, Any?>): Announcement? {
        if (data["status"] != "published") return null
        fun text(key: String) = (data[key] as? String)?.trim().orEmpty()
        val title = text("title").ifEmpty { return null }
        val body = text("body").ifEmpty { return null }
        return Announcement(
            id = "cloud-$id", title = title, tag = text("tag").ifEmpty { "News" },
            summary = text("summary").ifEmpty { body.lineSequence().first().take(160) }, body = body, featured = data["featured"] == true,
        )
    }

    /**
     * A poll as customers see it. Counts are shown only once staff have published results, and a poll that has closed
     * without published results is left out (there's nothing to vote on or look at).
     */
    fun poll(id: String, data: Map<String, Any?>, myVote: String?, now: Instant, toInstant: (Any?) -> Instant?): Poll? {
        val title = (data["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val closesAt = toInstant(data["closesAt"]) ?: return null
        val published = data["resultsPublished"] == true
        if (!now.isBefore(closesAt) && !published) return null
        val options = (data["options"] as? List<*>).orEmpty().mapNotNull { raw ->
            val o = raw as? Map<*, *> ?: return@mapNotNull null
            val optionId = o["id"] as? String ?: return@mapNotNull null
            val label = (o["label"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            PollOption(optionId, label, (o["description"] as? String).orEmpty(), if (published) (o["votes"] as? Number)?.toInt() ?: 0 else null)
        }
        if (options.size < 2) return null
        return Poll(
            id = id, title = title, description = (data["description"] as? String).orEmpty(),
            topic = PollTopic.entries.firstOrNull { it.name == data["topic"] } ?: PollTopic.AppFeature,
            options = options, closesAt = closesAt, resultsPublished = published,
            myVote = myVote?.takeIf { v -> options.any { it.id == v } },
        )
    }

    /** What the server says about a code it has just checked and claimed for this customer. Null: the answer isn't usable. */
    fun certificate(code: String, data: Map<String, Any?>): CertificateRecord? {
        val category = ProductCategory.entries.firstOrNull { it.id == data["categoryId"] } ?: return null
        val name = (data["productName"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: category.shortName
        return CertificateRecord(
            code = code, productName = name, category = category, modelNumber = "",
            woodType = WoodType.fromId(data["woodId"] as? String ?: ""),
            manufacturingDate = (data["madeOn"] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            personalisation = "",
        )
    }
}
