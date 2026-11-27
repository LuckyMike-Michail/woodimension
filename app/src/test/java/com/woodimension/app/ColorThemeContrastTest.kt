package com.woodimension.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.woodimension.app.designsystem.theme.schemeFromSeeds
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Generated colour themes (the ready-made ones and Custom) must keep text readable whatever
 * colours are picked, including extreme ones, in light and dark mode.
 */
class ColorThemeContrastTest {

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private val seeds = listOf(
        // The ready-made themes' main colours.
        Color(0xFF3D6B35), Color(0xFF1F6A8A), Color(0xFF7357A6), Color(0xFFA8465F), Color(0xFFA8741A), Color(0xFF4E6170),
        // Extremes someone could pick as a Custom colour.
        Color(0xFFFFFF00), Color(0xFF0000FF), Color(0xFFFF0000), Color(0xFF00FF00), Color(0xFF00FFFF),
        Color.Black, Color.White, Color.Gray,
    )

    @Test
    fun textStaysReadable_onEveryGeneratedTheme() {
        for (seed in seeds) for (dark in listOf(false, true)) {
            val s = schemeFromSeeds(main = seed, accent = seeds.last { it != seed }, dark = dark)
            val pairs = mapOf(
                "onSurface/surface" to (s.onSurface to s.surface),
                "onSurface/surfaceContainer" to (s.onSurface to s.surfaceContainer),
                "onSurfaceVariant/surface" to (s.onSurfaceVariant to s.surface),
                "onPrimary/primary" to (s.onPrimary to s.primary),
                "onPrimaryContainer/primaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
                "onSecondaryContainer/secondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
                "onTertiary/tertiary" to (s.onTertiary to s.tertiary),
                "onTertiaryContainer/tertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
            )
            for ((name, pair) in pairs) {
                val ratio = contrast(pair.first, pair.second)
                // WCAG AA for normal text.
                assertTrue("$name is $ratio:1 for seed $seed (dark=$dark)", ratio >= 4.5f)
            }
        }
    }
}
