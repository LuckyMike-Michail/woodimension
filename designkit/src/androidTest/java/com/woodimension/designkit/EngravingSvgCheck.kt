package com.woodimension.designkit

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.ui.studio.EngravingFonts
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Writes each keychain shape's LightBurn SVG to the test app's files folder, for checking by eye and by script. */
@RunWith(AndroidJUnit4::class)
class EngravingSvgCheck {
    private val context = InstrumentationRegistry.getInstrumentation().context
    private val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
    private val resolver = createFontFamilyResolver(context)
    private val measurer = TextMeasurer(resolver, Density(1f), LayoutDirection.Ltr)

    /**
     * Every December 2026 product (name stands, gaming decor, wall art, ornaments, phone stands, mini signs, photo
     * frames, desk organisers): its SVG, and a PNG of the sheet (red cut, black engrave) to look at.
     */
    @Test
    fun writeProducts() {
        val dir = File(context.filesDir, "products").apply { mkdirs() }
        val samples = mapOf(
            com.woodimension.app.data.model.ProductCategory.NameStand to "Woodimension",
            com.woodimension.app.data.model.ProductCategory.GamingDecor to "PlayerOne",
            com.woodimension.app.data.model.ProductCategory.WallArt to "Our home",
            com.woodimension.app.data.model.ProductCategory.ChristmasOrnament to "Emma 2026",
            com.woodimension.app.data.model.ProductCategory.PhoneStand to "Sam",
            com.woodimension.app.data.model.ProductCategory.MiniSign to "Study room",
            com.woodimension.app.data.model.ProductCategory.PhotoFrame to "Summer 2026",
            com.woodimension.app.data.model.ProductCategory.DeskOrganiser to "Aoife",
        )
        samples.forEach { (category, text) ->
            DesignShape.forCategory(category).forEach { shape ->
                val design = Design(category = category, shape = shape, text = text)
                val art = EngravingFiles.art(design, measurer, EngravingFonts.family(EngravingFont.Rounded, assets), resolver)
                File(dir, "${shape.id}.svg").writeText(EngravingFiles.svg(art, "${category.shortName}: ${shape.displayName}"))
                val scale = 4f
                val bitmap = android.graphics.Bitmap.createBitmap((art.sheetWidthMm * scale).toInt() + 8, (art.sheetHeightMm * scale).toInt() + 8, android.graphics.Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bitmap).apply { drawColor(android.graphics.Color.WHITE); translate(4f, 4f); scale(scale, scale) }
                val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK }
                val stroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.RED; style = android.graphics.Paint.Style.STROKE; strokeWidth = 0.4f }
                art.engrave.forEach { canvas.drawPath(it, fill) }
                art.cut.forEach { canvas.drawPath(it, stroke) }
                art.parts.forEach { p -> p.cut.forEach { canvas.drawPath(it, stroke) } }
                File(dir, "${shape.id}.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    @Test
    fun write() {
        val dir = File(context.filesDir, "svg").apply { mkdirs() }
        DesignShape.forCategory(com.woodimension.app.data.model.ProductCategory.Keychain).forEach { shape ->
            com.woodimension.app.data.model.KeychainSize.entries.forEach { size ->
                val design = Design(shape = shape, size = size, text = "Woodimension")
                val art = EngravingFiles.art(design, measurer, EngravingFonts.family(EngravingFont.Rounded, assets), resolver)
                File(dir, "${shape.id}_${size.id}.svg").writeText(EngravingFiles.svg(art, "${shape.displayName}, ${size.label}"))
                EngravingFiles.backSvg(art, "${shape.displayName}, ${size.label}, back")?.let { File(dir, "${shape.id}_${size.id}_back.svg").writeText(it) }
            }
        }
        // Personalised backs: the logo on each side, with text or a picture opposite.
        val backs = listOf(
            Triple(com.woodimension.app.data.model.LogoSide.Left, com.woodimension.app.data.model.BackContent.Text, "Mum"),
            Triple(com.woodimension.app.data.model.LogoSide.Top, com.woodimension.app.data.model.BackContent.Picture, "paw"),
            Triple(com.woodimension.app.data.model.LogoSide.Right, com.woodimension.app.data.model.BackContent.Picture, "heart"),
            Triple(com.woodimension.app.data.model.LogoSide.Bottom, com.woodimension.app.data.model.BackContent.Text, "Love you"),
        )
        File(dir, "backs").mkdirs()
        DesignShape.forCategory(com.woodimension.app.data.model.ProductCategory.Keychain).forEach { shape ->
            listOf(com.woodimension.app.data.model.KeychainSize.Small, com.woodimension.app.data.model.KeychainSize.Large).forEach { size ->
                backs.forEach { (side, content, value) ->
                    val design = Design(
                        shape = shape, size = size, text = "Front", backCustom = true, backLogoSide = side, backContent = content,
                        backText = if (content == com.woodimension.app.data.model.BackContent.Text) value else "", backPicture = value,
                    )
                    val art = EngravingFiles.art(design, measurer, EngravingFonts.family(EngravingFont.Rounded, assets), resolver)
                    File(dir, "backs/${shape.id}_${size.id}_${side.id}.svg").writeText(EngravingFiles.backSvg(art, "back")!!)
                }
            }
        }
    }
}
