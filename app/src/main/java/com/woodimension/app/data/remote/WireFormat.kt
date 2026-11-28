package com.woodimension.app.data.remote

import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.EngravingDepth
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.Poll
import com.woodimension.app.data.model.PollOption
import com.woodimension.app.data.model.PollTopic
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.ProductionEvent
import com.woodimension.app.data.model.TextSize
import com.woodimension.app.data.model.WoodType
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate

/**
 * The JSON shapes exchanged with Woodimension's API (docs/api/API_CONTRACT.md). Plain JSON
 * with string ids and ISO-8601 dates, so a web companion (for example for iPhone users) or any
 * other client can read and write the same data. Nothing here is Android-specific.
 */
object WireFormat {

    fun designToJson(d: Design): JSONObject = JSONObject().apply {
        put("reference", d.reference)
        put("name", d.name)
        put("product", d.category.id)
        put("wood", d.wood.id)
        put("shape", d.shape.id)
        put("pattern", d.pattern.id)
        put(
            "engraving",
            JSONObject().apply {
                put("text", d.text)
                put("font", d.font.id)
                put("size", d.textSize.id)
                put("depth", d.depth.id)
                put("offsetX", d.textOffsetX.toDouble())
                put("offsetY", d.textOffsetY.toDouble())
            },
        )
        put("complete", d.isComplete)
        put("updatedAt", d.updatedAt.toString())
    }

    fun designFromJson(o: JSONObject, localId: Long = 0): Design {
        val engraving = o.optJSONObject("engraving") ?: JSONObject()
        return Design(
            id = localId,
            reference = o.optString("reference"),
            name = o.optString("name", "Design"),
            category = ProductCategory.fromId(o.optString("product")) ?: ProductCategory.Keychain,
            wood = WoodType.fromId(o.optString("wood")),
            shape = DesignShape.fromId(o.optString("shape")),
            pattern = DecorativePattern.fromId(o.optString("pattern")),
            text = engraving.optString("text"),
            font = EngravingFont.fromId(engraving.optString("font")),
            textSize = TextSize.fromId(engraving.optString("size")),
            depth = EngravingDepth.fromId(engraving.optString("depth")),
            textOffsetX = engraving.optDouble("offsetX", 0.0).toFloat(),
            textOffsetY = engraving.optDouble("offsetY", 0.0).toFloat(),
            isComplete = o.optBoolean("complete"),
            updatedAt = o.optString("updatedAt").toInstantOr(Instant.EPOCH),
        )
    }

    fun orderToJson(order: Order): JSONObject = JSONObject().apply {
        put("reference", order.reference)
        put("productName", order.productName)
        put("design", designToJson(order.design))
        put("stage", order.stage.id)
        put("issue", order.issue?.id ?: JSONObject.NULL)
        put("submittedAt", order.submittedAt.toString())
        put("estimatedCollection", order.estimatedCollection?.toString() ?: JSONObject.NULL)
        put("confirmedPriceCents", order.confirmedPriceCents ?: JSONObject.NULL)
        put("currency", order.currency)
        put("customerInstructions", order.customerInstructions)
        put("message", order.message)
        put("updatedAt", order.updatedAt.toString())
        put("sample", order.isSample)
        put(
            "events",
            JSONArray().apply {
                order.events.forEach { e ->
                    put(
                        JSONObject().apply {
                            put("stage", e.stage?.id ?: JSONObject.NULL)
                            put("issue", e.issue?.id ?: JSONObject.NULL)
                            put("at", e.at.toString())
                            put("message", e.message)
                        },
                    )
                }
            },
        )
    }

    /** Reads an order from the server. Unknown stages are rejected rather than guessed. */
    fun orderFromJson(o: JSONObject): Order? {
        val stage = OrderStage.fromId(o.optString("stage")) ?: return null
        val events = o.optJSONArray("events")?.let { array ->
            (0 until array.length()).mapNotNull { i ->
                val e = array.optJSONObject(i) ?: return@mapNotNull null
                ProductionEvent(
                    stage = OrderStage.fromId(e.optNullableString("stage")),
                    issue = OrderIssue.fromId(e.optNullableString("issue")),
                    at = e.optString("at").toInstantOr(Instant.EPOCH),
                    message = e.optString("message"),
                )
            }
        }.orEmpty()
        val submittedAt = o.optString("submittedAt").toInstantOr(Instant.EPOCH)
        return Order(
            reference = o.optString("reference"),
            designId = null,
            design = designFromJson(o.optJSONObject("design") ?: JSONObject()),
            productName = o.optString("productName"),
            stage = stage,
            issue = OrderIssue.fromId(o.optNullableString("issue")),
            submittedAt = submittedAt,
            estimatedCollection = o.optNullableString("estimatedCollection")?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            confirmedPriceCents = if (o.isNull("confirmedPriceCents")) null else o.optLong("confirmedPriceCents"),
            currency = o.optString("currency", "EUR"),
            customerInstructions = o.optString("customerInstructions"),
            message = o.optString("message"),
            events = events,
            updatedAt = o.optString("updatedAt").toInstantOr(submittedAt),
            isSample = o.optBoolean("sample"),
        )
    }

    fun pollFromJson(o: JSONObject): Poll? {
        val options = o.optJSONArray("options") ?: return null
        return Poll(
            id = o.optString("id"),
            title = o.optString("title"),
            description = o.optString("description"),
            topic = PollTopic.entries.firstOrNull { it.name == o.optString("topic") } ?: PollTopic.ProductConcept,
            options = (0 until options.length()).mapNotNull { i ->
                val opt = options.optJSONObject(i) ?: return@mapNotNull null
                PollOption(
                    id = opt.optString("id"),
                    label = opt.optString("label"),
                    description = opt.optString("description"),
                    votes = if (opt.has("votes") && !opt.isNull("votes")) opt.optInt("votes") else null,
                )
            },
            closesAt = o.optString("closesAt").toInstantOr(Instant.EPOCH),
            resultsPublished = o.optBoolean("resultsPublished"),
            myVote = o.optNullableString("myVote"),
            isSample = o.optBoolean("sample"),
        )
    }

    private fun JSONObject.optNullableString(key: String): String? = if (isNull(key)) null else optString(key).ifBlank { null }

    private fun String.toInstantOr(fallback: Instant): Instant = runCatching { Instant.parse(this) }.getOrDefault(fallback)
}
