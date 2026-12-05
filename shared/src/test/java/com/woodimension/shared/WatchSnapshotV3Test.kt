package com.woodimension.shared

import com.woodimension.shared.watch.WatchAppearance
import com.woodimension.shared.watch.WatchEvent
import com.woodimension.shared.watch.WatchOrder
import com.woodimension.shared.watch.WatchOrderGroup
import com.woodimension.shared.watch.WatchSnapshot
import com.woodimension.shared.watch.WatchSnapshotCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchSnapshotV3Test {
    private val order = WatchOrder(
        reference = "WDO-AAAA-0001", name = "Keychain: Tag", status = "Laser engraving or cutting", step = 5, steps = 9,
        group = WatchOrderGroup.Active,
        timeline = listOf(WatchEvent("Design submitted", 1_000L), WatchEvent("Design approved", 2_000L, "Lovely design!")),
        design = """{"product":"keychain","shape":"tag","engraving":{"text":"SM"}}""",
    )

    @Test fun `history, design and motion travel to the watch`() {
        val s = WatchSnapshot(
            sentAt = 5L, orders = listOf(order),
            appearance = WatchAppearance(animationStrength = 9, motionStyle = "Magnet"),
        )
        val back = WatchSnapshotCodec.decode(WatchSnapshotCodec.encode(s))!!
        val o = back.orders.single()
        assertEquals(order.timeline, o.timeline)
        assertEquals(order.design, o.design)
        assertEquals(9, back.appearance!!.animationStrength)
        assertEquals("Magnet", back.appearance!!.motionStyle)
    }

    @Test fun `a copy from an older phone still reads, with no history or design`() {
        val old = """{"v":1,"sentAt":1,"orders":[{"ref":"WDO-AAAA-0002","name":"Coaster","status":"Approved","step":3,"steps":9,"group":"Active"}],
            "appearance":{"theme":"Forest"}}"""
        val back = WatchSnapshotCodec.decode(old.toByteArray())!!
        assertTrue(back.orders.single().timeline.isEmpty())
        assertNull(back.orders.single().design)
        assertEquals(5, back.appearance!!.animationStrength)
    }

    @Test fun `a long history keeps only the latest steps`() {
        val long = order.copy(timeline = (1..30).map { WatchEvent("Step $it", it.toLong()) })
        val back = WatchSnapshotCodec.decode(WatchSnapshotCodec.encode(WatchSnapshot(1L, listOf(long))))!!
        assertEquals(WatchSnapshot.MAX_EVENTS, back.orders.single().timeline.size)
        assertEquals("Step 30", back.orders.single().timeline.last().label)
    }
}
