package com.woodimension.app.data.model

/** A keychain's size. Designs from before sizes existed are Small (the closest to what they were drawn at). */
enum class KeychainSize(val id: String, val label: String) {
    Small("small", "Small"),
    Medium("medium", "Medium"),
    Large("large", "Large");

    companion object {
        /** What a new design starts on. */
        val Default = Medium
        fun fromId(id: String?): KeychainSize = entries.firstOrNull { it.id == id } ?: Small
    }
}

/**
 * Woodimension's real keychain sizes (December 2026). Every keychain measurement lives here: change a number and the
 * app's preview, the website, Studio's engraving files and AR all follow.
 *
 * All keychains are birch, 3 mm thick. The Rounded Tag fills its size's box, with that box's corner radius. The
 * other shapes fit inside the same box: as tall as the box, at their own proportions ([DesignShape.aspect]), never
 * wider than it (so a circle's diameter is the box height).
 */
object KeychainSizes {
    data class Box(val widthMm: Float, val heightMm: Float, val cornerRadiusMm: Float)

    fun box(size: KeychainSize): Box = when (size) {
        KeychainSize.Small -> Box(61f, 34f, 10f)
        KeychainSize.Medium -> Box(82.5f, 46f, 13f)
        KeychainSize.Large -> Box(104f, 58f, 17f)
    }

    const val THICKNESS_MM = 3f

    /** The punch hole, the same on every shape and size: its diameter, and how far its centre is from the nearest edge. */
    const val HOLE_DIAMETER_MM = 7.74f
    const val HOLE_EDGE_MM = 10.84f

    /** How big [shape] is at [size], in millimetres (width to height). */
    fun fit(shape: DesignShape, size: KeychainSize): Pair<Float, Float> {
        val b = box(size)
        if (shape == DesignShape.Tag) return b.widthMm to b.heightMm
        val h = b.heightMm
        return minOf(b.widthMm, h * shape.aspect) to h
    }
}
