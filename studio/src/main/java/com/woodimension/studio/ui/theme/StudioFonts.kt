package com.woodimension.studio.ui.theme

import android.content.res.AssetManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/** The typeface Studio is written in (Settings › Appearance › Font), the same four choices as the customer app. */
enum class StudioFont(val label: String, val description: String) {
    Rounded("Google Sans Flex Rounded", "Soft, round letter ends. Woodimension's own look."),
    Flex("Google Sans Flex", "The same family with standard, sharper letter ends."),
    System("System font", "Your phone's own font."),
    Serif("Serif", "A classic, bookish look."),
}

private const val FONT_FILE = "fonts/GoogleSansFlex.ttf"

/** Google Sans Flex (SIL OFL, bundled in assets/fonts) at its rounded or standard setting; null if the file is missing. */
private fun loadFlex(assets: AssetManager, rounded: Boolean): FontFamily? = runCatching {
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black).map { weight ->
            Font(
                FONT_FILE, assets, weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight), FontVariation.Setting("ROND", if (rounded) 100f else 0f)),
            )
        },
    )
}.getOrNull()

/** One shared family per choice, so the font file is read once rather than by every screen. */
private object Families {
    @Volatile private var rounded: FontFamily? = null
    @Volatile private var flex: FontFamily? = null

    fun forChoice(font: StudioFont, assets: AssetManager): FontFamily = when (font) {
        StudioFont.Rounded -> rounded ?: synchronized(this) { rounded ?: (loadFlex(assets, true) ?: FontFamily.SansSerif).also { rounded = it } }
        StudioFont.Flex -> flex ?: synchronized(this) { flex ?: (loadFlex(assets, false) ?: FontFamily.SansSerif).also { flex = it } }
        StudioFont.System -> FontFamily.Default
        StudioFont.Serif -> FontFamily.Serif
    }
}

@Composable
fun rememberStudioFontFamily(font: StudioFont): FontFamily {
    val context = LocalContext.current
    return remember(context, font) { Families.forChoice(font, context.applicationContext.assets) }
}
