package com.woodimension.app

import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.Achievements
import com.woodimension.app.data.model.CareGuide
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.data.model.NotificationPreferences
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.ProductCollections
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.VerificationSource
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.notifications.NotificationPolicy
import com.woodimension.app.data.preferences.ShelfArrangement
import com.woodimension.app.data.remote.DemoPollService
import com.woodimension.app.data.model.Vote
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.repository.AchievementRules
import com.woodimension.app.ui.collection.PassportImageExporter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.time.Instant

class CollectionAndBadgesTest {

    private fun product(id: Long, category: ProductCategory, wood: WoodType = WoodType.Birch, personal: String = "", serial: String = "WDS-2026-XX-000$id") =
        RegisteredProduct(
            id = id, registrationCode = "WD-${category.codePrefix}-AB${id}Z", serialNumber = serial, productName = "Piece $id",
            category = category, modelNumber = "M", woodType = wood, manufacturingDate = null, registeredAt = Instant.EPOCH.plusSeconds(id),
            personalisation = personal, shelf = null, isFavourite = false, verificationSource = VerificationSource.DemoLocal,
        )

    @Test
    fun existingBadgeKeysNeverChange() {
        // Unlocked badges are stored by key; changing one would lose people's progress on update.
        val keys = AchievementId.entries.associate { it.name to it.key }
        assertEquals("first_creation", keys["FirstCreation"])
        assertEquals("creative_mind", keys["CreativeMind"])
        assertEquals("wood_explorer", keys["WoodExplorer"])
        assertEquals("designer", keys["Designer"])
        assertEquals("wood_guardian", keys["WoodGuardian"])
        assertEquals("curator", keys["Curator"])
        assertEquals(AchievementId.entries.size, Achievements.all.size)
        assertEquals(AchievementId.entries.size, AchievementId.entries.map { it.key }.toSet().size)
    }

    @Test
    fun ownershipBadgesFollowWhatYouOwn() {
        val birchOnly = listOf(product(1, ProductCategory.Keychain), product(2, ProductCategory.Bookmark))
        assertEquals(1, AchievementRules.distinctMaterials(birchOnly))
        assertEquals(2, AchievementRules.distinctMaterials(birchOnly + product(3, ProductCategory.Coaster, WoodType.Spruce)))
        assertFalse(AchievementRules.hasPersonalisedProduct(birchOnly))
        assertTrue(AchievementRules.hasPersonalisedProduct(birchOnly + product(4, ProductCategory.Coaster, personal = "AB")))
        // Registering the same kind twice doesn't count twice.
        assertEquals(1, AchievementRules.distinctMaterials(birchOnly + birchOnly))
    }

    @Test
    fun collectionsCompleteWithOneOfEach() {
        val everyday = listOf(product(1, ProductCategory.Keychain), product(2, ProductCategory.Bookmark))
        assertTrue(AchievementRules.hasCompleteCollection(everyday))
        assertFalse(AchievementRules.hasCompleteCollection(listOf(product(1, ProductCategory.Keychain), product(2, ProductCategory.Keychain))))
        val desk = ProductCollections.progress(listOf(product(1, ProductCategory.PhoneStand))).first { it.collection.id == "desk" }
        assertEquals(1, desk.ownedCount)
        assertEquals(3, desk.total)
        assertFalse(desk.isComplete)
    }

    @Test
    fun onlyRealCollectedOrdersCountForConceptToReality() {
        fun o(stage: OrderStage, sample: Boolean, issue: OrderIssue? = null) =
            Order(reference = "WDO-ABCD-EFGH", designId = null, design = Design(), productName = "", stage = stage, issue = issue, submittedAt = Instant.EPOCH, isSample = sample)
        assertFalse(AchievementRules.hasCompletedRealOrder(listOf(o(OrderStage.Collected, sample = true))))
        assertFalse(AchievementRules.hasCompletedRealOrder(listOf(o(OrderStage.ReadyForCollection, sample = false))))
        assertFalse(AchievementRules.hasCompletedRealOrder(listOf(o(OrderStage.Collected, sample = false, issue = OrderIssue.Cancelled))))
        assertTrue(AchievementRules.hasCompletedRealOrder(listOf(o(OrderStage.Collected, sample = false))))
    }

