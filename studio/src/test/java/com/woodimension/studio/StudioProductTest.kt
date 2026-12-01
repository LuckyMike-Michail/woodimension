package com.woodimension.studio

import com.woodimension.shared.ProductAvailability
import com.woodimension.shared.ProductStatus
import com.woodimension.studio.data.StudioProduct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class StudioProductTest {
    private val doc = mapOf(
        "name" to "Personalised Keychain", "categoryId" to "keychain", "summary" to "Small.", "description" to "Birch.",
        "priceFromCents" to 300L, "priceToCents" to 800L, "woods" to listOf("birch", "spruce"), "dimensions" to "6 x 3 cm",
        "customisations" to listOf("Name", "Initials"), "manufacturingDays" to 7L, "availability" to "limited_edition",
        "editionSize" to 50L, "status" to "published", "photoUrl" to "https://example.test/p.jpg",
    )

    @Test
    fun readsAProductFromTheBackendShape() {
        val p = StudioProduct.fromMap("p1", doc) { Instant.EPOCH }!!
        assertEquals(ProductStatus.Published, p.status)
        assertEquals("Personalised Keychain", p.draft.name)
        assertEquals(listOf("birch", "spruce"), p.draft.woods)
        assertEquals(ProductAvailability.LimitedEdition, p.draft.availability)
        assertEquals(50, p.draft.editionSize)
        assertEquals(7, p.draft.manufacturingDays)
        assertEquals("https://example.test/p.jpg", p.photoUrl)
    }

    @Test
    fun aProductWithAnUnknownStatusIsSkippedNotGuessed() {
        assertNull(StudioProduct.fromMap("p2", doc + ("status" to "live")) { null })
    }

    @Test
    fun missingOptionalFieldsAreEmptyNotInvented() {
        val p = StudioProduct.fromMap("p3", mapOf("status" to "draft", "name" to "X")) { null }!!
        assertEquals(emptyList<String>(), p.draft.customisations)
        assertNull(p.draft.manufacturingDays)
        assertNull(p.photoUrl)
        assertEquals(ProductAvailability.MadeToOrder, p.draft.availability)
    }
}
