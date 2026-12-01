package com.woodimension.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductRulesTest {
    private val ok = ProductDraft(
        name = "Personalised Keychain", categoryId = "keychain", summary = "A little piece of wood.", description = "Laser-cut birch.",
        priceFromCents = 300, priceToCents = 800, woods = listOf("birch"), dimensions = "6 x 3 cm",
        customisations = listOf("Name", "Initials"), manufacturingDays = 7, availability = ProductAvailability.MadeToOrder, editionSize = null,
    )

    private fun invalid(p: ProductDraft) = ProductRules.check(p) is ProductCheck.Invalid

    @Test
    fun aCompleteProductPasses() = assertEquals(ProductCheck.Ok, ProductRules.check(ok))

    @Test
    fun checksNamesCategoriesAndLengths() {
        assertTrue(invalid(ok.copy(name = " a ")))
        assertTrue(invalid(ok.copy(name = "x".repeat(81))))
        assertTrue(invalid(ok.copy(categoryId = "spaceship")))
        assertTrue(invalid(ok.copy(summary = "x".repeat(161))))
        assertTrue(invalid(ok.copy(description = "x".repeat(1501))))
        assertTrue(invalid(ok.copy(dimensions = "x".repeat(121))))
    }

    @Test
    fun checksPrices() {
        assertTrue(invalid(ok.copy(priceFromCents = null)))
        assertTrue(invalid(ok.copy(priceFromCents = 0)))
        assertTrue(invalid(ok.copy(priceFromCents = 900, priceToCents = 800)))
        assertTrue(invalid(ok.copy(priceToCents = 100_001)))
        assertEquals(ProductCheck.Ok, ProductRules.check(ok.copy(priceFromCents = 450, priceToCents = 450)))
    }

    @Test
    fun checksWoodsOptionsAndTimes() {
        assertTrue(invalid(ok.copy(woods = emptyList())))
        assertTrue(invalid(ok.copy(woods = List(9) { "w$it" })))
        assertTrue(invalid(ok.copy(customisations = List(13) { "o$it" })))
        assertTrue(invalid(ok.copy(manufacturingDays = 0)))
        assertTrue(invalid(ok.copy(manufacturingDays = 366)))
        assertEquals(ProductCheck.Ok, ProductRules.check(ok.copy(manufacturingDays = null)))
    }

    @Test
    fun limitedEditionsNeedASizeAndOthersMustNotHaveOne() {
        assertTrue(invalid(ok.copy(availability = ProductAvailability.LimitedEdition, editionSize = null)))
        assertTrue(invalid(ok.copy(availability = ProductAvailability.LimitedEdition, editionSize = 0)))
        assertEquals(ProductCheck.Ok, ProductRules.check(ok.copy(availability = ProductAvailability.LimitedEdition, editionSize = 50)))
        assertTrue(invalid(ok.copy(editionSize = 10)))
    }

    @Test
    fun formatsPriceLabels() {
        assertEquals("€3 – €8", ProductRules.priceLabel(300, 800))
        assertEquals("€4.50", ProductRules.priceLabel(450, 450))
        assertEquals("€3.05 – €8", ProductRules.priceLabel(305, 800))
    }
}
