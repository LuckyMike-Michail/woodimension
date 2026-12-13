package com.woodimension.app

import com.woodimension.app.data.model.Announcement
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.VerificationSource
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.model.HomeNotice
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.watch.WatchSnapshotBuilder
import com.woodimension.shared.watch.WatchOrderGroup
import com.woodimension.shared.watch.WatchSnapshotCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class WatchSnapshotBuilderTest {
    private val now = Instant.parse("2026-12-04T10:00:00Z")

    private object TestData {
        fun order(reference: String, stage: OrderStage, issue: OrderIssue? = null, updatedAt: Instant) = Order(
            reference = reference, designId = null, design = Design(), productName = "Order $reference",
            stage = stage, issue = issue, submittedAt = updatedAt, updatedAt = updatedAt,
        )
        fun product(registrationCode: String, serialNumber: String) = RegisteredProduct(
            id = 1, registrationCode = registrationCode, serialNumber = serialNumber, productName = "Bookmark",
            category = ProductCategory.Bookmark, modelNumber = "M", woodType = WoodType.Birch, manufacturingDate = null,
            registeredAt = Instant.EPOCH, personalisation = "", shelf = null, isFavourite = false,
            verificationSource = VerificationSource.DemoLocal,
        )
    }

    @Test
    fun ordersGoOverWithTheirStageAndOnlyReadyOnesCarryAPickupCode() {
        val ready = TestData.order(reference = "WDO-READ-0001", stage = OrderStage.ReadyForCollection, updatedAt = now)
        val engraving = TestData.order(reference = "WDO-ENGR-0002", stage = OrderStage.Engraving, updatedAt = now.minusSeconds(60))
        val cancelled = TestData.order(reference = "WDO-CANC-0003", stage = OrderStage.UnderReview, issue = OrderIssue.Cancelled, updatedAt = now.plusSeconds(60))
        val s = WatchSnapshotBuilder.build(listOf(cancelled, engraving, ready), emptyList(), emptyList(), emptyList(), demo = false, now = now)
        assertEquals(listOf("WDO-READ-0001", "WDO-ENGR-0002", "WDO-CANC-0003"), s.orders.map { it.reference })
        assertEquals("WDO-READ-0001", s.orders[0].pickupCode)
        assertEquals(WatchOrderGroup.Ready, s.orders[0].group)
        assertNull(s.orders[1].pickupCode)
        assertEquals(5, s.orders[1].step)
        assertEquals(9, s.orders[1].steps)
        assertEquals(WatchOrderGroup.Closed, s.orders[2].group)
        assertEquals(OrderIssue.Cancelled.label, s.orders[2].status)
    }

    @Test
    fun piecesNeverCarryTheirPrivateCode() {
        val piece = TestData.product(registrationCode = "WD-BK-SECRET", serialNumber = "WDS-2026-BK-00009")
        val s = WatchSnapshotBuilder.build(emptyList(), listOf(piece), emptyList(), emptyList(), demo = true, now = now)
        assertEquals("WDS-2026-BK-00009", s.pieces.single().serial)
        val wire = String(WatchSnapshotCodec.encode(s))
        assertFalse(wire.contains("WD-BK-SECRET"))
        assertTrue(s.demo)
    }

    @Test
    fun newsAndNoticesBecomeShortLines() {
        val news = listOf(Announcement("a", "Plain", "Tag", "Sum", "Body"), Announcement("b", "Featured", "Tag", "Sum", "Body", featured = true))
        val notices = listOf(HomeNotice.UpdateAvailable("0.9.0", "", required = false), HomeNotice.Maintenance("Paused for a moment"))
        val s = WatchSnapshotBuilder.build(emptyList(), emptyList(), news, notices, demo = false, now = now)
        assertEquals("Featured", s.news.first().title)
        assertEquals(listOf("Woodimension 0.9.0 is out. Update it on your phone.", "Paused for a moment"), s.updates)
        assertEquals(now.toEpochMilli(), s.sentAt)
    }

    @Test
    fun thePhonesAppearanceGoesAlongForMatchMyPhone() {
        val prefs = com.woodimension.app.data.model.UserPreferences(
            colorTheme = com.woodimension.app.data.model.ColorTheme.Wallpaper, textScale = com.woodimension.app.data.model.TextScale.Large,
            boldText = true, reducedMotion = true, hapticsEnabled = false,
        )
        val a = WatchSnapshotBuilder.appearance(prefs, systemDark = true)
        assertEquals("WatchFace", a.theme)
        assertEquals(1.15f, a.textScale)
        assertTrue(a.bold && a.reduceMotion && !a.haptics)
        assertEquals("Ocean", WatchSnapshotBuilder.appearance(prefs.copy(colorTheme = com.woodimension.app.data.model.ColorTheme.Ocean), false).theme)
    }

    @Test
    fun theWatchGetsThePhonesDarkMode() {
        val system = com.woodimension.app.data.model.UserPreferences(themeMode = com.woodimension.app.data.model.ThemeMode.System)
        assertEquals(true, WatchSnapshotBuilder.appearance(system, systemDark = true).dark)
        assertEquals(false, WatchSnapshotBuilder.appearance(system, systemDark = false).dark)
        val light = system.copy(themeMode = com.woodimension.app.data.model.ThemeMode.Light)
        assertEquals(false, WatchSnapshotBuilder.appearance(light, systemDark = true).dark)
        val dark = system.copy(themeMode = com.woodimension.app.data.model.ThemeMode.Dark)
        assertEquals(true, WatchSnapshotBuilder.appearance(dark, systemDark = false).dark)
    }
}
