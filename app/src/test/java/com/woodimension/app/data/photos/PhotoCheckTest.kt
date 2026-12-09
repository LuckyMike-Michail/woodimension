package com.woodimension.app.data.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The decision from the model's scores (drawings, hentai, neutral, porn, sexy). */
class PhotoCheckTest {
    private fun s(drawings: Float = 0f, hentai: Float = 0f, neutral: Float = 0f, porn: Float = 0f, sexy: Float = 0f) =
        floatArrayOf(drawings, hentai, neutral, porn, sexy)

    @Test fun `ordinary photos pass`() {
        assertEquals(PhotoCheck.Result.Ok, PhotoCheck.decide(listOf(s(neutral = 0.95f, sexy = 0.03f))))
        assertEquals(PhotoCheck.Result.Ok, PhotoCheck.decide(listOf(s(drawings = 0.9f, neutral = 0.1f))))
        // A beach photo the model finds a little revealing.
        assertEquals(PhotoCheck.Result.Ok, PhotoCheck.decide(listOf(s(neutral = 0.4f, sexy = 0.6f))))
    }

    @Test fun `nudity and sexual content are blocked`() {
        assertTrue(PhotoCheck.decide(listOf(s(porn = 0.9f))) is PhotoCheck.Result.Blocked)
        assertTrue(PhotoCheck.decide(listOf(s(neutral = 0.5f, porn = 0.25f, hentai = 0.25f))) is PhotoCheck.Result.Blocked)
        assertTrue(PhotoCheck.decide(listOf(s(sexy = 0.9f))) is PhotoCheck.Result.Blocked)
    }

    @Test fun `either view blocking blocks the photo`() {
        assertTrue(PhotoCheck.decide(listOf(s(neutral = 0.99f), s(porn = 0.8f))) is PhotoCheck.Result.Blocked)
    }
}
