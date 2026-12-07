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
