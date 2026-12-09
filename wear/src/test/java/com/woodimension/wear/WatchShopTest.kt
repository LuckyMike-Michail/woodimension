package com.woodimension.wear

import com.woodimension.shared.watch.WatchProduct
import com.woodimension.shared.watch.WatchProductGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchShopTest {
    private val tag = WatchProduct("tag", "Rounded tag", "keychain", startingPrice = 5, woods = listOf("Birch"), featured = true)
    private val coaster = WatchProduct("co", "Coaster", "coaster", startingPrice = 4, woods = listOf("Birch", "Spruce"))
    private val art = WatchProduct("wa", "Wall art", "wall_art", startingPrice = 15, woods = listOf("Spruce"), group = WatchProductGroup.ComingSoon)
    private val all = listOf(art, coaster, tag)

    @Test fun `no filter shows everything, featured first and coming soon last`() {
        assertEquals(listOf(tag, coaster, art), WatchShopFilter().apply(all))
    }

    @Test fun `one of each kind, all kinds together`() {
        val f = WatchShopFilter(categories = setOf("keychain", "coaster"), woods = setOf("Spruce"))
        assertEquals(listOf(coaster), f.apply(all))
        assertEquals(3, f.activeCount)
    }

    @Test fun `price bands use the starting price`() {
        assertEquals(listOf(coaster), WatchShopFilter(prices = setOf(WatchPriceBand.Under5)).apply(all))
        assertEquals(listOf(art), WatchShopFilter(prices = setOf(WatchPriceBand.From11To20)).apply(all))
    }

    @Test fun `removing a chip takes away only that choice`() {
        val f = WatchShopFilter(categories = setOf("keychain"), availability = setOf(WatchProductGroup.ComingSoon), sort = WatchShopSort.Name)
        val chip = f.chips().first { it.label == "Keychain" }
        val after = chip.remove(f)
        assertTrue(after.categories.isEmpty())
        assertEquals(setOf(WatchProductGroup.ComingSoon), after.availability)
        assertEquals(WatchShopSort.Name, f.cleared().sort)
        assertEquals(0, f.cleared().activeCount)
    }

    @Test fun `home's desk decor shortcut covers the desk pieces`() {
        assertTrue("phone_stand" in DeskDecorIds && "gaming_decor" in DeskDecorIds)
        assertEquals("Desk organiser", categoryName("desk_organiser"))
    }

    @Test fun `banner times go round in order`() {
        assertEquals(BannerTime.Sunrise, BannerTime.Live.next())
        assertEquals(BannerTime.Live, BannerTime.Night.next())
    }
}
