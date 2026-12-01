package com.woodimension.app.designsystem.theme

import android.content.res.AssetManager
import androidx.compose.material3.Typography
import com.woodimension.app.data.model.AppFont
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em

private const val FONT_DIR = "fonts"
private const val FONT_FILE = "GoogleSansFlex.ttf"

/**
 * Loads Google Sans Flex (SIL OFL, assets/fonts/GoogleSansFlex.ttf) at its rounded setting ([rounded] true, ROND = 100)
 * or its standard one (ROND = 0). Null if the file isn't there, and the caller falls back to the system font.
 */
internal fun loadBrandFontFamily(assets: AssetManager, rounded: Boolean = true): FontFamily? {
    val present = runCatching { assets.list(FONT_DIR)?.contains(FONT_FILE) == true }.getOrDefault(false)
    if (!present) return null
    return runCatching {
        val weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black)
        FontFamily(
            weights.map { weight ->
                Font(
                    "$FONT_DIR/$FONT_FILE",
                    assets,
                    weight = weight,
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(weight.weight),
                        FontVariation.Setting("ROND", if (rounded) 100f else 0f),
                    ),
                )
            },
        )
    }.getOrNull()
}

/**
 * One family per font choice for the whole app. Each used to be rebuilt by every screen that asked for it, and each new
 * instance made Compose read and load the font file again on the main thread (a visible stall when opening Creative
 * Studio). Sharing one instance means the file is loaded once and then served from Compose's font cache.
 */
private object BrandFont {
    @Volatile private var rounded: FontFamily? = null
    @Volatile private var flex: FontFamily? = null

    fun rounded(assets: AssetManager): FontFamily =
        rounded ?: synchronized(this) { rounded ?: (loadBrandFontFamily(assets, true) ?: FontFamily.SansSerif).also { rounded = it } }

    fun flex(assets: AssetManager): FontFamily =
        flex ?: synchronized(this) { flex ?: (loadBrandFontFamily(assets, false) ?: FontFamily.SansSerif).also { flex = it } }

    fun forChoice(font: AppFont, assets: AssetManager): FontFamily = when (font) {
        AppFont.Rounded -> rounded(assets)
        AppFont.Flex -> flex(assets)
        AppFont.System -> FontFamily.Default
        AppFont.Serif -> FontFamily.Serif
    }
}

/** The brand font family (Google Sans Flex Rounded) if available, otherwise the default sans-serif. Used for the engraving "Brand" font. */
@Composable
fun rememberBrandFontFamily(): FontFamily {
    val context = LocalContext.current
    return remember(context) { BrandFont.rounded(context.applicationContext.assets) }
}

/** The family for one of the Appearance › Font choices (also used to preview each choice in its own font). */
@Composable
fun rememberAppFontFamily(font: AppFont): FontFamily {
    val context = LocalContext.current
    return remember(context, font) { BrandFont.forChoice(font, context.applicationContext.assets) }
}

/**
 * Loads every font the app uses (brand weights and the engraving fonts) in the background,
 * so the first screen to show them, Creative Studio in particular, doesn't pause to load them.
 */
@Composable
fun PreloadAppFonts(font: AppFont = AppFont.Rounded) {
    val family = rememberAppFontFamily(font)
    val resolver = LocalFontFamilyResolver.current
    LaunchedEffect(family, resolver) {
        withContext(Dispatchers.Default) {
            listOf(family, FontFamily.Serif, FontFamily.SansSerif, FontFamily.Monospace).forEach {
                runCatching { resolver.preload(it) }
            }
        }
    }
}

@Composable
internal fun rememberWoodTypography(font: AppFont = AppFont.Rounded, bold: Boolean = false): Typography {
    val family = rememberAppFontFamily(font)
    return remember(family, bold) { woodTypography(family, bold) }
}

private fun woodTypography(family: FontFamily, bold: Boolean = false): Typography {
    val base = Typography()
    // Bold text steps every weight up two levels (Normal to SemiBold, Medium to Bold, ... capped at Black).
    fun FontWeight.boosted() = if (bold) FontWeight((weight + 200).coerceAtMost(900)) else this
    fun TextStyle.brand(weight: FontWeight? = null, tracking: Float? = null) = copy(
        fontFamily = family,
        fontWeight = (weight ?: fontWeight ?: FontWeight.Normal).boosted(),
        letterSpacing = tracking?.em ?: letterSpacing,
    )
    // Expressive hierarchy: heavier, tighter display and headline styles.
    return Typography(
        displayLarge = base.displayLarge.brand(FontWeight.SemiBold, -0.02f),
        displayMedium = base.displayMedium.brand(FontWeight.SemiBold, -0.02f),
        displaySmall = base.displaySmall.brand(FontWeight.SemiBold, -0.01f),
        headlineLarge = base.headlineLarge.brand(FontWeight.SemiBold, -0.01f),
        headlineMedium = base.headlineMedium.brand(FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.brand(FontWeight.SemiBold),
        titleLarge = base.titleLarge.brand(FontWeight.SemiBold),
        titleMedium = base.titleMedium.brand(FontWeight.SemiBold),
        titleSmall = base.titleSmall.brand(FontWeight.Medium),
        bodyLarge = base.bodyLarge.brand(),
        bodyMedium = base.bodyMedium.brand(),
        bodySmall = base.bodySmall.brand(),
        labelLarge = base.labelLarge.brand(FontWeight.SemiBold),
        labelMedium = base.labelMedium.brand(FontWeight.Medium),
        labelSmall = base.labelSmall.brand(FontWeight.Medium),
    )
}
