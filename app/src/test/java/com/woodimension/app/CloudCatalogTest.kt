package com.woodimension.app

import com.woodimension.app.data.cloud.CloudProductMapper
import com.woodimension.app.data.model.ProductAvailability
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.repository.CloudCatalogRepository
import com.woodimension.app.data.repository.LocalCatalogRepository
import com.woodimension.app.data.repository.ProductSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CloudCatalogTest {
    @get:Rule val folder = TemporaryFolder()

    private val published = mapOf(
        "status" to "published", "name" to "Walnut Coaster", "categoryId" to "coaster", "summary" to "A solid coaster.",
        "description" to "Cut from one piece.", "priceFromCents" to 450L, "priceToCents" to 600L, "woods" to listOf("birch", "oak"),
        "dimensions" to "9 x 9 cm", "customisations" to listOf("Name", "Pattern"), "availability" to "limited_edition",
    )

    @Test
    fun mapsAPublishedProductToTheAppsModel() {
        val p = CloudProductMapper.product("p1", published)!!
        assertEquals(ProductCategory.Coaster, p.category)
        assertEquals("Walnut Coaster", p.name)
        assertEquals("A solid coaster.", p.tagline)
        assertEquals(listOf("Name", "Pattern"), p.personalisationOptions)
        assertEquals(listOf(WoodType.Birch), p.woods) // "oak" isn't a wood the app makes yet
        assertEquals("9 x 9 cm", p.dimensions)
        assertEquals(ProductAvailability.LimitedEdition, p.availability)
        // The product's own price, not the category's range; the category's "each" suffix is kept.
        assertEquals("€4.50 – €6 each", p.priceLabel)
        assertEquals("From €4.50 each", p.startingPriceLabel)
    }

    @Test
    fun skipsProductsItCantUnderstandOrThatArentPublished() {
        assertNull(CloudProductMapper.product("p", published + ("status" to "draft")))
        assertNull(CloudProductMapper.product("p", published + ("categoryId" to "spaceship")))
        assertNull(CloudProductMapper.product("p", published + ("name" to "  ")))
        assertNull(CloudProductMapper.product("p", published - "priceFromCents"))
        assertNull(CloudProductMapper.product("p", published + ("priceFromCents" to 900L)))
        assertNotNull(CloudProductMapper.product("p", published))
    }

    @Test
    fun aSinglePriceAndMissingOptionalFieldsAreFine() {
        val p = CloudProductMapper.product("p", mapOf("status" to "published", "name" to "Tag", "categoryId" to "keychain", "priceFromCents" to 300L, "priceToCents" to 300L))!!
        assertEquals("€3", p.priceLabel)
        assertEquals(null, p.dimensions)
        assertEquals(listOf(WoodType.Birch), p.woods)
        assertEquals(ProductAvailability.MadeToOrder, p.availability)
    }

    private fun repo(source: ProductSource) = CloudCatalogRepository(LocalCatalogRepository(), source, folder.root.resolve("catalog-cache.json"))

    @Test
    fun showsTheBuiltInSamplesUntilSomethingIsPublished() = runBlocking {
        val r = repo { emptyList() }
        assertEquals(LocalCatalogRepository().products(), r.products())
        r.refresh()
        assertEquals("nothing published: still the samples", LocalCatalogRepository().products(), r.products())
    }

    @Test
    fun publishedProductsReplaceTheSamplesAndAreKeptForNextTime() = runBlocking {
        val r = repo { listOf("p1" to published) }
        assertEquals(LocalCatalogRepository().products(), r.products()) // before the first refresh
        assertEquals(listOf("Walnut Coaster"), r.loadProducts().map { it.name })
        assertEquals("p1", r.product("p1")?.id)
        assertTrue(r.featuredProducts().isNotEmpty())
        // A new run of the app (a new repository, no network) starts from the saved copy.
        val offline = repo { throw java.io.IOException("offline") }
        assertEquals(listOf("Walnut Coaster"), offline.products().map { it.name })
        offline.refresh()
        assertEquals("an offline refresh keeps the saved copy", listOf("Walnut Coaster"), offline.products().map { it.name })
    }

    @Test
    fun unpublishingEverythingGoesBackToTheSamples() = runBlocking {
        var rows = listOf("p1" to published)
        val r = repo { rows }
        r.refresh()
        assertEquals(1, r.products().size)
        rows = emptyList()
        r.refresh()
        assertEquals(LocalCatalogRepository().products(), r.products())
    }

    @Test
    fun aBrokenSavedCopyIsIgnored() = runBlocking {
        folder.root.resolve("catalog-cache.json").writeText("{ not json")
        assertEquals(LocalCatalogRepository().products(), repo { throw java.io.IOException() }.products())
    }
}
