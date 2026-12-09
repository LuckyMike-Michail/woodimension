package com.woodimension.app.data.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** How sizes are shown (Appearance › Measurements). Centimetres by default. */
enum class MeasurementUnit(val label: String, val description: String) {
    Centimetres("cm", "Sizes in centimetres"),
    Inches("inches", "Sizes in inches"),
}

/**
 * PLACEHOLDER (Phase 2): sizes and limits Woodimension hasn't published yet. Every number here
 * is a guess, made so Creative Studio can show approximate sizes and helpful warnings. Replace
 * them with Woodimension's real measurements; nothing else needs to change. The app always says
 * these are approximate and that Woodimension confirms the real size.
 */
object ProductSizeGuesses {
    /** The longest side of each shape as a keychain or bookmark, in millimetres. The other side follows from the shape's aspect. */
    private fun longestSideMm(shape: DesignShape): Float = when (shape) {
        DesignShape.Tag -> 60f
        DesignShape.Circle, DesignShape.Hexagon, DesignShape.Flower, DesignShape.Shield, DesignShape.Heart -> 48f
        DesignShape.Square -> COASTER_MM
        DesignShape.Bookmark, DesignShape.ArchBookmark -> 150f
        // The December 2026 products: their sizes live with their shapes, in ProductPieces.
        else -> com.woodimension.app.ui.studio.ProductPieces.longestSideMm(shape) ?: 60f
    }

    /** Coasters use some of the keychain shapes, at coaster size. */
    private val coasterShapes = setOf(DesignShape.Circle, DesignShape.Hexagon, DesignShape.Flower, DesignShape.Square)

    fun longestSideMm(shape: DesignShape, category: ProductCategory): Float =
        if (category == ProductCategory.Coaster && shape in coasterShapes) COASTER_MM else longestSideMm(shape)

    fun thicknessMm(category: ProductCategory): Float = if (category == ProductCategory.Coaster) 4f else 3f

    const val COASTER_MM = 90f

    /** Smallest capital-letter height that engraves cleanly. */
    const val MIN_LETTER_HEIGHT_MM = 3f

    /** Script letters have thin strokes, so they need to be bigger. */
    const val MIN_SCRIPT_LETTER_HEIGHT_MM = 4.5f

    /** How close the text can come to the edge, or to the keychain or bookmark hole. */
    const val EDGE_MARGIN_MM = 2.5f
}

/** A piece's approximate size, in millimetres. */
data class PieceSize(val widthMm: Float, val heightMm: Float, val thicknessMm: Float)

/** This design's piece size: real for keychains ([KeychainSizes]), approximate for the rest ([ProductSizeGuesses]). */
fun Design.pieceSize(): PieceSize {
    if (category == ProductCategory.Keychain) {
        val (w, h) = KeychainSizes.fit(shape, size)
        return PieceSize(w, h, KeychainSizes.THICKNESS_MM)
    }
    val longest = ProductSizeGuesses.longestSideMm(shape, category)
    val aspect = shape.aspect
    val width = if (aspect >= 1f) longest else longest * aspect
    val height = if (aspect >= 1f) longest / aspect else longest
    return PieceSize(width, height, ProductSizeGuesses.thicknessMm(category))
}

/** Lengths for people: "6 × 3.9 cm", "2.4 × 1.5 in". */
object Measurements {
    private const val MM_PER_INCH = 25.4f

    /** One length in the chosen unit, to one decimal place, e.g. "3.9 cm" or "1.5 in". */
    fun length(mm: Float, unit: MeasurementUnit): String = number(mm, unit) + suffix(unit)

    /** Width × height × thickness, e.g. "6 × 3.9 × 0.3 cm". */
    fun size(size: PieceSize, unit: MeasurementUnit): String =
        listOf(size.widthMm, size.heightMm, size.thicknessMm).joinToString(" × ") { number(it, unit) } + suffix(unit)

    private fun suffix(unit: MeasurementUnit) = if (unit == MeasurementUnit.Centimetres) " cm" else " in"

    private fun number(mm: Float, unit: MeasurementUnit): String {
        val value = if (unit == MeasurementUnit.Centimetres) mm / 10f else mm / MM_PER_INCH
        val rounded = (value * 10f).roundToInt() / 10f
        return if (abs(rounded - rounded.roundToInt()) < 0.001f) rounded.roundToInt().toString() else String.format(Locale.ROOT, "%.1f", rounded)
    }

    private val published = Regex("""^\s*(\d+(?:[.,]\d+)?)(?:\s*[×xX]\s*(\d+(?:[.,]\d+)?))?(?:\s*[×xX]\s*(\d+(?:[.,]\d+)?))?\s*(mm|cm)\s*$""")

    /**
     * A size Woodimension published (e.g. "60 × 38 × 3 mm") in the chosen unit. Anything that
     * isn't a plain size in mm or cm is shown exactly as published.
     */
    fun published(text: String, unit: MeasurementUnit): String {
        val match = published.matchEntire(text) ?: return text
        val factor = if (match.groupValues[4] == "cm") 10f else 1f
        val values = (1..3).mapNotNull { match.groupValues[it].takeIf(String::isNotEmpty)?.replace(',', '.')?.toFloatOrNull()?.times(factor) }
        return values.joinToString(" × ") { number(it, unit) } + suffix(unit)
    }
}
