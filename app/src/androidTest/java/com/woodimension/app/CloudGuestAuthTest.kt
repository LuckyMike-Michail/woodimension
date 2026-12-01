package com.woodimension.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.woodimension.app.data.cloud.CloudBootstrap
import com.woodimension.app.data.cloud.FirebaseGuestIdentity
import com.woodimension.app.data.cloud.GuestState
import com.woodimension.shared.CloudConfig
import com.woodimension.shared.StaffAccess
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * Runs the real guest sign-in against the LOCAL Firebase emulators and the real security rules
 * (backend/firestore.rules). Start them first: `cd backend && npm run emulators`. Debug builds only.
 */
@RunWith(AndroidJUnit4::class)
class CloudGuestAuthTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val identity get() = CloudBootstrap.identity(context) as FirebaseGuestIdentity

    private fun <T> await(task: com.google.android.gms.tasks.Task<T>): T = Tasks.await(task, 20, TimeUnit.SECONDS)

    /** A second, separate guest: its own Firebase app, so it gets its own anonymous identity. */
    private fun anotherGuest(): Pair<FirebaseAuth, FirebaseFirestore> {
        val name = "other-guest"
        val config = CloudConfig.emulator()
        val app = FirebaseApp.getApps(context).firstOrNull { it.name == name } ?: FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder().setProjectId(config.projectId).setApplicationId(config.applicationId).setApiKey(config.apiKey).build(),
            name,
        ).also {
            FirebaseAuth.getInstance(it).useEmulator(config.emulatorHost, CloudConfig.AUTH_PORT)
            FirebaseFirestore.getInstance(it).useEmulator(config.emulatorHost, CloudConfig.FIRESTORE_PORT)
        }
        val auth = FirebaseAuth.getInstance(app)
        if (auth.currentUser == null) await(auth.signInAnonymously())
        return auth to FirebaseFirestore.getInstance(app)
    }

    private fun orderFor(uid: String, reference: String) = mapOf(
        "schemaVersion" to 1, "reference" to reference, "ownerUid" to uid, "status" to "submitted",
        "productId" to "keychain", "productName" to "Personalised Keychain",
        "design" to mapOf("name" to "Test tag", "text" to "HI"), "instructions" to "Instrumented test",
        "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun newReference(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        fun part() = (1..4).map { alphabet.random() }.joinToString("")
        return "WDO-${part()}-${part()}"
    }

    @Test
    fun aGuestIsAnonymousKeepsTheSameIdentityAndHasNoStaffPower() = runBlocking {
        assertTrue(identity.isAvailable)
        val first = identity.ensureGuest()
        assertTrue("signed in as a guest: $first", first is GuestState.Guest)
        assertEquals("the same identity across calls", first, identity.ensureGuest())
        val user = identity.auth.currentUser!!
        assertTrue(user.isAnonymous)
        assertTrue("no email, no phone", user.email == null && user.phoneNumber == null)
        val claims = await(user.getIdToken(true)).claims
        assertFalse("a guest is never staff", StaffAccess.isStaff(claims))
    }

    @Test
    fun aGuestCannotCreateAnOrderDirectlyOrChangeOneButCanReadTheirOwn() = runBlocking {
        identity.signOut() // a fresh guest, so the one-request-a-minute rule isn't tripped by an earlier run
        val me = (identity.ensureGuest() as GuestState.Guest).uid
        val reference = newReference()
        val orders = identity.firestore.collection("orders")
        // Orders are created by the server only (the submitOrder function), never from a client.
        try { await(orders.document(reference).set(orderFor(me, reference))); fail("a direct create must be refused") } catch (e: Exception) { assertDenied(e) }

        // Send one properly, through the service.
        val sent = CloudBootstrap.orderService(context)!!.submit(
            com.woodimension.app.data.model.ManufacturingRequest(
                design = com.woodimension.app.data.model.Design(id = 1, name = "Test tag", text = "HI", reference = "WDD-TEST-0001"),
                productId = "keychain", customerInstructions = "Instrumented test",
            ),
        )
        assertTrue("sent: $sent", sent is com.woodimension.app.data.remote.RemoteResult.Success)
        val mine = (sent as com.woodimension.app.data.remote.RemoteResult.Success).value
        assertEquals("submitted", await(orders.document(mine.reference).get()).getString("status"))

        // Another guest can't read it, edit it, or delete it.
        val (otherAuth, otherDb) = anotherGuest()
        assertNotEquals(me, otherAuth.currentUser!!.uid)
        try { await(otherDb.collection("orders").document(mine.reference).get()); fail("someone else's order must be unreadable") } catch (e: Exception) { assertDenied(e) }
        try { await(otherDb.collection("orders").document(mine.reference).update("status", "approved")); fail("must not be editable") } catch (e: Exception) { assertDenied(e) }

        // The owner can't approve it themselves either (status changes are server-only).
        try { await(orders.document(mine.reference).update("status", "approved")); fail("owner can't change status") } catch (e: Exception) { assertDenied(e) }
    }

    @Test
    fun aGuestCannotGrantThemselvesStaffRights() = runBlocking {
        val me = (identity.ensureGuest() as GuestState.Guest).uid
        val profile = identity.firestore.collection("users").document(me)
        try { await(profile.set(mapOf("createdAt" to FieldValue.serverTimestamp(), "admin" to true))); fail("admin flag must be refused") } catch (e: Exception) { assertDenied(e) }
        try { await(profile.set(mapOf("createdAt" to FieldValue.serverTimestamp(), "role" to "admin"))); fail("role must be refused") } catch (e: Exception) { assertDenied(e) }
        val claims = await(identity.auth.currentUser!!.getIdToken(true)).claims
        assertFalse(StaffAccess.isStaff(claims))
    }

    private fun assertDenied(e: Exception) {
        val cause = (e as? java.util.concurrent.ExecutionException)?.cause ?: e
        val code = (cause as? FirebaseFirestoreException)?.code
        assertEquals("expected PERMISSION_DENIED but got $cause", FirebaseFirestoreException.Code.PERMISSION_DENIED, code)
    }
}
