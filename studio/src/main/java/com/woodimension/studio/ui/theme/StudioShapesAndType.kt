package com.woodimension.studio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

/** Generous, rounded corners throughout, the same as the customer app (WoodimensionShapes). */
val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

/** Expressive hierarchy, as in the customer app: heavier, tighter display and headline styles. */
fun studioTypography(family: FontFamily = FontFamily.Default, bold: Boolean = false): Typography = Typography().let { base ->
    // Bold text steps every weight up two levels (Normal to SemiBold, ... capped at Black).
    fun FontWeight.boosted() = if (bold) FontWeight((weight + 200).coerceAtMost(900)) else this
    fun TextStyle.tuned(weight: FontWeight? = null, tracking: Float? = null) =
        copy(fontFamily = family, fontWeight = (weight ?: fontWeight ?: FontWeight.Normal).boosted(), letterSpacing = tracking?.em ?: letterSpacing)
    Typography(
        displayLarge = base.displayLarge.tuned(FontWeight.SemiBold, -0.02f),
        displayMedium = base.displayMedium.tuned(FontWeight.SemiBold, -0.02f),
        displaySmall = base.displaySmall.tuned(FontWeight.SemiBold, -0.01f),
        headlineLarge = base.headlineLarge.tuned(FontWeight.SemiBold, -0.01f),
        headlineMedium = base.headlineMedium.tuned(FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.tuned(FontWeight.SemiBold),
        titleLarge = base.titleLarge.tuned(FontWeight.SemiBold),
        titleMedium = base.titleMedium.tuned(FontWeight.SemiBold),
        titleSmall = base.titleSmall.tuned(FontWeight.Medium),
        bodyLarge = base.bodyLarge.tuned(), bodyMedium = base.bodyMedium.tuned(), bodySmall = base.bodySmall.tuned(),
        labelLarge = base.labelLarge.tuned(FontWeight.SemiBold),
        labelMedium = base.labelMedium.tuned(FontWeight.Medium),
        labelSmall = base.labelSmall.tuned(FontWeight.Medium),
    )
}

/** Studio's text size, on top of the phone's own (Settings › Appearance). */
enum class TextSize(val label: String, val factor: Float) {
    Small("Small", 0.9f), Default("Default", 1f), Large("Large", 1.15f), Larger("Larger", 1.3f),
}
