package com.woodimension.app.data.model

/**
 * How the engraved text sits on the piece, measured from the preview (see measureTextFit in
 * DesignCanvas.kt). Lengths are approximate millimetres on the real piece.
 */
data class TextFit(
    /** Capital-letter height. */
    val letterHeightMm: Float,
    /** The text is too long and the preview shortens it with "…". */
    val cutOff: Boolean,
    /** Part of the text is closer to the edge than [ProductSizeGuesses.EDGE_MARGIN_MM]. */
    val nearEdge: Boolean,
    /** Part of the text is on, or too close to, the keychain or bookmark hole. */
    val nearHole: Boolean,
    /** A word is broken over two lines ("SCHO" / "OL"). */
    val wordSplit: Boolean = false,
)

/** Friendly advice about a design. Advice only: a design can always be saved and requested. */
enum class DesignWarning(val title: String, val advice: String) {
    WordSplit("Word split over two lines", "A word is too long for one line, so it breaks in the middle. Try a smaller text size."),
    CutOff("Text too long", "It doesn't fit at this size, so the end is cut off. Try a smaller text size or shorter text."),
    TooSmall("Letters may be too small", "Very small letters can come out blurred when engraved. Try a bigger text size."),
    ScriptTooThin("Script may be too thin", "Script letters have thin lines, which can disappear at this size. Try a bigger size or another font."),
    NearEdge("Close to the edge", "Part of the text is very near the edge of the piece. Try moving it inwards or making it smaller."),
    NearHole("Close to the hole", "Part of the text is on or next to the hole. Try moving it away from the hole."),
}

object DesignChecks {
    fun warnings(design: Design, fit: TextFit): List<DesignWarning> {
        if (design.text.isBlank()) return emptyList()
        return buildList {
            if (fit.cutOff) add(DesignWarning.CutOff)
            if (fit.wordSplit && !fit.cutOff) add(DesignWarning.WordSplit)
            if (design.font == EngravingFont.Script) {
                if (fit.letterHeightMm < ProductSizeGuesses.MIN_SCRIPT_LETTER_HEIGHT_MM) add(DesignWarning.ScriptTooThin)
            } else if (fit.letterHeightMm < ProductSizeGuesses.MIN_LETTER_HEIGHT_MM) {
                add(DesignWarning.TooSmall)
            }
            if (fit.nearHole) add(DesignWarning.NearHole)
            if (fit.nearEdge) add(DesignWarning.NearEdge)
        }
    }
}
