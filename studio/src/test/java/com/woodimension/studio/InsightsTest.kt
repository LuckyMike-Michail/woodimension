package com.woodimension.studio

import com.woodimension.studio.data.OrdersRepository
import com.woodimension.studio.data.StudioOrder
import com.woodimension.studio.data.StudioTrends
import com.woodimension.studio.data.TrendPeriod
import com.woodimension.studio.ui.daysText
import com.woodimension.studio.ui.monthLabel
import com.woodimension.studio.ui.weekLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class InsightsTest {
    @Test fun readsTheServersTrendsDocument() {
        val t = StudioTrends.fromMap(
            mapOf(
                "weeks" to listOf(mapOf("start" to "2026-11-30", "requests" to 4L, "finished" to 2L), "junk"),
                "months" to listOf(mapOf("start" to "2026-12", "requests" to 4L, "finished" to 2L)),
                "daysToFinish" to mapOf("count" to 3L, "average" to 5.5, "median" to 3L),
                "outcomes" to mapOf("finished" to 3L, "declined" to 1L, "cancelled" to 1L, "open" to 1L),
                "topProducts" to listOf(mapOf("productId" to "p1", "name" to "Oak coaster", "count" to 2L)),
            ),
            atMillis = 42L,
        )
        assertEquals(listOf(TrendPeriod("2026-11-30", 4, 2)), t.weeks)
        assertEquals(5.5, t.averageDays!!, 0.0)
        assertEquals(3.0, t.medianDays!!, 0.0)
        assertEquals(3, t.finished)
        assertEquals("Oak coaster", t.topProducts.single().name)
    }

    @Test fun anEmptyOrOddDocumentNeverCrashes() {
        val t = StudioTrends.fromMap(mapOf("weeks" to "nope", "daysToFinish" to mapOf("average" to null)), null)
        assertEquals(emptyList<TrendPeriod>(), t.weeks)
        assertNull(t.averageDays)
        assertEquals(0, t.open)
    }

    @Test fun labelsReadNaturally() {
        assertEquals("30 Nov", weekLabel("2026-11-30"))
        assertEquals("Dec 2026", monthLabel("2026-12"))
        assertEquals("–", daysText(null))
        assertEquals("Under a day", daysText(0.0))
        assertEquals("1 day", daysText(1.0))
        assertEquals("3 days", daysText(3.0))
        assertEquals("5.5 days", daysText(5.5))
    }

    private fun order(ref: String, updated: Long?) = StudioOrder.fromMap(ref, mapOf("reference" to ref, "status" to "submitted", "updatedAt" to updated)) { (it as? Long)?.let(Instant::ofEpochMilli) }

    @Test fun pagedAndWaitingOrdersMergeOnceNewestFirst() {
        val merged = OrdersRepository.mergeNewestFirst(listOf(order("B", 200), order("A", 300)), listOf(order("A", 300), order("C", 100), order("D", null)))
        assertEquals(listOf("A", "B", "C", "D"), merged.map { it.reference })
    }

    @Test fun waitingStatusesAreTheNeedsAttentionOnes() {
        assertEquals(listOf("submitted", "under_review", "awaiting_customer"), OrdersRepository.WAITING_STATUSES)
    }
}
