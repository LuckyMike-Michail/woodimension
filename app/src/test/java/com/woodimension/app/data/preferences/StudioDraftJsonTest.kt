package com.woodimension.app.data.preferences

import com.woodimension.app.data.model.BackContent
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.KeychainSize
import com.woodimension.app.data.model.LogoSide
import com.woodimension.app.data.model.PhotoCrop
import com.woodimension.app.data.model.PhotoSize
import com.woodimension.app.data.model.ProductCategory
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** A picked-up draft is exactly the design that was being edited. */
class StudioDraftJsonTest {
    @Test fun `a draft keeps everything, photo crop, keychain size and back included`() {
        val design = Design(
            id = 7, name = "Cat", category = ProductCategory.Keychain, shape = DesignShape.Heart, text = "Tom",
            size = KeychainSize.Large, backCustom = true, backLogoSide = LogoSide.Top, backContent = BackContent.Photo,
            backText = "x", backPicture = "paw", photo = "a.jpg", photoSize = PhotoSize.Large,
            photoCrop = PhotoCrop(0.25f, 0.6f, 0.4f), backPhoto = "b.jpg", backPhotoCrop = PhotoCrop(0.5f, 0.5f, 2f),
            createdAt = Instant.ofEpochMilli(1000), updatedAt = Instant.ofEpochMilli(2000), reference = "WDD-AAAA-BBBB",
        )
        val back = StudioDraftStore.fromJson(JSONObject(StudioDraftStore.toJson(design).toString()))
        assertEquals(design, back)
    }
}
