package com.woodimension.shared

import com.woodimension.shared.watch.WatchBadge
import com.woodimension.shared.watch.WatchDesign
import com.woodimension.shared.watch.WatchProduct
import com.woodimension.shared.watch.WatchProductGroup
import com.woodimension.shared.watch.WatchSnapshot
import com.woodimension.shared.watch.WatchSnapshotCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchSnapshotShopTest {
    @Test fun `products, designs and badges travel to the watch`() {
        val s = WatchSnapshot(
            sentAt = 1L,
            products = listOf(
                WatchProduct("p1", "Rounded tag", "keychain", "A classic", "€5 – €13", 5, listOf("Birch", "Spruce"), "Birch (spruce coming soon)",
                    "Made to order", WatchProductGroup.AvailableNow, featured = true, dimensions = "60 × 38 × 3 mm"),
            ),
            designs = listOf(WatchDesign("My keychain", "keychain", 7L, complete = true, design = """{"product":"keychain"}""")),
            badges = listOf(WatchBadge("First Creation", "Register your first product.", "Cookie", "Terracotta", 9L)),
            badgeTotal = 12,
        )
        val back = WatchSnapshotCodec.decode(WatchSnapshotCodec.encode(s))!!
        assertEquals(s.products, back.products)
        assertEquals(s.designs, back.designs)
        assertEquals(s.badges, back.badges)
        assertEquals(12, back.badgeTotal)
    }

    @Test fun `a copy from an older phone has an empty shop`() {
        val back = WatchSnapshotCodec.decode("""{"v":1,"sentAt":1}""".toByteArray())!!
        assertTrue(back.products.isEmpty())
        assertTrue(back.designs.isEmpty())
        assertEquals(0, back.badgeTotal)
    }

    @Test fun `a design too big for the copy is sent without its preview`() {
        val big = WatchDesign("Big", "coaster", design = "x".repeat(WatchSnapshot.MAX_DESIGN + 1))
        val back = WatchSnapshotCodec.decode(WatchSnapshotCodec.encode(WatchSnapshot(1L, designs = listOf(big))))!!
        assertNull(back.designs.single().design)
    }

    @Test fun `an unknown availability group falls back to available now`() {
        val json = """{"v":1,"sentAt":1,"products":[{"id":"a","name":"A","group":"Later"}]}"""
        assertEquals(WatchProductGroup.AvailableNow, WatchSnapshotCodec.decode(json.toByteArray())!!.products.single().group)
    }
}
