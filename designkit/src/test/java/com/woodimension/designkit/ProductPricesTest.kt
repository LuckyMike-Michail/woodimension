package com.woodimension.designkit

import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.Pricing
import com.woodimension.app.data.model.ProductCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductPricesTest {
    @Test fun `every product in Creative Studio but keychains, bookmarks and coasters has a real price`() {
        val priced = Design.studioCategories - setOf(ProductCategory.Keychain, ProductCategory.Bookmark, ProductCategory.Coaster)
        for (category in priced) for (shape in DesignShape.forCategory(category)) {
            assertTrue("$shape", (Pricing.productCents(Design(category = category, shape = shape)) ?: 0) > 0)
        }
        assertNull(Pricing.productCents(Design(category = ProductCategory.Coaster, shape = DesignShape.Circle)))
    }

    @Test fun `prices, the photo extra, and the shop's ranges agree`() {
        assertEquals(1000, Pricing.productCents(Design(category = ProductCategory.NameStand, shape = DesignShape.Plaque)))
        assertEquals(700, Pricing.productCents(Design(category = ProductCategory.ChristmasOrnament, shape = DesignShape.Star, photo = "x.jpg")))
        for (category in Design.studioCategories) {
            val range = Pricing.productRangeCents(category) ?: continue
            // The Shop's "from" price and range (DesignCatalog) match pricing.json.
            assertEquals("$category", category.minPrice * 100 to category.maxPrice * 100, range)
        }
    }
}
