package com.woodimension.app

import com.woodimension.app.data.content.SampleCatalog
import com.woodimension.app.data.model.HomeWidget
import com.woodimension.app.data.model.PriceBand
import com.woodimension.app.data.model.ProductAvailability
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.SeasonAction
import com.woodimension.app.data.model.Seasons
import com.woodimension.app.data.model.ShopAvailability
import com.woodimension.app.data.model.ShopFilter
import com.woodimension.app.data.model.ShopSort
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.model.startingPriceEuro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The redesigned Home (widgets, seasons) and the Shop's filter. */
class HomeAndShopTest {
    private val products = SampleCatalog.products

    @Test
    fun noFilterShowsEveryProduct_includingOnesOnTheirWay() {
        assertEquals(products.size, ShopFilter().apply(products) { false }.size)
    }

    @Test
    fun filtersByTypePriceWoodAndAvailability() {
        val keychains = ShopFilter(categories = setOf(ProductCategory.Keychain)).apply(products) { false }
        assertTrue(keychains.isNotEmpty() && keychains.all { it.category == ProductCategory.Keychain })

        val cheap = ShopFilter(prices = setOf(PriceBand.Under5)).apply(products) { false }
        assertTrue(cheap.all { it.startingPriceEuro < 5 })

        val spruce = ShopFilter(woods = setOf(WoodType.Spruce)).apply(products) { false }
        assertTrue(spruce.all { WoodType.Spruce in it.woods })

        val now = ShopFilter(availability = setOf(ShopAvailability.AvailableNow)).apply(products) { false }
        assertTrue(now.none { it.availability == ProductAvailability.ComingSoon || it.availability == ProductAvailability.SoldOut })

        // Two choices of one kind: either matches. Across kinds: both must.
        val two = ShopFilter(categories = setOf(ProductCategory.Keychain, ProductCategory.Coaster)).apply(products) { false }
        assertEquals(products.count { it.category == ProductCategory.Keychain || it.category == ProductCategory.Coaster }, two.size)
        assertEquals(3, ShopFilter(categories = setOf(ProductCategory.Keychain), prices = setOf(PriceBand.Under5), studioOnly = true).activeCount)
    }

    @Test
    fun sortsByPrice() {
        val low = ShopFilter(sort = ShopSort.PriceLow).apply(products) { false }.map { it.startingPriceEuro }
        assertEquals(low.sorted(), low)
        val high = ShopFilter(sort = ShopSort.PriceHigh).apply(products) { false }.map { it.startingPriceEuro }
        assertEquals(high.sortedDescending(), high)
    }

    @Test
    fun homeLayoutIsSavedInOrder_andNothingSavedMeansTheStandardHome() {
        assertEquals(HomeWidget.defaults, HomeWidget.parse(null))
        val mine = listOf(HomeWidget.Featured, HomeWidget.Seasonal)
        assertEquals(mine, HomeWidget.parse(HomeWidget.encode(mine)))
        // Everything removed stays empty; unknown ids (from a newer version) are skipped.
        assertEquals(emptyList<HomeWidget>(), HomeWidget.parse(""))
        assertEquals(listOf(HomeWidget.News), HomeWidget.parse("news,somethingNew,news"))
    }

    @Test
    fun theBannerChangesWithTheSeasons() {
        fun on(month: Int, day: Int) = Seasons.forDate(LocalDate.of(2026, month, day))
        assertEquals("Christmas gifts", on(12, 7).eyebrow)
        assertEquals("Christmas gifts", on(11, 1).eyebrow)
        assertEquals("Happy Christmas", on(12, 25).eyebrow)
        assertEquals("New year", on(1, 10).eyebrow)
        assertEquals("Valentine's Day", on(2, 14).eyebrow)
        assertEquals("Back to school", on(9, 1).eyebrow)
        assertEquals("Autumn", on(10, 31).eyebrow)
        assertTrue(on(12, 7).action is SeasonAction.Shop)
        assertEquals(SeasonAction.Design(ProductCategory.Coaster), on(7, 1).action)
    }

    @Test
    fun theChristmasSceneFollowsTheTimeOfDay() {
        val sky: (Float) -> com.woodimension.app.ui.home.SkyState = { com.woodimension.app.ui.home.skyAt(it) }
        // Sunrise at 7: the sun is in the picture, coming up.
        assertTrue(sky(7f).sunY != null)
        // Late morning: bright, no sun, no smoke, windows off, dark words.
        val day = sky(10.5f)
        assertEquals(null, day.sunY)
        assertEquals(0f, day.smoke, 0.001f)
        assertEquals(0f, day.windows, 0.001f)
        assertTrue(day.darkText)
        // Sunset between 4 and 5: the sun is going down.
        assertTrue(sky(16.5f).sunY != null)
        // From 6 in the evening: darkest night, stars, smoke and lit windows, white words.
        val night = sky(18f)
        assertEquals(1f, night.stars, 0.001f)
        assertEquals(1f, night.windows, 0.001f)
        assertEquals(1f, night.smoke, 0.001f)
        assertTrue(!night.darkText)
        assertEquals("16:45", com.woodimension.app.ui.home.clockText(16.75f))
    }
}
