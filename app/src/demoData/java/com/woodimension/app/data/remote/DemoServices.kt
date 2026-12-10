package com.woodimension.app.data.remote

import android.content.Context
import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.ManufacturingRequest
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.Poll
import com.woodimension.app.data.model.PollOption
import com.woodimension.app.data.model.PollTopic
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.ProductionEvent
import com.woodimension.app.data.model.Vote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random

/**
 * DEMONSTRATION ONLY: compiled into debug and demo builds, never release (`src/release` has an
 * empty version). Stand-ins for Woodimension's online services, so ordering, tracking and voting
 * can be tried without a server.
 *
 * - Everything is stored in the app's private files on this phone. Nothing reaches Woodimension.
 * - Sample orders and polls are marked as samples everywhere they're shown.
 * - Nothing advances by itself: a request you send stays "Design submitted", because there are
 *   no Woodimension staff behind the demo to review it. The sample orders show the other stages.
 * - It follows the same [AccessRules] a real server must, including hiding another customer's
 *   order that's in the same store.
 */
object DemoServices {
    fun orderService(context: Context): OrderService = DemoOrderService(File(context.filesDir, "demo_backend"))
    fun pollService(context: Context): PollService = DemoPollService(File(context.filesDir, "demo_backend"))
    fun transferService(context: Context): TransferService = DemoTransferService(File(context.filesDir, "demo_backend"))
    /** Shown on the Receive a gift screen so the demo can be tried. */
    val sampleGiftCode: String? = DemoTransferService.SAMPLE_GIFT_CODE
}

private const val DemoCustomer = "demo-customer"
private val Me = AccessRules.Caller(DemoCustomer, AccessRules.Role.Customer)

/** Random, unguessable references like a real server would issue. */
private fun newReference(prefix: String): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val chars = (1..8).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
    return "$prefix-${chars.take(4)}-${chars.drop(4)}"
}

internal class DemoOrderService(private val dir: File) : OrderService {
    override val availability = ServiceAvailability.Sample
    private val lock = Mutex()
    private val file get() = File(dir, "orders.json")

    override suspend fun submit(request: ManufacturingRequest): RemoteResult<Order> = io {
        val design = request.design
        if (design.text.isBlank() && !design.hasPhoto && !design.hasBackPhoto) return@io RemoteResult.Rejected("Add your personalised text or a photo before sending the design.")
        if (!design.isSaved) return@io RemoteResult.Rejected("Save the design before sending it.")
        val now = Instant.now()
        val order = Order(
            reference = newReference("WDO"),
            designId = design.id,
            design = design,
            productName = com.woodimension.app.data.model.RequestPieces.orderName(request.pieces),
            items = if (request.isBasket) request.pieces else emptyList(),
            stage = OrderStage.Submitted,
            submittedAt = now,
            customerInstructions = request.customerInstructions,
            message = "Demo build: this request stays on your phone. A real one would now wait for Woodimension to review it.",
            events = listOf(ProductionEvent(OrderStage.Submitted, null, now)),
            updatedAt = now,
        )
        val store = load()
        store.put(JSONObject().put("owner", DemoCustomer).put("order", WireFormat.orderToJson(order)))
        save(store)
        RemoteResult.Success(order)
    }

    override suspend fun myOrders(): RemoteResult<List<Order>> = io {
        val store = load()
        val orders = (0 until store.length()).mapNotNull { i ->
            val row = store.optJSONObject(i) ?: return@mapNotNull null
            // The same rule a real server applies: never return someone else's order.
            if (!AccessRules.canViewOrder(Me, row.optString("owner"))) return@mapNotNull null
            WireFormat.orderFromJson(row.getJSONObject("order"))
        }
        RemoteResult.Success(orders)
    }

