package com.woodimension.app.data.model

import java.util.Locale
import kotlin.math.roundToInt

/** An approximate price for a design, inside its product's catalogue range. */
data class PriceEstimate(val cents: Int, val minCents: Int, val maxCents: Int, val suffix: String) {
    /** "About €5.50" or "About €4 each". */
    val label: String get() = "About ${euros(cents)}$suffix"

    /** "€3 – €8", the catalogue range the estimate sits in. */
    val rangeLabel: String get() = "${euros(minCents)} – ${euros(maxCents)}$suffix"

    companion object {
        fun euros(cents: Int): String =
            if (cents % 100 == 0) "€${cents / 100}" else String.format(Locale.ROOT, "€%d.%02d", cents / 100, cents % 100)
    }
}

/**
 * PLACEHOLDER (Phase 2): how the app guesses a price while you design. Woodimension hasn't
 * published price rules, so these weights are a guess: each choice adds "work points", and the
 * points place the estimate inside the product's catalogue range (rounded to 50 cent). The
 * app always calls it an estimate; Woodimension confirms the real price before anything is made.
 */
object PriceEstimator {
    /** Points for the most work a design can need (the top of the catalogue range). */
    private const val MAX_POINTS = 5f

    fun estimate(design: Design): PriceEstimate {
        val category = design.category
        val min = category.minPrice * 100
        val max = category.maxPrice * 100
        val points = shapePoints(design.shape) + textPoints(design.text) + patternPoints(design.pattern) +
            depthPoints(design.depth) + woodPoints(design.wood)
        val raw = min + (max - min) * (points / MAX_POINTS).coerceIn(0f, 1f)
        val rounded = ((raw / 50f).roundToInt() * 50).coerceIn(min, max)
        return PriceEstimate(rounded, min, max, category.priceSuffix)
    }

    /** Curved outlines take longer to cut. */
    private fun shapePoints(shape: DesignShape): Float = when (shape) {
        DesignShape.Tag, DesignShape.Circle, DesignShape.Square, DesignShape.Bookmark -> 0f
        DesignShape.Hexagon, DesignShape.ArchBookmark -> 0.5f
        DesignShape.Shield, DesignShape.Heart, DesignShape.Flower -> 1f
    }

    /** Any engraving costs something; longer text a little more. */
    private fun textPoints(text: String): Float {
        val length = text.trim().length
        if (length == 0) return 0f
        return 0.5f + 0.5f * (length.toFloat() / Design.MAX_TEXT_LENGTH).coerceAtMost(1f)
    }

    private fun patternPoints(pattern: DecorativePattern): Float = when (pattern) {
        DecorativePattern.None -> 0f
        DecorativePattern.Border, DecorativePattern.Dots -> 0.5f
        DecorativePattern.Stars, DecorativePattern.Leaves, DecorativePattern.Waves -> 1f
    }

    private fun depthPoints(depth: EngravingDepth): Float = when (depth) {
        EngravingDepth.Light -> 0f
        EngravingDepth.Medium -> 0.5f
        EngravingDepth.Deep -> 1f
    }

    private fun woodPoints(wood: WoodType): Float = when (wood) {
        WoodType.Birch -> 0f
        WoodType.Spruce -> 1f
    }
}
