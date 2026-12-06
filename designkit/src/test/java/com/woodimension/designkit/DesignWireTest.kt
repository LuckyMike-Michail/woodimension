package com.woodimension.designkit

import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.DesignWire
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.TextSize
import org.json.JSONObject
import org.junit.Assert.assertEquals
import com.woodimension.app.data.model.KeychainSize
import com.woodimension.app.data.model.LogoSide
import com.woodimension.app.data.model.BackContent
import org.junit.Test

class DesignWireTest {
    @Test fun `studio reads a design exactly as the customer app writes it`() {
        val design = Design(
            name = "Gift", category = ProductCategory.Bookmark, shape = DesignShape.ArchBookmark, text = "Read more",
            font = EngravingFont.Classic, pattern = DecorativePattern.Leaves, textSize = TextSize.Large,
            textOffsetX = 0.1f, textOffsetY = -0.2f, reference = "WDD-ABCD-EFGH",
        )
        // Through a plain map, the way Firestore hands it to Studio.
        val back = DesignWire.fromJson(JSONObject(DesignWire.toJson(design).toString()))
        assertEquals(design.category, back.category)
        assertEquals(design.shape, back.shape)
        assertEquals(design.text, back.text)
        assertEquals(design.font, back.font)
        assertEquals(design.pattern, back.pattern)
        assertEquals(design.textSize, back.textSize)
        assertEquals(design.textOffsetX, back.textOffsetX, 1e-6f)
        assertEquals(design.textOffsetY, back.textOffsetY, 1e-6f)
    }

    @Test fun `an incomplete design falls back sensibly`() {
        val back = DesignWire.fromJson(JSONObject("""{"product":"coaster","shape":"nope"}"""))
        assertEquals(ProductCategory.Coaster, back.category)
        assertEquals(DesignShape.Tag, back.shape)
        assertEquals("", back.text)
    }

    @Test
    fun aKeychainsSizeAndPersonalisedBackSurviveTheWire() {
        val d = Design(
            shape = DesignShape.Heart, size = KeychainSize.Large, text = "Ann", backCustom = true, backLogoSide = LogoSide.Top,
            backContent = BackContent.Picture, backPicture = "paw", backText = "Love", backFont = EngravingFont.Script, backTextSize = TextSize.Large,
        )
        val back = DesignWire.fromJson(DesignWire.toJson(d))
        assertEquals(KeychainSize.Large, back.size)
        assertEquals(true, back.backCustom)
        assertEquals(LogoSide.Top, back.backLogoSide)
        assertEquals(BackContent.Picture, back.backContent)
        assertEquals("paw", back.backPicture)
        assertEquals("Love", back.backText)
        assertEquals(EngravingFont.Script, back.backFont)
        assertEquals(TextSize.Large, back.backTextSize)
        // A plain back sends nothing, and designs from before sizes read as Small.
        val plain = DesignWire.toJson(d.copy(backCustom = false))
        assertEquals(false, plain.has("back"))
        assertEquals(KeychainSize.Small, DesignWire.fromJson(plain.apply { remove("pieceSize") }).size)
    }
}