    override suspend fun demoNextStep(reference: String): RemoteResult<Unit> = io {
        val store = load()
        for (i in 0 until store.length()) {
            val row = store.optJSONObject(i) ?: continue
            val order = WireFormat.orderFromJson(row.getJSONObject("order")) ?: continue
            if (order.reference != reference) continue
            if (order.issue?.ends == true) return@io RemoteResult.Rejected("This sample order has ended.")
            val next = OrderStage.entries.getOrNull(order.stage.ordinal + 1)
                ?: return@io RemoteResult.Rejected("This sample order is already collected.")
            val now = Instant.now()
            val moved = order.copy(
                stage = next,
                issue = null,
                message = "Demo build: you moved this sample order on to show how tracking changes.",
                events = order.events + ProductionEvent(next, null, now),
                updatedAt = now,
            )
            row.put("order", WireFormat.orderToJson(moved))
            save(store)
            return@io RemoteResult.Success(Unit)
        }
        RemoteResult.Rejected("Couldn't find that sample order.")
    }

    private suspend fun <T> io(block: suspend () -> RemoteResult<T>): RemoteResult<T> = withContext(Dispatchers.IO) {
        delay(700) // Like a network round trip, so loading states can be seen.
        lock.withLock { block() }
    }

    private fun load(): JSONArray {
        if (!file.exists()) {
            dir.mkdirs()
            val seeded = sampleOrders(Instant.now())
            file.writeText(seeded.toString())
            return seeded
        }
        return runCatching { JSONArray(file.readText()) }.getOrDefault(JSONArray())
    }

    private fun save(store: JSONArray) {
        dir.mkdirs()
        file.writeText(store.toString())
    }
}

