package com.woodimension.app.designsystem.theme

import android.content.res.AssetManager
import androidx.compose.material3.Typography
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
 * Loads Google Sans Flex (SIL OFL) from assets/fonts/GoogleSansFlex.ttf if it has been added,
 * using its rounded axis (ROND). Falls back to the system sans-serif otherwise.
 */
internal fun loadBrandFontFamily(assets: AssetManager): FontFamily? {
    val present = runCatching { assets.list(FONT_DIR)?.contains(FONT_FILE) == true }.getOrDefault(false)
    if (!present) return null
    return runCatching {
        val weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
        FontFamily(
            weights.map { weight ->
                Font(
                    "$FONT_DIR/$FONT_FILE",
                    assets,
                    weight = weight,
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(weight.weight),
                        FontVariation.Setting("ROND", 100f),
                    ),
                )
            },
        )
    }.getOrNull()
}

/**
 * One brand font family for the whole app. It used to be rebuilt by every screen that asked
 * for it, and each new instance made Compose read and load the font file again on the main
 * thread (a visible stall when opening Creative Studio). Sharing one instance means the file
 * is loaded once and then served from Compose's font cache.
 */
private object BrandFont {
    @Volatile private var family: FontFamily? = null

    fun get(assets: AssetManager): FontFamily =
        family ?: synchronized(this) {
            family ?: (loadBrandFontFamily(assets) ?: FontFamily.SansSerif).also { family = it }
        }
}

/** The brand font family if available, otherwise the default sans-serif. */
@Composable
fun rememberBrandFontFamily(): FontFamily {
    val context = LocalContext.current
    return remember(context) { BrandFont.get(context.applicationContext.assets) }
}

/**
 * Loads every font the app uses (brand weights and the engraving fonts) in the background,
 * so the first screen to show them, Creative Studio in particular, doesn't pause to load them.
 */
@Composable
fun PreloadAppFonts() {
    val family = rememberBrandFontFamily()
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
internal fun rememberWoodTypography(): Typography {
    val family = rememberBrandFontFamily()
    return remember(family) { woodTypography(family) }
}

private fun woodTypography(family: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.brand(weight: FontWeight? = null, tracking: Float? = null) = copy(
        fontFamily = family,
        fontWeight = weight ?: fontWeight,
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
