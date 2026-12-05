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
}
