package com.woodimension.studio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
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
val StudioTypography: Typography = Typography().let { base ->
    fun TextStyle.tuned(weight: FontWeight? = null, tracking: Float? = null) =
        copy(fontWeight = weight ?: fontWeight, letterSpacing = tracking?.em ?: letterSpacing)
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
        bodyLarge = base.bodyLarge, bodyMedium = base.bodyMedium, bodySmall = base.bodySmall,
        labelLarge = base.labelLarge.tuned(FontWeight.SemiBold),
        labelMedium = base.labelMedium.tuned(FontWeight.Medium),
        labelSmall = base.labelSmall.tuned(FontWeight.Medium),
    )
}
