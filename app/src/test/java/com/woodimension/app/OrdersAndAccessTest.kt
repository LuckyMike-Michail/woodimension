package com.woodimension.app

import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.ManufacturingRequest
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderCategory
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.ProductionEvent
import com.woodimension.app.data.remote.AccessRules
import com.woodimension.app.data.remote.AccessRules.Caller
import com.woodimension.app.data.remote.AccessRules.Role
import com.woodimension.app.data.remote.DemoOrderService
import com.woodimension.app.data.remote.OrderService
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.UnavailableOrderService
import com.woodimension.app.data.remote.UnavailablePollService
import com.woodimension.app.data.remote.WireFormat
import com.woodimension.app.ui.orders.SeenBefore
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class OrdersAndAccessTest {

    private fun order(stage: OrderStage, issue: OrderIssue? = null, sample: Boolean = false) = Order(
        reference = "WDO-ABCD-EFGH", designId = 1, design = Design(text = "Hi", reference = "WDD-ABCD-EFGH"),
        productName = "Keychain", stage = stage, issue = issue, submittedAt = Instant.parse("2026-11-01T10:00:00Z"), isSample = sample,
    )

    @Test
    fun ordersAreGroupedByWhereTheyAre() {
        assertEquals(OrderCategory.AwaitingApproval, order(OrderStage.Submitted).category)
        assertEquals(OrderCategory.AwaitingApproval, order(OrderStage.UnderReview, OrderIssue.ChangesRequested).category)
        assertEquals(OrderCategory.Active, order(OrderStage.Engraving).category)
        assertEquals(OrderCategory.Active, order(OrderStage.Finishing, OrderIssue.Delayed).category)
        assertEquals(OrderCategory.ReadyForCollection, order(OrderStage.ReadyForCollection).category)
        assertEquals(OrderCategory.Completed, order(OrderStage.Collected).category)
        assertEquals(OrderCategory.Closed, order(OrderStage.UnderReview, OrderIssue.Declined).category)
        assertEquals(OrderCategory.Closed, order(OrderStage.Engraving, OrderIssue.Cancelled).category)
    }

    @Test
    fun aRequestIsNotAnOrderUntilApproved() {
        assertFalse(order(OrderStage.Submitted).isConfirmedOrder)
        assertFalse(order(OrderStage.UnderReview).isConfirmedOrder)
        assertTrue(order(OrderStage.Approved).isConfirmedOrder)
        assertFalse(order(OrderStage.Approved, OrderIssue.Cancelled).isConfirmedOrder)
    }

    @Test
    fun priceShowsOnlyOnceConfirmed() {
        assertNull(order(OrderStage.UnderReview).confirmedPriceLabel)
        assertEquals("€6.05", order(OrderStage.Approved).copy(confirmedPriceCents = 605).confirmedPriceLabel)
    }

    @Test
    fun cachedCopiesBecomeStale() {
        val now = Instant.parse("2026-11-28T12:00:00Z")
        assertTrue(order(OrderStage.Engraving).isStale(now)) // never synced
        assertFalse(order(OrderStage.Engraving).copy(lastSyncedAt = now.minus(Duration.ofHours(1))).isStale(now))
        assertTrue(order(OrderStage.Engraving).copy(lastSyncedAt = now.minus(Duration.ofDays(2))).isStale(now))
    }

    @Test
    fun progressAnimatesOnlyWhatsNew() {
        assertEquals(0f, SeenBefore(null).animateFrom(OrderStage.Engraving))
        assertEquals(OrderStage.Approved.ordinal + 1f, SeenBefore(OrderStage.Approved).animateFrom(OrderStage.Engraving))
        assertEquals(OrderStage.Engraving.ordinal + 1f, SeenBefore(OrderStage.Engraving).animateFrom(OrderStage.Engraving))
    }

    @Test
    fun wireFormatRoundTripsAndRejectsUnknownStages() {
        val original = order(OrderStage.Finishing, OrderIssue.Delayed).copy(
            estimatedCollection = LocalDate.of(2026, 12, 3), confirmedPriceCents = 500, message = "One more day",
            events = listOf(ProductionEvent(OrderStage.Submitted, null, Instant.parse("2026-11-01T10:00:00Z")), ProductionEvent(null, OrderIssue.Delayed, Instant.parse("2026-11-05T10:00:00Z"), "Drying")),
        )
        val back = WireFormat.orderFromJson(JSONObject(WireFormat.orderToJson(original).toString()))!!
        assertEquals(original.stage, back.stage)
        assertEquals(original.issue, back.issue)
        assertEquals(original.estimatedCollection, back.estimatedCollection)
        assertEquals(original.confirmedPriceCents, back.confirmedPriceCents)
        assertEquals(original.events, back.events)
        assertEquals(original.design.text, back.design.text)
        assertNull(WireFormat.orderFromJson(JSONObject(WireFormat.orderToJson(original).toString()).put("stage", "teleported")))
    }

    @Test
    fun customersSeeOnlyTheirOwnOrders() {
        val alice = Caller("alice", Role.Customer)
        val staff = Caller("staff-1", Role.Staff)
        assertTrue(AccessRules.canViewOrder(alice, "alice"))
        assertFalse(AccessRules.canViewOrder(alice, "bob"))
        assertTrue(AccessRules.canViewOrder(staff, "bob"))
    }

    @Test
    fun staffActionsNeedTheStaffRole() {
        val customer = Caller("alice", Role.Customer)
        AccessRules.StaffAction.entries.forEach { action ->
            assertFalse(action.name, AccessRules.canPerform(customer, action))
            assertTrue(action.name, AccessRules.canPerform(Caller("s", Role.Staff), action))
        }
        assertTrue(AccessRules.canCustomerCancel(customer, "alice", approved = false))
        assertFalse(AccessRules.canCustomerCancel(customer, "alice", approved = true))
        assertFalse(AccessRules.canCustomerCancel(customer, "bob", approved = false))
    }

    @Test
    fun theCustomerApiHasNoStaffActions() {
        // Approving, pricing and moving orders must only exist on the server, never in the app.
        val methods = OrderService::class.java.methods.map { it.name.lowercase() }
        listOf("approve", "decline", "price", "stage", "collect", "generate").forEach { word ->
            assertTrue("OrderService must not have a '$word' method", methods.none { it.contains(word) })
        }
    }

    @Test
    fun referencesAreUnguessableAndVotesAreOnce() {
        assertTrue(AccessRules.isUnguessableReference("WDO-7F3K-92QD"))
        assertFalse(AccessRules.isUnguessableReference("WDO-0001"))
        assertTrue(AccessRules.canVote(alreadyVoted = false, pollOpen = true))
        assertFalse(AccessRules.canVote(alreadyVoted = true, pollOpen = true))
        assertFalse(AccessRules.canVote(alreadyVoted = false, pollOpen = false))
    }

    @Test
    fun withoutAServerNothingIsSentOrMadeUp() = runBlocking {
        val orders = UnavailableOrderService()
        assertFalse(orders.availability.canUse)
        assertEquals(RemoteResult.NotConfigured, orders.submit(ManufacturingRequest(Design(text = "Hi"), null, "")))
        assertEquals(RemoteResult.NotConfigured, orders.myOrders())
        assertEquals(RemoteResult.NotConfigured, UnavailablePollService().polls())
    }

    private fun tempDir(): File = Files.createTempDirectory("demo-backend").toFile()

    @Test
    fun demoServiceHidesOtherCustomersOrders() = runBlocking {
        val service = DemoOrderService(tempDir())
        val mine = (service.myOrders() as RemoteResult.Success).value
        assertTrue(mine.isNotEmpty())
        assertTrue(mine.none { it.reference == "WDO-OTHR-CUST" })
        assertTrue(mine.all { it.isSample })
    }

    @Test
    fun demoServiceNeverAdvancesARequestByItself() = runBlocking {
        val dir = tempDir()
        val service = DemoOrderService(dir)
        val design = Design(id = 5, text = "AOIFE", reference = "WDD-ABCD-EFGH")
        val sent = (service.submit(ManufacturingRequest(design, null, "Please centre it")) as RemoteResult.Success).value
        assertEquals(OrderStage.Submitted, sent.stage)
        assertTrue(AccessRules.isUnguessableReference(sent.reference))
        // Fetch again later (a new service on the same store, like an app restart): still submitted.
        val again = (DemoOrderService(dir).myOrders() as RemoteResult.Success).value.first { it.reference == sent.reference }
        assertEquals(OrderStage.Submitted, again.stage)
        assertEquals("Please centre it", again.customerInstructions)
    }

    @Test
    fun demoServiceRejectsIncompleteDesigns() = runBlocking {
        val result = DemoOrderService(tempDir()).submit(ManufacturingRequest(Design(id = 5, text = ""), null, ""))
        assertTrue(result is RemoteResult.Rejected)
    }
}
