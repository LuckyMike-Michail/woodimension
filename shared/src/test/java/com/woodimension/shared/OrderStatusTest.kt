package com.woodimension.shared

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderStatusTest {
    /** backend/spec/order-status.json, the file the Cloud Functions read. */
    private val spec = JSONObject(javaClass.classLoader!!.getResourceAsStream("order-status.json")!!.bufferedReader().readText())

    @Test
    fun theKotlinStatusesMatchTheBackendSpecExactly() {
        val statuses = spec.getJSONArray("statuses")
        assertEquals(statuses.length(), OrderStatus.entries.size)
        for (i in 0 until statuses.length()) {
            val s = statuses.getJSONObject(i)
            val kotlin = OrderStatus.entries[i]
            assertEquals(s.getString("id"), kotlin.id)
            assertEquals(s.getString("label"), kotlin.label)
            assertEquals(s.getString("group"), kotlin.group.name.lowercase())
            assertEquals(s.getBoolean("customerCanCancel"), kotlin.customerCanCancel)
        }
    }

    @Test
    fun theKotlinTransitionsMatchTheBackendSpecExactly() {
        val transitions = spec.getJSONObject("transitions")
        for (status in OrderStatus.entries) {
            val fromSpec = transitions.getJSONArray(status.id).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
            assertEquals("moves from ${status.id}", fromSpec, status.next.map { it.id }.toSet())
        }
    }

    @Test
    fun theCustomerAppsExistingStageIdsAreAllStillValid() {
        // The ids the Android app stored before the backend existed (OrderStage.id).
        listOf("submitted", "under_review", "approved", "material_preparation", "engraving", "finishing",
            "quality_inspection", "ready_for_collection", "collected").forEach { assertTrue(it, OrderStatus.fromId(it) != null) }
        assertEquals(null, OrderStatus.fromId("approve"))
        assertEquals(null, OrderStatus.fromId(null))
    }

    @Test
    fun endedOrdersCantMoveAndEveryStatusIsReachable() {
        listOf(OrderStatus.Collected, OrderStatus.Completed, OrderStatus.Declined, OrderStatus.Cancelled).forEach {
            assertTrue(it.isEnded)
        }
        val seen = mutableSetOf(OrderStatus.Submitted)
        val queue = ArrayDeque(listOf(OrderStatus.Submitted))
        while (queue.isNotEmpty()) queue.removeFirst().next.forEach { if (seen.add(it)) queue.add(it) }
        assertEquals(OrderStatus.entries.toSet(), seen)
    }

    @Test
    fun requiredInputsMatchTheBackendSpec() {
        val requirements = spec.getJSONObject("requirements")
        for (status in OrderStatus.entries) {
            val specNeeds = if (requirements.has(status.id)) requirements.getJSONArray(status.id).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } else emptySet()
            val needs = OrderRules.requiredInputs(status).flatMap {
                when (it) {
                    RequiredInput.Price -> listOf("priceCents", "currency")
                    RequiredInput.CustomerMessage -> listOf("customerMessage")
                    RequiredInput.TrackingReference -> listOf("trackingReference")
                }
            }.toSet()
            assertEquals("inputs for ${status.id}", specNeeds, needs)
        }
    }

    @Test
    fun rulesRequireWhatTheServerRequires() {
        fun check(from: OrderStatus, to: OrderStatus, change: StatusChange = StatusChange()) = OrderRules.check(from, to, change)
        assertEquals(StatusCheck.Ok, check(OrderStatus.Submitted, OrderStatus.UnderReview))
        assertTrue(check(OrderStatus.Submitted, OrderStatus.Approved, StatusChange(priceCents = 500, currency = "EUR")) is StatusCheck.Invalid) // skips review
        assertTrue(check(OrderStatus.UnderReview, OrderStatus.Approved) is StatusCheck.Invalid)
        assertTrue(check(OrderStatus.UnderReview, OrderStatus.Approved, StatusChange(priceCents = 500, currency = "USD")) is StatusCheck.Invalid)
        assertTrue(check(OrderStatus.UnderReview, OrderStatus.Approved, StatusChange(priceCents = -1, currency = "EUR")) is StatusCheck.Invalid)
        assertEquals(StatusCheck.Ok, check(OrderStatus.UnderReview, OrderStatus.Approved, StatusChange(priceCents = 650, currency = "EUR", estimatedDate = "2026-12-12")))
        assertTrue(check(OrderStatus.UnderReview, OrderStatus.Declined) is StatusCheck.Invalid)
        assertEquals(StatusCheck.Ok, check(OrderStatus.UnderReview, OrderStatus.Declined, StatusChange(customerMessage = "Too detailed to engrave.")))
        assertTrue(check(OrderStatus.UnderReview, OrderStatus.AwaitingCustomer, StatusChange(customerMessage = "  ")) is StatusCheck.Invalid)
        assertTrue(check(OrderStatus.ReadyForCollection, OrderStatus.Shipped) is StatusCheck.Invalid)
        assertEquals(StatusCheck.Ok, check(OrderStatus.ReadyForCollection, OrderStatus.Shipped, StatusChange(trackingReference = "AN123456789IE")))
        assertTrue(check(OrderStatus.Approved, OrderStatus.MaterialPreparation, StatusChange(priceCents = 100)) is StatusCheck.Invalid)
        assertTrue(check(OrderStatus.Approved, OrderStatus.MaterialPreparation, StatusChange(estimatedDate = "next week")) is StatusCheck.Invalid)
        assertTrue(check(OrderStatus.Approved, OrderStatus.MaterialPreparation, StatusChange(estimatedDate = "2026-13-45")) is StatusCheck.Invalid)
        assertTrue(check(OrderStatus.Approved, OrderStatus.MaterialPreparation, StatusChange(internalNote = "x".repeat(1001))) is StatusCheck.Invalid)
    }
}

class StaffAndConfigTest {
    @Test
    fun onlyAnExplicitTrueClaimMakesStaff() {
        assertTrue(StaffAccess.isStaff(mapOf("admin" to true)))
        assertFalse(StaffAccess.isStaff(emptyMap()))
        assertFalse(StaffAccess.isStaff(mapOf("admin" to false)))
        assertFalse(StaffAccess.isStaff(mapOf("admin" to "true")))
        assertFalse(StaffAccess.isStaff(mapOf("role" to "admin")))
    }

    @Test
    fun phoneSignInStaysOffUntilApproved() {
        assertFalse(FeatureFlag.PhoneAuth.defaultEnabled)
    }

    @Test
    fun configsNeverPointAtARealProjectUnlessExplicitlyProduction() {
        assertTrue(CloudConfig.emulator("com.woodimension.studio").isConfigured)
        assertEquals("demo-woodimension", CloudConfig.emulator("x").projectId)
        assertFalse(CloudConfig.NotSetUp.isConfigured)
        assertFalse(CloudConfig(CloudEnvironment.Demo, "anything", "x", "k").isConfigured)
        // A real-looking project id in an emulator config is not accepted.
        assertFalse(CloudConfig(CloudEnvironment.Emulator, "woodimension-prod", "x", "k").isConfigured)
        // A demo- project id in a production config is not accepted either.
        assertFalse(CloudConfig(CloudEnvironment.Production, "demo-woodimension", "x", "k").isConfigured)
        assertTrue(CloudConfig(CloudEnvironment.Production, "woodimension-prod", "1:2:android:3", "key").isConfigured)
    }
}
