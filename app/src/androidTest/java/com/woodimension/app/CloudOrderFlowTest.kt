package com.woodimension.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.woodimension.app.data.cloud.CloudBootstrap
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.ManufacturingRequest
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.shared.CloudConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * The whole loop on a device, against the LOCAL backend: the customer app sends a manufacturing request,
 * staff approve it through the real Cloud Function, and the customer app reads back an approved order with
 * its price and date. Start the emulators and seed them first:
 * `cd backend && npm run emulators` then `npm run seed` (the test uses the seeded staff account).
 */
@RunWith(AndroidJUnit4::class)
class CloudOrderFlowTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val service get() = CloudBootstrap.orderService(context)!!

    private fun <T> await(task: com.google.android.gms.tasks.Task<T>): T = Tasks.await(task, 30, TimeUnit.SECONDS)

    /** Staff, as in Woodimension Studio: the seeded owner account, which has the staff claim. */
    private fun staffDb(): FirebaseFirestore {
        val config = CloudConfig.emulator()
        val app = FirebaseApp.getApps(context).firstOrNull { it.name == "staff" } ?: FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder().setProjectId(config.projectId).setApplicationId(config.applicationId).setApiKey(config.apiKey).build(),
            "staff",
        ).also {
            FirebaseAuth.getInstance(it).useEmulator(config.emulatorHost, CloudConfig.AUTH_PORT)
            FirebaseFirestore.getInstance(it).useEmulator(config.emulatorHost, CloudConfig.FIRESTORE_PORT)
        }
        val auth = FirebaseAuth.getInstance(app)
        if (auth.currentUser == null) await(auth.signInWithEmailAndPassword("owner@woodimension.test", "local-emulator-only"))
        await(auth.currentUser!!.getIdToken(true)) // pick up the staff claim
        return FirebaseFirestore.getInstance(app)
    }

    /** A brand-new guest, so the one-request-a-minute rule never trips between tests. */
    private fun freshGuest() = runBlocking {
        val identity = CloudBootstrap.identity(context) as com.woodimension.app.data.cloud.FirebaseGuestIdentity
        identity.signOut()
        identity.ensureGuest()
    }

    private fun request(text: String = "MIKE", instructions: String = "Centre it.") = ManufacturingRequest(
        design = Design(id = 7, name = "Flow tag", text = text, reference = "WDD-FLOW-0001"),
        productId = "keychain",
        customerInstructions = instructions,
    )

    /** The same checked transaction Studio makes for a status change. */
    private fun move(db: FirebaseFirestore, reference: String, to: String, vararg extra: Pair<String, Any>) {
        val staffUid = FirebaseAuth.getInstance(FirebaseApp.getInstance("staff")).currentUser!!.uid
        val fields = extra.toMap()
        await(
            db.runTransaction { tx ->
                val orderRef = db.collection("orders").document(reference)
                val order = tx.get(orderRef)
                val update = mutableMapOf<String, Any?>("status" to to, "updatedAt" to FieldValue.serverTimestamp(), "updatedBy" to staffUid)
                fields["priceCents"]?.let { update["priceCents"] = it; update["currency"] = "EUR" }
                fields["estimatedDate"]?.let { update["estimatedCollection"] = it }
                fields["customerMessage"]?.let { update["message"] = it }
                tx.update(orderRef, update)
                tx.set(
                    db.collection("orderEvents").document(),
                    mapOf("orderId" to reference, "ownerUid" to order.getString("ownerUid"), "visibility" to "customer", "status" to to,
                        "from" to order.getString("status"), "message" to fields["customerMessage"], "at" to FieldValue.serverTimestamp()),
                )
                tx.set(
                    db.collection("adminAuditLogs").document(),
                    mapOf("action" to "order.status", "by" to staffUid, "orderId" to reference, "from" to order.getString("status"), "to" to to, "at" to FieldValue.serverTimestamp()),
                )
                null
            },
        )
    }

    @Test
    fun aRequestIsSentApprovedByStaffAndTheCustomerSeesIt() = runBlocking {
        freshGuest()
        val sent = service.submit(request())
        assertTrue("sent: $sent", sent is RemoteResult.Success)
        val first: Order = (sent as RemoteResult.Success).value
        assertEquals(OrderStage.Submitted, first.stage)
        assertTrue("the server issued the reference", Regex("^WDO-[A-Z0-9]{4}-[A-Z0-9]{4}$").matches(first.reference))
        assertEquals("Centre it.", first.customerInstructions)
        assertEquals("MIKE", first.design.text)
        assertEquals(null, first.confirmedPriceCents)

        // Staff review and approve it, with a price and a date.
        val staff = staffDb()
        move(staff, first.reference, "under_review")
        move(staff, first.reference, "approved", "priceCents" to 650, "currency" to "EUR", "estimatedDate" to "2026-12-12", "customerMessage" to "Approved. We'll start soon.")

        // The customer's app now shows it approved, with the confirmed price and the message.
        val mine = service.myOrders()
        assertTrue("orders: $mine", mine is RemoteResult.Success)
        val order = (mine as RemoteResult.Success).value.first { it.reference == first.reference }
        assertEquals(OrderStage.Approved, order.stage)
        assertEquals("€6.50", order.confirmedPriceLabel)
        assertEquals(LocalDate.of(2026, 12, 12), order.estimatedCollection)
        assertEquals("Approved. We'll start soon.", order.message)
        assertTrue("the timeline has the steps", order.events.map { it.stage } == listOf(OrderStage.Submitted, OrderStage.UnderReview, OrderStage.Approved))
        assertTrue(order.isConfirmedOrder)

        // And a decline ends an order and keeps the stage it reached.
        freshGuest()
        val second = (service.submit(request(text = "ADA")) as RemoteResult.Success).value
        move(staff, second.reference, "under_review")
        move(staff, second.reference, "declined", "customerMessage" to "Too detailed to engrave.")
        val declined = (service.myOrders() as RemoteResult.Success).value.first { it.reference == second.reference }
        assertNotNull(declined.issue)
        assertEquals(OrderStage.UnderReview, declined.stage)
        assertEquals("Too detailed to engrave.", declined.message)
    }

    @Test
    fun aRequestCanBeCancelledUntilApprovedAndThenNotAnyMore() = runBlocking {
        freshGuest()
        val first = (service.submit(request()) as RemoteResult.Success).value
        assertTrue(first.canCancel)
        val cancelled = service.cancel(first.reference)
        assertTrue("cancel: $cancelled", cancelled is RemoteResult.Success)
        val mine = (service.myOrders() as RemoteResult.Success).value.first { it.reference == first.reference }
        assertEquals(OrderIssue.Cancelled, mine.issue)
        assertTrue(!mine.canCancel)
        assertTrue("the timeline says so", mine.events.any { it.message == "Cancelled by you." })
        assertTrue("a second cancel is refused", service.cancel(first.reference) is RemoteResult.Rejected)

        // Once Woodimension has approved a request, the customer can't cancel it from the app.
        freshGuest()
        val second = (service.submit(request(text = "ADA")) as RemoteResult.Success).value
        val staff = staffDb()
        move(staff, second.reference, "under_review")
        move(staff, second.reference, "approved", "priceCents" to 650, "currency" to "EUR")
        val refused = service.cancel(second.reference)
        assertTrue("got $refused", refused is RemoteResult.Rejected)
        val still = (service.myOrders() as RemoteResult.Success).value.first { it.reference == second.reference }
        assertEquals(OrderStage.Approved, still.stage)
    }

    @Test
    fun aSecondRequestWithinAMinuteIsRefusedWithAFriendlyMessage() = runBlocking {
        freshGuest()
        val first = service.submit(request(text = "ONE"))
        assertTrue("first: $first", first is RemoteResult.Success)
        val second = service.submit(request(text = "TWO"))
        assertTrue("second: $second", second is RemoteResult.Rejected)
        assertTrue((second as RemoteResult.Rejected).message.contains("minute"))
    }

    @Test
    fun aBlankDesignOrAnUnsavedOneIsRejectedBeforeAnythingIsSent() = runBlocking {
        assertTrue(service.submit(request(text = "  ")) is RemoteResult.Rejected)
        val unsaved = request().copy(design = request().design.copy(id = 0))
        assertTrue(service.submit(unsaved) is RemoteResult.Rejected)
    }

    @Test
    fun theServerRefusesAnOverlongNote() = runBlocking {
        freshGuest()
        val result = service.submit(request(instructions = "x".repeat(301)))
        assertTrue("got $result", result is RemoteResult.Rejected)
    }
}
