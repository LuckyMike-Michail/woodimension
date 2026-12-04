package com.woodimension.app

import com.woodimension.app.data.cloud.CloudOrderMapper
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.remote.WireFormat
import com.woodimension.app.data.model.Design
import com.woodimension.shared.OrderStatus
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class CloudOrderMapperTest {
    private val t0 = Instant.parse("2026-12-01T10:00:00Z")
    private val toInstant: (Any?) -> Instant? = { it as? Instant }
    private val design = WireFormat.designToJson(Design(name = "My tag", text = "MIKE", reference = "WDD-AAAA-BBBB"))
    private fun data(status: String, extra: Map<String, Any?> = emptyMap()) = mapOf(
        "reference" to "WDO-AB12-CD34", "status" to status, "productName" to "Keychain: My tag",
        "design" to CloudOrderMapper.jsonToMap(design), "instructions" to "Centre it.",
        "createdAt" to t0, "updatedAt" to t0.plusSeconds(60),
    ) + extra

    @Test
    fun everyBackendStatusIsKnownToTheApp() {
        // If the backend gains a status, this fails until the app decides how to show it.
        OrderStatus.entries.forEach { assertNotNull("no mapping for ${it.id}", CloudOrderMapper.shown(it.id)) }
        assertNull(CloudOrderMapper.shown("teleporting"))
        assertNull(CloudOrderMapper.shown(null))
    }

    @Test
    fun aRequestCanBeCancelledOnlyUntilItIsApproved() {
        fun can(status: String) = CloudOrderMapper.order("WDO-AB12-CD34", data(status), emptyList(), toInstant)!!.canCancel
        assertTrue(can("submitted"))
        assertTrue(can("under_review"))
        assertTrue("waiting for the customer", can("awaiting_customer"))
        listOf("approved", "material_preparation", "engraving", "finishing", "quality_inspection", "ready_for_collection", "shipped",
            "collected", "completed", "declined", "cancelled").forEach { assertTrue("$it must not be cancellable", !can(it)) }
        // A sample order or one sent as a PDF is never cancelled through the online service.
        val base = CloudOrderMapper.order("WDO-AB12-CD34", data("submitted"), emptyList(), toInstant)!!
        assertTrue(!base.copy(isSample = true).canCancel)
        assertTrue(!base.copy(sentVia = com.woodimension.app.data.model.RequestChannel.Pdf).canCancel)
    }

    @Test
    fun mapsAnApprovedOrderWithItsPriceAndDate() {
        val o = CloudOrderMapper.order("WDO-AB12-CD34", data("approved", mapOf("priceCents" to 650L, "currency" to "EUR", "estimatedCollection" to "2026-12-12")), emptyList(), toInstant)!!
        assertEquals(OrderStage.Approved, o.stage)
        assertNull(o.issue)
        assertEquals("€6.50", o.confirmedPriceLabel)
        assertEquals(LocalDate.of(2026, 12, 12), o.estimatedCollection)
        assertEquals("MIKE", o.design.text)
        assertEquals("WDO-AB12-CD34", o.reference)
        assertTrue(o.isConfirmedOrder)
    }

    @Test
    fun awaitingCustomerIsUnderReviewWithAChangesRequestedNote() {
        val o = CloudOrderMapper.order("x", data("awaiting_customer"), emptyList(), toInstant)!!
        assertEquals(OrderStage.UnderReview, o.stage)
        assertEquals(OrderIssue.ChangesRequested, o.issue)
    }

    @Test
    fun shippedShowsAsReadyWithTheTrackingReference() {
        val o = CloudOrderMapper.order("x", data("shipped", mapOf("trackingReference" to "AN123IE")), emptyList(), toInstant)!!
        assertEquals(OrderStage.ReadyForCollection, o.stage)
        assertTrue(o.message.contains("on its way") && o.message.contains("AN123IE"))
    }

    @Test
    fun aDeclinedOrderKeepsTheStageItReached() {
        val events = listOf(
            CloudOrderMapper.event(mapOf("status" to "submitted", "at" to t0), toInstant)!!,
            CloudOrderMapper.event(mapOf("status" to "under_review", "at" to t0.plusSeconds(5)), toInstant)!!,
            CloudOrderMapper.event(mapOf("status" to "declined", "message" to "Too detailed to engrave.", "at" to t0.plusSeconds(9)), toInstant)!!,
        )
        val o = CloudOrderMapper.order("x", data("declined"), events, toInstant)!!
        assertEquals(OrderIssue.Declined, o.issue)
        assertEquals(OrderStage.UnderReview, o.stage)
        assertEquals("Too detailed to engrave.", o.message)
        assertTrue(o.category.name == "Closed")
    }

    @Test
    fun anOrderWithAnUnknownStatusOrNoDesignIsRefusedNotGuessed() {
        assertNull(CloudOrderMapper.order("x", data("teleporting"), emptyList(), toInstant))
        assertNull(CloudOrderMapper.order("x", data("submitted") - "design", emptyList(), toInstant))
        assertNull(CloudOrderMapper.order("x", data("submitted") - "createdAt", emptyList(), toInstant))
    }

    @Test
    fun designsSurviveTheTripToTheBackendAndBack() {
        val original = Design(name = "My tag", text = "MIKE", reference = "WDD-AAAA-BBBB")
        val roundTrip = WireFormat.designFromJson(JSONObject(CloudOrderMapper.jsonToMap(WireFormat.designToJson(original))))
        assertEquals(original.text, roundTrip.text)
        assertEquals(original.category, roundTrip.category)
        assertEquals(original.wood, roundTrip.wood)
        assertEquals(original.shape, roundTrip.shape)
    }

    @Test
    fun yourOwnCancelNoteIsNotShownAsAMessageFromWoodimension() {
        val at = java.time.Instant.parse("2026-12-01T10:00:00Z")
        val mine = com.woodimension.app.data.model.ProductionEvent(null, com.woodimension.app.data.model.OrderIssue.Cancelled, at, CloudOrderMapper.CUSTOMER_CANCEL_NOTE)
        val theirs = com.woodimension.app.data.model.ProductionEvent(com.woodimension.app.data.model.OrderStage.UnderReview, null, at, "We are checking the grain.")
        assertEquals("", CloudOrderMapper.order("WDO-AB12-CD34", data("cancelled"), listOf(mine), toInstant)!!.message)
        assertEquals("We are checking the grain.", CloudOrderMapper.order("WDO-AB12-CD34", data("cancelled"), listOf(theirs, mine), toInstant)!!.message)
    }
}