    @Test
    fun woodCareExpertNeedsEveryGuide() {
        val guides = listOf(CareGuide("a", "A", "", 1, listOf("x", "y")), CareGuide("b", "B", "", 1, listOf("z")))
        assertFalse(AchievementRules.allCareGuidesComplete(guides, setOf("a:0", "a:1")))
        assertTrue(AchievementRules.allCareGuidesComplete(guides, setOf("a:0", "a:1", "b:0")))
        assertFalse(AchievementRules.allCareGuidesComplete(emptyList(), emptySet()))
    }

    @Test
    fun earlyExplorerIsOnlyAwardedByWoodimension() {
        assertTrue(Achievements.byId(AchievementId.EarlyExplorer).awardedByWoodimension)
        assertEquals(1, Achievements.all.count { it.awardedByWoodimension })
    }

    @Test
    fun shelfKeepsPlacesAndAddsNewPiecesInFreeSpots() {
        val placed = ShelfArrangement.arrange(listOf(1L, 2L, 3L), mapOf(1L to 5, 2L to 5, 9L to 0))
        assertEquals(5, placed[1L]) // kept
        assertFalse(placed[2L] == 5) // clash resolved
        assertEquals(3, placed.values.toSet().size) // no two on one spot
        assertFalse(9L in placed) // removed products forgotten
    }

    @Test
    fun movingSwapsWithWhateverWasThere() {
        val moved = ShelfArrangement.move(mapOf(1L to 0, 2L to 1), productId = 1L, slot = 1)
        assertEquals(1, moved[1L])
        assertEquals(0, moved[2L])
        assertEquals(mapOf(1L to 0, 2L to 1), ShelfArrangement.decode(ShelfArrangement.encode(mapOf(1L to 0, 2L to 1))))
        assertTrue(ShelfArrangement.slotCount(0) >= 8)
        assertEquals(0, ShelfArrangement.slotCount(9) % ShelfArrangement.SlotsPerRow)
    }

    @Test
    fun notificationsRespectChoicesPermissionAndServer() {
        val prefs = NotificationPreferences()
        assertTrue(NotificationPolicy.shouldShow(NotificationCategory.Achievements, prefs, permissionGranted = true, appInForeground = false))
        assertFalse(NotificationPolicy.shouldShow(NotificationCategory.Achievements, prefs, permissionGranted = false, appInForeground = false))
        assertFalse(NotificationPolicy.shouldShow(NotificationCategory.Achievements, prefs, permissionGranted = true, appInForeground = true))
        assertFalse(NotificationPolicy.shouldShow(NotificationCategory.Achievements, prefs.copy(enabled = emptySet()), true, false))
        // Server-sent categories don't claim to work without the server.
        assertFalse(NotificationPolicy.shouldShow(NotificationCategory.Manufacturing, prefs, permissionGranted = true, appInForeground = false))
        // Nothing promotional is on by default.
        assertFalse(prefs.isOn(NotificationCategory.Polls))
        assertFalse(prefs.isOn(NotificationCategory.Updates))
        assertTrue(NotificationCategory.entries.filter { it.private }.all { it.needsServer })
    }

    @Test
    fun passportNeverIncludesTheRegistrationCode() {
        val p = product(7, ProductCategory.Bookmark, personal = "Keep reading", serial = "WDS-2026-BK-00142")
        val passport = p.passport
        val shareable = listOf(passport.passportId, passport.serialNumber, passport.productName, passport.edition, passport.personalisation, PassportImageExporter.fileName(p))
        shareable.forEach { assertFalse(it, it.contains(p.registrationCode)) }
        assertEquals("WDP-2026-BK-00142", passport.passportId)
        assertEquals("Everyday Essentials", passport.edition)
        assertFalse(passport.isVerified) // demo registrations are never "verified"
    }

    @Test
    fun samplePollsAllowOneVoteAndShowNoResults() = runBlocking {
        val service = DemoPollService(Files.createTempDirectory("polls").toFile())
        val polls = (service.polls() as RemoteResult.Success).value
        assertTrue(polls.isNotEmpty())
        assertTrue(polls.all { it.isSample && !it.resultsPublished && it.totalVotes == null })
        val poll = polls.first()
        val voted = service.vote(Vote(poll.id, poll.options.first().id))
        assertNotNull((voted as RemoteResult.Success).value.myVote)
        assertTrue(service.vote(Vote(poll.id, poll.options.last().id)) is RemoteResult.Rejected)
    }
}
