package com.woodimension.designkit

import com.woodimension.app.data.model.BackContent
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignWire
import com.woodimension.app.data.model.PhotoSize
import com.woodimension.app.data.model.ProductCategory
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The customer's photos never leave the phone: a request says only THAT there is one. */
class DesignPhotoWireTest {
    private val file = "0f8fad5b-d9cb-469f-a165-70867728950e.jpg"

    @Test fun `a request carries the photo flag and size but never the photo or its file name`() {
        val design = Design(text = "Mum", photo = file, photoSize = PhotoSize.Large, backCustom = true, backContent = BackContent.Photo, backPhoto = file)
        val json = DesignWire.toJson(design).toString()
        assertFalse(json.contains(file))
        assertFalse(json.contains(".jpg"))
        val read = DesignWire.fromJson(JSONObject(json))
        assertTrue(read.hasPhoto)
        assertEquals(PhotoSize.Large, read.photoSize)
        assertEquals(Design.PHOTO_SENT_SEPARATELY, read.photo)
        assertTrue(read.hasBackPhoto)
        assertEquals(Design.PHOTO_SENT_SEPARATELY, read.backPhoto)
    }

    @Test fun `no photo, no flag`() {
        val json = DesignWire.toJson(Design(text = "Ann"))
        assertFalse(json.getJSONObject("engraving").has("photo"))
        assertFalse(DesignWire.fromJson(json).hasPhoto)
    }

    @Test fun `a back set to Photo without a photo is sent as an empty text back`() {
        val json = DesignWire.toJson(Design(backCustom = true, backContent = BackContent.Photo))
        assertEquals("text", json.getJSONObject("back").getString("content"))
        assertFalse(DesignWire.fromJson(json).hasBackPhoto)
    }

    @Test fun `photo frames never take a photo`() {
        assertFalse(Design(category = ProductCategory.PhotoFrame, photo = file).hasPhoto)
        assertFalse(DesignWire.toJson(Design(category = ProductCategory.PhotoFrame, photo = file)).getJSONObject("engraving").has("photo"))
    }
}
