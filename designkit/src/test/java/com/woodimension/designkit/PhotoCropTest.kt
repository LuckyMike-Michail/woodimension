package com.woodimension.designkit

import com.woodimension.app.data.model.PhotoCrop
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoCropTest {
    @Test fun `centred at zoom 1 a tall photo fills a wide space, cut top and bottom`() {
        // 100 × 200 photo into a 300 × 100 space: scaled 3×, so 300 × 600, centred.
        assertArrayEquals(floatArrayOf(0f, -250f, 300f, 600f), PhotoCrop().place(100f, 200f, 0f, 0f, 300f, 100f), 1e-3f)
    }

    @Test fun `zoomed out to fit, the whole photo is inside the space`() {
        val fit = PhotoCrop.fitZoom(100f, 200f, 3f)
        val p = PhotoCrop(0.5f, 0.5f, fit).place(100f, 200f, 0f, 0f, 300f, 100f)
        assertEquals(100f, p[3], 1e-3f) // as tall as the space
        assertEquals(0f, p[1], 1e-3f) // top to bottom of the space
        assertEquals(50f, p[2], 1e-3f)
    }

    @Test fun `stored and read back, with bad values made safe`() {
        val c = PhotoCrop(0.25f, 0.75f, 2f)
        assertEquals(c, PhotoCrop.fromId(c.id))
        assertEquals(PhotoCrop.Centre, PhotoCrop.fromId(""))
        assertEquals(PhotoCrop.Centre, PhotoCrop.fromId("nonsense"))
        assertEquals(PhotoCrop(1f, 0f, PhotoCrop.MAX_ZOOM), PhotoCrop.fromId("5,-1,99"))
    }
}
