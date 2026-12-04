package com.woodimension.app

import com.woodimension.app.data.cloud.CloudCommunityMapper
import com.woodimension.app.data.model.ProductCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CloudCommunityMapperTest {
    private val now = Instant.parse("2026-12-01T12:00:00Z")
    private val toInstant: (Any?) -> Instant? = { (it as? Long)?.let(Instant::ofEpochMilli) }
    private val later = now.plusSeconds(86_400).toEpochMilli()
    private val earlier = now.minusSeconds(86_400).toEpochMilli()

    private fun news(vararg over: Pair<String, Any?>) =
        mapOf<String, Any?>("status" to "published", "title" to "New range", "tag" to "Update", "summary" to "Hello", "body" to "Long text").plus(over)

    @Test fun aPublishedPostBecomesAnAnnouncement() {
        val a = CloudCommunityMapper.announcement("n1", news("featured" to true))!!
        assertEquals("cloud-n1", a.id); assertEquals("New range", a.title); assertTrue(a.featured)
    }
    @Test fun draftsAndEmptyPostsAreSkipped() {
        assertNull(CloudCommunityMapper.announcement("n", news("status" to "draft")))
        assertNull(CloudCommunityMapper.announcement("n", news("title" to " ")))
        assertNull(CloudCommunityMapper.announcement("n", news("body" to "")))
    }
    @Test fun aMissingSummaryFallsBackToTheFirstLineOfThePost() {
        assertEquals("First line", CloudCommunityMapper.announcement("n", news("summary" to "", "body" to "First line\nSecond"))!!.summary)
    }

    private fun poll(vararg over: Pair<String, Any?>) = mapOf<String, Any?>(
        "title" to "Next wood?", "topic" to "Material", "closesAt" to later, "resultsPublished" to false,
        "options" to listOf(mapOf("id" to "oak", "label" to "Oak", "votes" to 4L), mapOf("id" to "walnut", "label" to "Walnut", "votes" to 1L)),
    ).plus(over)

    @Test fun openPollsHideCountsUntilStaffPublishThem() {
        val p = CloudCommunityMapper.poll("p1", poll(), null, now, toInstant)!!
        assertTrue(p.isOpen(now)); assertNull(p.totalVotes); assertNull(p.options[0].votes)
    }
    @Test fun publishedResultsShowCountsAndMyVote() {
        val p = CloudCommunityMapper.poll("p1", poll("resultsPublished" to true), "oak", now, toInstant)!!
        assertEquals(5, p.totalVotes); assertEquals("oak", p.myVote)
    }
    @Test fun aClosedPollWithoutResultsIsLeftOut() {
        assertNull(CloudCommunityMapper.poll("p", poll("closesAt" to earlier), null, now, toInstant))
        assertNotNull(CloudCommunityMapper.poll("p", poll("closesAt" to earlier, "resultsPublished" to true), null, now, toInstant))
    }
    @Test fun brokenPollsAreSkippedAndUnknownVotesIgnored() {
        assertNull(CloudCommunityMapper.poll("p", poll("options" to listOf(mapOf("id" to "a", "label" to "A"))), null, now, toInstant))
        assertNull(CloudCommunityMapper.poll("p", poll("title" to ""), null, now, toInstant))
        assertNull(CloudCommunityMapper.poll("p", poll(), "ghost", now, toInstant)!!.myVote)
    }

    @Test fun aClaimedCodeBecomesACertificate() {
        val c = CloudCommunityMapper.certificate("WD-BK-ABCD", mapOf("categoryId" to "bookmark", "productName" to "Oak bookmark", "woodId" to "birch", "madeOn" to "2026-11-30"))!!
        assertEquals(ProductCategory.Bookmark, c.category); assertEquals("Oak bookmark", c.productName); assertEquals("2026-11-30", c.manufacturingDate.toString())
    }
    @Test fun aCodeWithoutAProductNameUsesTheProductType() {
        assertEquals("Bookmark", CloudCommunityMapper.certificate("WD-BK-ABCD", mapOf("categoryId" to "bookmark"))!!.productName)
        assertNull(CloudCommunityMapper.certificate("WD-BK-ABCD", mapOf("categoryId" to "sofa")))
    }

    private fun flags(vararg pairs: Pair<String, Map<String, Any?>>) = mapOf(*pairs)

    @Test fun everythingIsOffWhenNothingWasPublished() {
        val s = CloudCommunityMapper.settings(emptyMap(), null)
        assertEquals(false, s.maintenance); assertEquals(false, s.noticeOn); assertEquals(0, s.minVersionCode); assertNull(s.latestVersionName)
        assertTrue(com.woodimension.app.data.model.RemoteSettingsRules.notices(s, 16).isEmpty())
    }
    @Test fun switchesAreReadAndTextIsBounded() {
        val s = CloudCommunityMapper.settings(flags(
            "maintenanceMode" to mapOf("enabled" to true, "text" to "Back soon"),
            "notice" to mapOf("enabled" to true, "text" to "x".repeat(500)),
            "minVersion" to mapOf("enabled" to true, "value" to 17L),
        ), mapOf("versionName" to "0.4.0", "versionCode" to 17L, "notes" to "New things"))
        assertTrue(s.maintenance); assertEquals("Back soon", s.maintenanceText); assertEquals(300, s.noticeText.length)
        assertEquals(17, s.minVersionCode); assertEquals("0.4.0", s.latestVersionName); assertEquals(17, s.latestVersionCode)
    }
    @Test fun aMinimumVersionThatIsSwitchedOffCountsAsNone() {
        assertEquals(0, CloudCommunityMapper.settings(flags("minVersion" to mapOf("enabled" to false, "value" to 99L)), null).minVersionCode)
    }
    @Test fun noticesShowMaintenanceThenUpdateThenNotice() {
        val s = CloudCommunityMapper.settings(flags(
            "maintenanceMode" to mapOf("enabled" to true), "notice" to mapOf("enabled" to true, "text" to "Workshop closed Friday"),
        ), mapOf("versionName" to "0.4.0", "versionCode" to 17L, "notes" to "Notes"))
        val cards = com.woodimension.app.data.model.RemoteSettingsRules.notices(s, 16)
        assertEquals(listOf("maintenance", "update", "notice"), cards.map { it.key })
        assertTrue((cards[1] as com.woodimension.app.data.model.HomeNotice.UpdateAvailable).required.not())
    }
    @Test fun aNewerVersionIsNotMentionedToSomeoneAlreadyOnIt() {
        val s = CloudCommunityMapper.settings(emptyMap(), mapOf("versionName" to "0.4.0", "versionCode" to 17L))
        assertTrue(com.woodimension.app.data.model.RemoteSettingsRules.notices(s, 17).isEmpty())
        assertTrue(com.woodimension.app.data.model.RemoteSettingsRules.notices(s, 18).isEmpty())
    }
    @Test fun belowTheMinimumVersionTheUpdateIsRequired() {
        val s = CloudCommunityMapper.settings(flags("minVersion" to mapOf("enabled" to true, "value" to 16L)), mapOf("versionName" to "0.4.0", "versionCode" to 17L))
        val card = com.woodimension.app.data.model.RemoteSettingsRules.notices(s, 15).single() as com.woodimension.app.data.model.HomeNotice.UpdateAvailable
        assertTrue(card.required)
    }
    @Test fun aPublishedLabsProjectBecomesOneAndBadOnesAreSkipped() {
        val ok = mapOf("published" to true, "title" to "Walnut", "status" to "Testing", "summary" to "S", "details" to "D")
        val p = CloudCommunityMapper.labsProject("p1", ok)!!
        assertEquals("cloud-p1", p.id); assertEquals(com.woodimension.app.data.model.LabsStatus.Testing, p.status)
        assertNull(CloudCommunityMapper.labsProject("p", ok + ("published" to false)))
        assertNull(CloudCommunityMapper.labsProject("p", ok + ("status" to "Done")))
        assertNull(CloudCommunityMapper.labsProject("p", ok + ("title" to " ")))
    }

    @Test
    fun certificate_carriesThePublicSerial_andIgnoresAnythingElse() {
        val base = mapOf("categoryId" to "bookmark")
        assertEquals("WDS-2026-BK-00042", CloudCommunityMapper.certificate("WD-BK-ABCD", base + ("serial" to "WDS-2026-BK-00042"))!!.serialNumber)
        assertEquals("", CloudCommunityMapper.certificate("WD-BK-ABCD", base)!!.serialNumber)
        // A private code is never taken as a serial.
        assertEquals("", CloudCommunityMapper.certificate("WD-BK-ABCD", base + ("serial" to "WD-BK-ABCD"))!!.serialNumber)
    }
}
