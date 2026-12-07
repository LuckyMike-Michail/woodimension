package com.woodimension.app

import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.VerificationSource
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.update.UpdateChecker
import com.woodimension.app.data.update.UpdateReminder
import com.woodimension.app.data.update.UpdateReminderRules
import com.woodimension.app.ui.navigation.Routes
import com.woodimension.app.widget.WidgetContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class Phase4PolishTest {

    // ---- Update reminders --------------------------------------------------------------------

    private val published = Instant.parse("2026-12-01T10:00:00Z")
    private fun remind(choice: UpdateReminder, after: Duration, latest: String = "0.7.0", installed: String = "0.6.0", reminded: String? = null) =
        UpdateReminderRules.shouldRemind(choice, installed, latest, published, reminded, published.plus(after))

    @Test
    fun reminders_offNeverRemind() {
        assertFalse(remind(UpdateReminder.Off, Duration.ofDays(30)))
    }

    @Test
    fun reminders_waitTheChosenTime() {
        assertFalse(remind(UpdateReminder.OneDay, Duration.ofHours(23)))
        assertTrue(remind(UpdateReminder.OneDay, Duration.ofHours(24)))
        assertFalse(remind(UpdateReminder.OneWeek, Duration.ofDays(6)))
        assertTrue(remind(UpdateReminder.OneWeek, Duration.ofDays(7)))
    }

    @Test
    fun reminders_onlyOncePerVersion_andANewerVersionStartsAgain() {
        assertFalse(remind(UpdateReminder.OneDay, Duration.ofDays(3), reminded = "0.7.0"))
        assertTrue(remind(UpdateReminder.OneDay, Duration.ofDays(3), latest = "0.8.0", reminded = "0.7.0"))
    }

    @Test
    fun reminders_notWhenUpToDate_orWithoutADate() {
        assertFalse(remind(UpdateReminder.OneDay, Duration.ofDays(3), latest = "0.6.0"))
        assertFalse(remind(UpdateReminder.OneDay, Duration.ofDays(3), latest = "0.7.0", installed = "0.7.0-demo"))
        assertFalse(UpdateReminderRules.shouldRemind(UpdateReminder.OneDay, "0.6.0", "0.7.0", null, null, published.plus(Duration.ofDays(9))))
    }

    @Test
    fun releaseDate_isReadFromGitHub() {
        val json = """{"tag_name":"v0.7.0","html_url":"https://github.com/LuckyMike-Michail/woodimension/releases/tag/v0.7.0","published_at":"2026-12-01T10:00:00Z","assets":[]}"""
        assertEquals(published, UpdateChecker.parseRelease(json, isDemo = false).publishedAt)
        assertNull(UpdateChecker.parseRelease("""{"tag_name":"v0.7.0","assets":[]}""", isDemo = false).publishedAt)
    }

    @Test
    fun appUpdates_isNowAPhoneNotification_offByDefault() {
        assertFalse(NotificationCategory.Updates.needsServer)
        assertFalse(NotificationCategory.Updates.defaultOn)
    }

    // ---- Widget ------------------------------------------------------------------------------

    private val now = Instant.parse("2026-12-03T12:00:00Z")
    private fun order(id: Long, stage: OrderStage, updated: Instant) = Order(
        localId = id, reference = "WDO-AAAA-000$id", designId = null, design = Design(), productName = "Order $id",
        stage = stage, submittedAt = updated, updatedAt = updated,
    )
    private fun piece(id: Long, remindersSince: Instant?) = RegisteredProduct(
        id = id, registrationCode = "WD-KC-AB${id}Z", serialNumber = "WDS-2026-KC-0000$id", productName = "Piece $id",
        category = ProductCategory.Keychain, modelNumber = "M", woodType = WoodType.Birch, manufacturingDate = null,
        registeredAt = Instant.EPOCH, personalisation = "", shelf = null, isFavourite = false,
        verificationSource = VerificationSource.DemoLocal, careReminderSince = remindersSince,
    )

    @Test
    fun widget_showsTheLatestOrderStillInProgress() {
        val content = WidgetContent.from(
            listOf(
                order(1, OrderStage.Engraving, now.minusSeconds(500)),
                order(2, OrderStage.ReadyForCollection, now.minusSeconds(100)),
                order(3, OrderStage.Collected, now),
            ),
            emptyList(), now,
        )
        content as WidgetContent.ActiveOrder
        assertEquals("Order 2", content.productName)
        assertEquals(Routes.order(2), content.route)
    }

    @Test
    fun widget_fallsBackToTheNextCareReminder_thenToNothing() {
        val soon = piece(1, now.minus(Duration.ofDays(25))) // a keychain: monthly care
        val later = piece(2, now.minus(Duration.ofDays(10)))
        val content = WidgetContent.from(listOf(order(3, OrderStage.Collected, now)), listOf(later, soon, piece(4, null)), now)
        content as WidgetContent.CareDue
        assertEquals("Piece 1", content.productName)
        assertEquals("Care due in 5 days", content.whenText)
        assertEquals(Routes.owned(1), content.route)
        assertEquals(WidgetContent.Nothing, WidgetContent.from(emptyList(), listOf(piece(4, null)), now))
    }

    @Test
    fun widget_dueWording() {
        val day = 86_400_000L
        val base = now.toEpochMilli()
        assertEquals("Care is due now", WidgetContent.dueText(base - day, now, ZoneOffset.UTC))
        assertEquals("Care due today", WidgetContent.dueText(base, now, ZoneOffset.UTC))
        assertEquals("Care due tomorrow", WidgetContent.dueText(base + day, now, ZoneOffset.UTC))
    }
}