/** A fixed set of sample orders at different stages, dated from when the demo was first used. */
private fun sampleOrders(seed: Instant): JSONArray {
    fun day(n: Long) = seed.minus(Duration.ofDays(n))
    fun date(daysFromSeed: Long) = seed.atZone(ZoneId.systemDefault()).toLocalDate().plusDays(daysFromSeed)
    fun design(name: String, category: ProductCategory, shape: DesignShape, text: String, ref: String, pattern: DecorativePattern = DecorativePattern.None) =
        Design(
            name = name, category = category, shape = shape, text = text, pattern = pattern,
            font = EngravingFont.Rounded, isComplete = true, reference = ref, updatedAt = seed,
        )
    fun row(owner: String, order: Order) = JSONObject().put("owner", owner).put("order", WireFormat.orderToJson(order))

    val orders = listOf(
        row(
            DemoCustomer,
            Order(
                reference = "WDO-SAMP-RVW2", designId = null,
                design = design("Reading bookmark", ProductCategory.Bookmark, DesignShape.ArchBookmark, "READ MORE", "WDD-SAMP-BK2A", DecorativePattern.Leaves),
                productName = "Bookmark: Reading bookmark", stage = OrderStage.UnderReview, issue = OrderIssue.ChangesRequested,
                submittedAt = day(3),
                message = "Sample message: could the text be one size larger? Small letters can blur on an arched bookmark.",
                events = listOf(
                    ProductionEvent(OrderStage.Submitted, null, day(3)),
                    ProductionEvent(OrderStage.UnderReview, null, day(2)),
                    ProductionEvent(null, OrderIssue.ChangesRequested, day(2).plus(Duration.ofHours(3)), "Could the text be one size larger?"),
                ),
                updatedAt = day(2), isSample = true,
            ),
        ),
        row(
            DemoCustomer,
            Order(
                reference = "WDO-SAMP-ENGR", designId = null,
                design = design("Initials keychain", ProductCategory.Keychain, DesignShape.Hexagon, "SM", "WDD-SAMP-KC5B", DecorativePattern.Stars),
                productName = "Keychain: Initials keychain", stage = OrderStage.Engraving,
                submittedAt = day(6), estimatedCollection = date(4), confirmedPriceCents = 600,
                message = "Sample message: your keychain is on the laser now.",
                events = listOf(
                    ProductionEvent(OrderStage.Submitted, null, day(6)),
                    ProductionEvent(OrderStage.UnderReview, null, day(5)),
                    ProductionEvent(OrderStage.Approved, null, day(4), "Design approved. Final price confirmed."),
                    ProductionEvent(OrderStage.MaterialPreparation, null, day(2)),
                    ProductionEvent(OrderStage.Engraving, null, day(1)),
                ),
                updatedAt = day(1), isSample = true,
            ),
        ),
        row(
            DemoCustomer,
            Order(
                reference = "WDO-SAMP-DLAY", designId = null,
                design = design("Kitchen coaster", ProductCategory.Coaster, DesignShape.Circle, "HOME", "WDD-SAMP-CO3C", DecorativePattern.Waves),
                productName = "Coaster: Kitchen coaster", stage = OrderStage.Finishing, issue = OrderIssue.Delayed,
                submittedAt = day(9), estimatedCollection = date(6), confirmedPriceCents = 500,
                message = "Sample message: finishing is taking a day longer so the surface dries evenly.",
                events = listOf(
                    ProductionEvent(OrderStage.Submitted, null, day(9)),
                    ProductionEvent(OrderStage.UnderReview, null, day(8)),
                    ProductionEvent(OrderStage.Approved, null, day(7)),
                    ProductionEvent(OrderStage.MaterialPreparation, null, day(5)),
                    ProductionEvent(OrderStage.Engraving, null, day(4)),
                    ProductionEvent(OrderStage.Finishing, null, day(2)),
                    ProductionEvent(null, OrderIssue.Delayed, day(1), "Finishing needs one more day."),
                ),
                updatedAt = day(1), isSample = true,
            ),
        ),
        row(
            DemoCustomer,
            Order(
                reference = "WDO-SAMP-RDY4", designId = null,
                design = design("Name tag", ProductCategory.Keychain, DesignShape.Tag, "AOIFE", "WDD-SAMP-KC4D"),
                productName = "Keychain: Name tag", stage = OrderStage.ReadyForCollection,
                submittedAt = day(14), estimatedCollection = date(0), confirmedPriceCents = 500,
                message = "Sample message: ready! Bring your order reference when you collect.",
                pickupSecret = "DEMQ7KPX",
                events = OrderStage.entries.take(OrderStage.ReadyForCollection.ordinal + 1).mapIndexed { i, s -> ProductionEvent(s, null, day(14L - i * 2L)) },
                updatedAt = day(0), isSample = true,
            ),
        ),
        row(
            DemoCustomer,
            Order(
                reference = "WDO-SAMP-DONE", designId = null,
                design = design("Gift coaster", ProductCategory.Coaster, DesignShape.Hexagon, "M & D", "WDD-SAMP-CO5E", DecorativePattern.Border),
                productName = "Coaster: Gift coaster", stage = OrderStage.Collected,
                submittedAt = day(30), estimatedCollection = date(-12), confirmedPriceCents = 400,
                events = OrderStage.entries.mapIndexed { i, s -> ProductionEvent(s, null, day(30L - i * 2L)) },
                updatedAt = day(12), isSample = true,
            ),
        ),
        row(
            DemoCustomer,
            Order(
                reference = "WDO-SAMP-DCLN", designId = null,
                design = design("Long quote", ProductCategory.Bookmark, DesignShape.Bookmark, "NEVER STOP READING", "WDD-SAMP-BK6F"),
                productName = "Bookmark: Long quote", stage = OrderStage.UnderReview, issue = OrderIssue.Declined,
                submittedAt = day(20),
                message = "Sample message: this text is too long to engrave clearly across a bookmark. Try a shorter quote.",
                events = listOf(
                    ProductionEvent(OrderStage.Submitted, null, day(20)),
                    ProductionEvent(OrderStage.UnderReview, null, day(19)),
                    ProductionEvent(null, OrderIssue.Declined, day(18), "Text too long to engrave clearly."),
                ),
                updatedAt = day(18), isSample = true,
            ),
        ),
        // Someone else's order in the same store: AccessRules keeps it out of "my orders".
        row(
            "another-customer",
            Order(
                reference = "WDO-OTHR-CUST", designId = null,
                design = design("Not yours", ProductCategory.Keychain, DesignShape.Circle, "XY", "WDD-OTHR-KC7G"),
                productName = "Keychain: Not yours", stage = OrderStage.Approved,
                submittedAt = day(2), updatedAt = day(1), isSample = true,
            ),
        ),
    )
    return JSONArray().apply { orders.forEach { put(it) } }
}

