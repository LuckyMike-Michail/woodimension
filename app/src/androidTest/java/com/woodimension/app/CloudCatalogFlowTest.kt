package com.woodimension.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.woodimension.app.data.cloud.CloudBootstrap
import com.woodimension.app.data.model.ProductAvailability
import com.woodimension.app.data.repository.CloudCatalogRepository
import com.woodimension.app.data.repository.LocalCatalogRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The catalogue sync against the local emulators (backend/scripts/seed-emulator.mjs seeds one published product and
 * one draft): a signed-out reader sees the published one with its own price, never the draft, and keeps it offline.
 */
@RunWith(AndroidJUnit4::class)
class CloudCatalogFlowTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun publishedProductsReplaceTheSamplesAndTheDraftNeverShows() = runBlocking {
        val source = CloudBootstrap.productSource(context)
        assertNotNull("the debug build has a backend", source)
        val cache = File(context.cacheDir, "catalog-flow-test.json").also { it.delete() }
        val repo = CloudCatalogRepository(LocalCatalogRepository(), source!!, cache)
        val products = repo.loadProducts()
        assertEquals(listOf("Seed Walnut Coaster"), products.map { it.name })
        val coaster = products.single()
        assertEquals("€4.50 – €6 each", coaster.priceLabel)
        assertEquals("From €4.50 each", coaster.startingPriceLabel)
        assertEquals(ProductAvailability.LimitedEdition, coaster.availability)
        assertEquals("9 x 9 cm", coaster.dimensions)
        assertTrue(products.none { it.name.contains("Draft") })

        // A new run without the network still has it, from the saved copy.
        val offline = CloudCatalogRepository(LocalCatalogRepository(), { throw java.io.IOException("offline") }, cache)
        assertEquals(listOf("Seed Walnut Coaster"), offline.products().map { it.name })
        cache.delete()
        Unit
    }
}
