package com.woodimension.app

import com.woodimension.app.data.content.SampleCatalog
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignReference
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.ProductImageSource
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.repository.DesignRepository
import com.woodimension.app.data.repository.UnavailableDesignSubmissionService
import com.woodimension.app.data.repository.DesignSubmissionResult
import com.woodimension.app.ui.AppViewModel
import com.woodimension.app.ui.studio.DesignImageExporter
import com.woodimension.app.ui.studio.DesignSpecExporter
import com.woodimension.app.ui.studio.summaryRows
import com.woodimension.app.ui.studio.textPositionLabel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DesignAndCatalogueTest {

    @Test
    fun designReferences_haveTheReadableFormatAndVary() {
        val random = Random(7)
        val references = List(200) { DesignReference.generate(random) }
        references.forEach { assertTrue(it, DesignReference.isValid(it)) }
        assertTrue(references.toSet().size > 195)
        assertFalse(DesignReference.isValid("WDD-0000-OOOO")) // no 0/O
        assertFalse(DesignReference.isValid(""))
    }

    @Test
    fun copyName_addsSuffixWithinTheLimit() {
        assertEquals("Birthday tag (copy)", DesignRepository.copyName("Birthday tag"))
        val long = DesignRepository.copyName("x".repeat(60))
        assertTrue(long.length <= Design.MAX_NAME_LENGTH)
        assertTrue(long.endsWith(" (copy)"))
    }

    @Test
    fun summary_coversEveryCustomisation() {
        val design = Design(text = "Aoife", textOffsetX = -0.1f, textOffsetY = 0f)
        val labels = design.summaryRows().map { it.first }
        listOf("Product", "Material", "Dimensions", "Text", "Font", "Pattern", "Text size", "Engraving depth", "Text position")
            .forEach { assertTrue(it, it in labels) }
        assertEquals("Moved left", design.textPositionLabel())
        assertEquals("Centred", Design().textPositionLabel())
    }

    @Test
    fun exports_sayTheyAreNotOrders() {
        val design = Design(text = "Hi", reference = "WDD-ABCD-EFGH")
        assertTrue(DesignSpecExporter.toSummary(design).contains("Not an order"))
        assertTrue(DesignImageExporter.caption(design).any { it.contains("not an order") })
        assertTrue(DesignImageExporter.caption(design).any { it.contains("WDD-ABCD-EFGH") })
        assertEquals("woodimension-WDD-ABCD-EFGH.png", DesignImageExporter.fileName(design))
    }

    @Test
    fun submission_isUnavailableAndNeverPretendsToSend() = runBlocking {
        val service = UnavailableDesignSubmissionService()
        assertFalse(service.isAvailable)
        assertEquals(DesignSubmissionResult.Unavailable, service.submit(Design(text = "Hi")))
    }

    @Test
    fun catalogue_neverInventsPhotosOrDimensions() {
        SampleCatalog.products.forEach { product ->
            // Until real photos and measurements are added, placeholders must be labelled as such.
            if (product.image == ProductImageSource.None) assertFalse(product.image.isPhotograph)
            if (product.dimensions == null) assertEquals("Not published yet", product.dimensionsLabel)
            assertTrue(product.startingPriceLabel.startsWith("From €"))
        }
    }

    @Test
    fun materialsLabel_separatesAvailableAndUpcomingWoods() {
        val product = CatalogProduct(
            id = "x", category = ProductCategory.Keychain, name = "X", tagline = "", description = "",
            personalisationOptions = emptyList(), woods = listOf(WoodType.Birch, WoodType.Spruce),
        )
        assertEquals("Birch (spruce coming soon)", product.materialsLabel)
    }

    @Test
    fun introduction_showsOnlyOnFreshInstalls() {
        assertTrue(AppViewModel.shouldShowIntroduction(completed = null, isFreshInstall = true))
        assertFalse(AppViewModel.shouldShowIntroduction(completed = null, isFreshInstall = false))
        assertFalse(AppViewModel.shouldShowIntroduction(completed = true, isFreshInstall = true))
    }
}
