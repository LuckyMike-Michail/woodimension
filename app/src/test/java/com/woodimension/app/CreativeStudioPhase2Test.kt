package com.woodimension.app

import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.Pricing
import com.woodimension.app.data.model.KeychainSize
import com.woodimension.app.data.model.DesignChecks
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.DesignWarning
import com.woodimension.app.data.model.EngravingDepth
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.MeasurementUnit
import com.woodimension.app.data.model.Measurements
import com.woodimension.app.data.model.PieceSize
import com.woodimension.app.data.model.PriceEstimate
import com.woodimension.app.data.model.PriceEstimator
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.TextFit
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.ui.studio.DesignComparison
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreativeStudioPhase2Test {

    // ---- Live price estimate -------------------------------------------------------------

    @Test
    fun price_keychainsUseWoodimensionsRealPrices() {
        // pricing.json: Small €5, Medium €7, Large €10; Shield, Heart and Flower +€1.
        val tag = Design(category = ProductCategory.Keychain, shape = DesignShape.Tag)
        assertEquals(500, PriceEstimator.estimate(tag.copy(size = KeychainSize.Small)).cents)
        assertEquals(700, PriceEstimator.estimate(tag.copy(size = KeychainSize.Medium)).cents)
        assertEquals(1000, PriceEstimator.estimate(tag.copy(size = KeychainSize.Large)).cents)
        assertEquals(1100, PriceEstimator.estimate(tag.copy(size = KeychainSize.Large, shape = DesignShape.Heart)).cents)
        assertEquals(600, PriceEstimator.estimate(tag.copy(size = KeychainSize.Small, shape = DesignShape.Shield)).cents)
        assertEquals(500, PriceEstimator.estimate(tag.copy(size = KeychainSize.Small, shape = DesignShape.Circle)).cents)
        // Text, pattern, depth and wood don't change a keychain's price.
        val busy = tag.copy(size = KeychainSize.Medium, text = "Ann", pattern = DecorativePattern.Leaves, depth = EngravingDepth.Deep)
        assertEquals(700, PriceEstimator.estimate(busy).cents)
        assertEquals("€7", PriceEstimator.estimate(busy).label)
        // Engraving both sides adds €2.
        assertEquals(900, Pricing.keychainCents(KeychainSize.Medium, DesignShape.Tag, bothSides = true))
        assertEquals(500 to 1300, Pricing.keychainRangeCents())
    }

    @Test
    fun price_alwaysInsideTheCatalogueRange_andRoundedTo50Cent() {
        for (category in Design.studioCategories) for (shape in DesignShape.forCategory(category)) for (depth in EngravingDepth.entries)
            for (pattern in DecorativePattern.entries) for (text in listOf("", "Ann", "x".repeat(18))) {
                val estimate = PriceEstimator.estimate(Design(category = category, shape = shape, depth = depth, pattern = pattern, text = text))
                assertTrue(estimate.cents in estimate.minCents..estimate.maxCents)
                assertTrue(estimate.cents in category.minPrice * 100..category.maxPrice * 100)
                assertEquals(0, estimate.cents % 50)
            }
    }

    @Test
    fun price_moreWorkNeverCostsLess() {
        val base = Design(text = "Ann", depth = EngravingDepth.Light)
        val deeper = base.copy(depth = EngravingDepth.Deep)
        val patterned = base.copy(pattern = DecorativePattern.Stars)
        assertTrue(PriceEstimator.estimate(deeper).cents >= PriceEstimator.estimate(base).cents)
        assertTrue(PriceEstimator.estimate(patterned).cents >= PriceEstimator.estimate(base).cents)
    }

    @Test
    fun price_labels() {
        assertEquals("About €5.50", PriceEstimate(550, 300, 800, "").label)
        assertEquals("About €4 each", PriceEstimate(400, 400, 600, " each").label)
        assertEquals("€3 – €8", PriceEstimate(500, 300, 800, "").rangeLabel)
    }

    // ---- Sizes and units ------------------------------------------------------------------

    @Test
    fun sizes_followTheShapeAspect() {
        // Keychains have real sizes; a new design starts on Medium (82.5 × 46 mm).
        val tag = Design(shape = DesignShape.Tag).pieceSize()
        assertEquals(82.5f, tag.widthMm, 0.01f)
        assertEquals(46f, tag.heightMm, 0.01f)
        val smallCircle = Design(shape = DesignShape.Circle, size = KeychainSize.Small).pieceSize()
        assertEquals(34f, smallCircle.widthMm, 0.01f)
        assertEquals(34f, smallCircle.heightMm, 0.01f)
        val largeShield = Design(shape = DesignShape.Shield, size = KeychainSize.Large).pieceSize()
        assertEquals(58f, largeShield.heightMm, 0.01f)
        assertTrue(largeShield.widthMm <= 104f)
        val bookmark = Design(category = ProductCategory.Bookmark, shape = DesignShape.Bookmark).pieceSize()
        assertEquals(150f, bookmark.heightMm, 0.01f)
        assertEquals(45f, bookmark.widthMm, 0.01f)
        // A circle coaster is coaster-sized; a circle keychain isn't.
        val coaster = Design(category = ProductCategory.Coaster, shape = DesignShape.Circle).pieceSize()
        val keyring = Design(category = ProductCategory.Keychain, shape = DesignShape.Circle).pieceSize()
        assertTrue(coaster.widthMm > keyring.widthMm * 1.5f)
    }

    @Test
    fun units_formatInCentimetresAndInches() {
        val size = PieceSize(60f, 38.7f, 3f)
        assertEquals("6 × 3.9 × 0.3 cm", Measurements.size(size, MeasurementUnit.Centimetres))
        assertEquals("2.4 × 1.5 × 0.1 in", Measurements.size(size, MeasurementUnit.Inches))
        assertEquals("1 in", Measurements.length(25.4f, MeasurementUnit.Inches))
        assertEquals("15 cm", Measurements.length(150f, MeasurementUnit.Centimetres))
    }

    @Test
    fun units_convertPublishedSizes_andLeaveAnythingElseAlone() {
        assertEquals("6 × 3.8 × 0.3 cm", Measurements.published("60 × 38 × 3 mm", MeasurementUnit.Centimetres))
        assertEquals("3.5 in", Measurements.published("9 cm", MeasurementUnit.Inches))
        assertEquals("15 × 4.5 cm", Measurements.published("150x45 mm", MeasurementUnit.Centimetres))
        assertEquals("Not published yet", Measurements.published("Not published yet", MeasurementUnit.Inches))
        assertEquals("About the size of a hand", Measurements.published("About the size of a hand", MeasurementUnit.Inches))
    }

    // ---- Size advice ----------------------------------------------------------------------

    private val fine = TextFit(letterHeightMm = 6f, cutOff = false, nearEdge = false, nearHole = false)

    @Test
    fun warnings_noneForAGoodDesign_orBeforeThereIsText() {
        assertEquals(emptyList<DesignWarning>(), DesignChecks.warnings(Design(text = "Ann"), fine))
        assertEquals(emptyList<DesignWarning>(), DesignChecks.warnings(Design(text = ""), fine.copy(cutOff = true, letterHeightMm = 1f)))
    }

    @Test
    fun warnings_coverEachProblem() {
        val design = Design(text = "Ann")
        assertEquals(listOf(DesignWarning.CutOff), DesignChecks.warnings(design, fine.copy(cutOff = true)))
        assertEquals(listOf(DesignWarning.TooSmall), DesignChecks.warnings(design, fine.copy(letterHeightMm = 2f)))
        assertEquals(listOf(DesignWarning.NearEdge), DesignChecks.warnings(design, fine.copy(nearEdge = true)))
        assertEquals(listOf(DesignWarning.NearHole), DesignChecks.warnings(design, fine.copy(nearHole = true)))
        assertEquals(listOf(DesignWarning.WordSplit), DesignChecks.warnings(design, fine.copy(wordSplit = true)))
        // A cut-off text already says it's too long.
        assertEquals(listOf(DesignWarning.CutOff), DesignChecks.warnings(design, fine.copy(cutOff = true, wordSplit = true)))
    }

    @Test
    fun warnings_scriptNeedsBiggerLetters() {
        val script = Design(text = "Ann", font = EngravingFont.Script)
        assertEquals(listOf(DesignWarning.ScriptTooThin), DesignChecks.warnings(script, fine.copy(letterHeightMm = 4f)))
        assertEquals(emptyList<DesignWarning>(), DesignChecks.warnings(script.copy(font = EngravingFont.Rounded), fine.copy(letterHeightMm = 4f)))
    }

    // ---- Compare --------------------------------------------------------------------------

    private val saved = (1L..4L).map { Design(id = it, name = "Design $it", text = "T$it") }

    @Test
    fun compare_startsWithTwo_andKeepsAtMostThree() {
        assertEquals(listOf(1L, 2L), DesignComparison.initialSelection(saved))
        var picked = listOf(1L, 2L)
        picked = DesignComparison.toggle(picked, 3L)
        assertEquals(listOf(1L, 2L, 3L), picked)
        picked = DesignComparison.toggle(picked, 4L)
        assertEquals(listOf(2L, 3L, 4L), picked)
        assertEquals(listOf(2L, 4L), DesignComparison.toggle(picked, 3L))
    }

    @Test
    fun compare_oneDesignIsShownInEveryWood() {
        val columns = DesignComparison.columns(saved, listOf(2L))
        assertEquals(WoodType.entries, columns.map { it.second.wood })
        assertTrue(columns.all { it.second.text == "T2" })
        assertEquals("Spruce (coming soon)", columns.last().first)
    }

    @Test
    fun compare_rowsHaveOneValuePerDesign() {
        val columns = DesignComparison.columns(saved, listOf(1L, 3L)).map { it.second }
        val rows = DesignComparison.rows(columns, MeasurementUnit.Centimetres)
        assertTrue(rows.all { it.second.size == 2 })
        assertEquals(listOf("T1", "T3"), rows.first { it.first == "Text" }.second)
    }
}