internal class DemoPollService(private val dir: File) : PollService {
    override val availability = ServiceAvailability.Sample
    private val lock = Mutex()
    private val votesFile get() = File(dir, "votes.json")
    private val seedFile get() = File(dir, "polls_seed.txt")

    override suspend fun polls(): RemoteResult<List<Poll>> = withContext(Dispatchers.IO) {
        delay(500)
        lock.withLock { RemoteResult.Success(samplePolls(seed(), votes())) }
    }

    override suspend fun vote(vote: Vote): RemoteResult<Poll> = withContext(Dispatchers.IO) {
        delay(500)
        lock.withLock {
            val votes = votes()
            val poll = samplePolls(seed(), votes).firstOrNull { it.id == vote.pollId }
                ?: return@withLock RemoteResult.Rejected("This poll isn't available.")
            if (!AccessRules.canVote(alreadyVoted = poll.myVote != null, pollOpen = poll.isOpen(Instant.now()))) {
                return@withLock RemoteResult.Rejected(if (poll.myVote != null) "You've already voted in this poll." else "This poll has closed.")
            }
            if (poll.options.none { it.id == vote.optionId }) return@withLock RemoteResult.Rejected("That option isn't in this poll.")
            votes.put(vote.pollId, vote.optionId)
            dir.mkdirs()
            votesFile.writeText(votes.toString())
            RemoteResult.Success(poll.copy(myVote = vote.optionId))
        }
    }

    private fun votes(): JSONObject = if (votesFile.exists()) runCatching { JSONObject(votesFile.readText()) }.getOrDefault(JSONObject()) else JSONObject()

    private fun seed(): Instant {
        if (seedFile.exists()) runCatching { return Instant.parse(seedFile.readText().trim()) }
        val now = Instant.now()
        dir.mkdirs()
        seedFile.writeText(now.toString())
        return now
    }
}

/** Sample polls: questions only. Results are never shown, because no real votes exist. */
private fun samplePolls(seed: Instant, votes: JSONObject): List<Poll> {
    fun closes(days: Long) = seed.plus(Duration.ofDays(days))
    fun mine(id: String) = votes.optString(id).ifBlank { null }
    return listOf(
        Poll(
            id = "sample-wood", title = "Which wood should we try next?",
            description = "Sample poll: tell us which material you'd like Woodimension Labs to test after spruce.",
            topic = PollTopic.Material,
            options = listOf(
                PollOption("oak", "Oak", "Strong, with a bold grain"),
                PollOption("walnut", "Walnut", "Dark and rich"),
                PollOption("cherry", "Cherry", "Warm reddish tones"),
            ),
            closesAt = closes(14), myVote = mine("sample-wood"), isSample = true,
        ),
        Poll(
            id = "sample-pattern", title = "Pick the next engraving pattern",
            description = "Sample poll: a new decorative pattern for Creative Studio.",
            topic = PollTopic.Pattern,
            options = listOf(
                PollOption("mountains", "Mountains"),
                PollOption("geometric", "Geometric"),
                PollOption("floral", "Floral"),
            ),
            closesAt = closes(21), myVote = mine("sample-pattern"), isSample = true,
        ),
        Poll(
            id = "sample-feature", title = "What should Creative Studio design next?",
            description = "Sample poll: the next product type to add to Creative Studio.",
            topic = PollTopic.AppFeature,
            options = listOf(
                PollOption("phone-stand", "Phone stands"),
                PollOption("name-stand", "Name stands"),
                PollOption("ornament", "Christmas ornaments"),
            ),
            closesAt = closes(30), myVote = mine("sample-feature"), isSample = true,
        ),
    )
}
