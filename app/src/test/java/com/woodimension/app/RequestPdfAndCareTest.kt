package com.woodimension.app

import com.woodimension.app.data.care.CareReminderRules
import com.woodimension.app.data.content.SampleCatalog
import com.woodimension.app.data.content.WoodCare
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.data.model.RequestChannel
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.orders.OrdersConfig
import com.woodimension.app.data.orders.RequestDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/** Manufacturing requests without the online service, and wood care reminders. */
class RequestPdfAndCareTest {
    private val design = Design(id = 3, name = "Birthday tag", text = "MIKE", reference = "WDD-ABCD-1234")
    private val product = SampleCatalog.products.first { it.category == design.category }
    private val now = ZonedDateTime.of(2026, 11, 29, 12, 0, 0, 0, ZoneId.of("UTC"))

    @Test
    fun theRequestHoldsTheDesignAndNoPrivateDetails() {
        val doc = RequestDocument.from(design, product, "  Centre the text lower  ", "WDO-WXYZ-9876", "0.3.0", now)
        val all = doc.rows.joinToString("\n") { "${it.first}: ${it.second}" }
        for (needed in listOf("WDO-WXYZ-9876", "WDD-ABCD-1234", "Birthday tag", "Birch wood", "MIKE", "Estimated price", "Dimensions", "Font", "Pattern", "Engraving depth")) {
            assertTrue("$needed is on the request", all.contains(needed))
        }
        assertEquals("Centre the text lower", doc.instructions)
        assertFalse("never a registration code", (all + doc.asText()).contains("registration code", ignoreCase = true) && all.contains("WD-"))
        assertTrue(doc.asText().contains(RequestDocument.NOTICE))
        assertEquals("Manufacturing request WDO-WXYZ-9876: ${product.name}", doc.subject)
    }

    @Test
    fun requestsCanBeEmailedToWoodimensionsOrdersMailbox() {
        // Woodimension's own orders mailbox (never a personal address).
        assertEquals("woodimensionsupportorders@gmail.com", OrdersConfig.EMAIL_ADDRESS)
        assertTrue(OrdersConfig.emailAvailable)
    }

    @Test
    fun emailedAndPdfRequestsAreMarkedAsOffline() {
        assertFalse(RequestChannel.Service.isOffline)
        assertTrue(RequestChannel.Email.isOffline); assertTrue(RequestChannel.Pdf.isOffline)
        assertEquals(RequestChannel.Service, RequestChannel.fromId(null))
        assertEquals(RequestChannel.Email, RequestChannel.fromId("email"))
        assertEquals(RequestChannel.Service, RequestChannel.fromId("something else"))
    }

    @Test
    fun aReminderIsDueAfterTheInterval_onceUntilCareIsDone() {
        val day = 86_400_000L
        val since = 1_000_000_000L
        val interval = 90
        // Not yet.
        assertFalse(CareReminderRules.isDue(since, null, null, since + 89 * day, interval))
        // Due on the day.
        assertTrue(CareReminderRules.isDue(since, null, null, since + 90 * day, interval))
        // Sent already: no repeat the next day, or ever, until care is done.
        assertFalse(CareReminderRules.isDue(since, null, since + 90 * day, since + 91 * day, interval))
        assertFalse(CareReminderRules.isDue(since, null, since + 90 * day, since + 400 * day, interval))
        // Care done at day 100: the next one counts from then, and a new reminder can be sent.
        val done = since + 100 * day
        assertFalse(CareReminderRules.isDue(since, done, since + 90 * day, done + 89 * day, interval))
        assertTrue(CareReminderRules.isDue(since, done, since + 90 * day, done + 90 * day, interval))
        assertEquals(done + 90 * day, CareReminderRules.dueAt(since, done, interval))
    }

    @Test
    fun carePlansFollowTheCareGuide() {

        val birch = com.woodimension.app.data.model.WoodType.Birch
        val keychain = WoodCare.planFor(com.woodimension.app.data.model.ProductCategory.Keychain, birch)
        assertEquals(30, keychain.intervalDays)
        assertEquals(30, WoodCare.planFor(com.woodimension.app.data.model.ProductCategory.Coaster, birch).intervalDays)
        assertEquals(90, WoodCare.planFor(com.woodimension.app.data.model.ProductCategory.Bookmark, birch).intervalDays)
        // Every third reminder is the deeper care (wax): reminders 1 and 2 clean, reminder 3 waxes, then again.
        assertEquals("Time to clean your keychain", keychain.nextTask(0))
        assertEquals("Time to clean your keychain", keychain.nextTask(1))
        assertEquals("Time to clean and wax your keychain", keychain.nextTask(2))
        assertEquals("Time to clean your keychain", keychain.nextTask(3))
        assertEquals("Time to clean and wax your keychain", keychain.nextTask(5))
        // Bookmarks have no deeper care.
        assertEquals("Time to dust your bookmark", WoodCare.planFor(com.woodimension.app.data.model.ProductCategory.Bookmark, birch).nextTask(2))
    }

    @Test
    fun everyWoodTheAppOffersHasACareGuideAndInterval() {
        for (wood in listOf(WoodType.Birch, WoodType.Spruce)) {
            val guide = WoodCare.forWood(wood)
            assertTrue(guide.steps.isNotEmpty())
            assertTrue("a sensible interval", guide.reminderIntervalDays in 1..365)
            assertNotNull(WoodCare.forWoodId(wood.id))
        }
        assertEquals(null, WoodCare.forWoodId("oak"))
    }

    @Test
    fun followingRemindersCountsTowardWoodCareExpert() {
        assertFalse(CareReminderRules.countsTowardExpert(0))
        assertFalse(CareReminderRules.countsTowardExpert(WoodCare.CARE_DONE_FOR_EXPERT - 1))
        assertTrue(CareReminderRules.countsTowardExpert(WoodCare.CARE_DONE_FOR_EXPERT))
    }

    @Test
    fun careRemindersAreTheirOwnNotificationKind() {
        val kind = NotificationCategory.CareReminders
        assertFalse("works on the phone, needs no server", kind.needsServer)
        assertEquals(kind, NotificationCategory.fromKey("care_reminders"))
        assertFalse(kind.private)
    }
}
