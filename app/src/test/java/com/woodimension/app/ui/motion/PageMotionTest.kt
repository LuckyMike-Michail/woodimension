package com.woodimension.app.ui.motion

import androidx.compose.ui.geometry.Offset
import com.woodimension.app.data.model.PageTransition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageMotionTest {
    @Test fun `every style leaves a settled page untouched`() {
        PageTransition.entries.forEach { style ->
            PageRole.entries.forEach { role ->
                val look = pageLook(style, role, 1f)
                assertEquals("$style $role translation", 0f, look.translationX, 1e-4f)
                assertEquals("$style $role scale", 1f, look.scale, 1e-4f)
                assertEquals("$style $role rotation", 0f, look.rotationY, 1e-4f)
                assertEquals("$style $role alpha", 1f, look.alpha, 1e-4f)
                assertEquals("$style $role shade", 0f, look.shade, 1e-4f)
                look.bands?.forEach { assertEquals("$style $role band", 0f, it, 1e-4f) }
            }
        }
    }

    @Test fun `card swipe pulls the old tab's card off towards the new tab, and reveals the new one under it`() {
        val oldRight = pageLook(PageTransition.CardSwipe, PageRole.Exit, 0f, tab = true, tabForward = true)
        assertTrue(oldRight.translationX > 1f && oldRight.rotationZ > 0f)
        val oldLeft = pageLook(PageTransition.CardSwipe, PageRole.Exit, 0f, tab = true, tabForward = false)
        assertTrue(oldLeft.translationX < -1f && oldLeft.rotationZ < 0f)
        // Part way (the new page 30% in, so the old card 70% still there): the new page cuts out exactly where the
        // old card is.
        val newHalf = pageLook(PageTransition.CardSwipe, PageRole.Enter, 0.3f, tab = true, tabForward = true)
        val oldHalf = pageLook(PageTransition.CardSwipe, PageRole.Exit, 0.7f, tab = true, tabForward = true)
        assertEquals(oldHalf.translationX, newHalf.cutOut!!.offset, 1e-4f)
        assertEquals(oldHalf.rotationZ, newHalf.cutOut!!.angle, 1e-4f)
        // Arriving, nothing is cut out yet; settled, the old card has gone.
        assertEquals(0f, pageLook(PageTransition.CardSwipe, PageRole.Enter, 0f, tab = true).cutOut!!.offset, 1e-4f)
        assertTrue(pageLook(PageTransition.CardSwipe, PageRole.Enter, 1f, tab = true).cutOut!!.offset > 1f)
    }

    @Test fun `card swipe brings deeper screens in from the left and takes them out that way`() {
        assertTrue(pageLook(PageTransition.CardSwipe, PageRole.Enter, 0f).translationX < -1f)
        assertTrue(pageLook(PageTransition.CardSwipe, PageRole.PopExit, 0f).translationX < -1f)
        assertTrue(pageLook(PageTransition.CardSwipe, PageRole.Enter, 0f, rtl = true).translationX > 1f)
    }

    @Test fun `depth stack slides the new page in from the side and sinks the old one`() {
        assertEquals(1f, pageLook(PageTransition.DepthStack, PageRole.Enter, 0f).translationX, 1e-4f)
        val under = pageLook(PageTransition.DepthStack, PageRole.Exit, 0f)
        assertTrue(under.scale < 1f && under.shade > 0f)
    }

    @Test fun `expand grows from where you tapped`() {
        val tap = Offset(0.8f, 0.2f)
        val look = pageLook(PageTransition.Expand, PageRole.Enter, 0f, grewFrom = tap)
        assertEquals(tap, look.origin)
        assertTrue(look.scale < 0.2f)
    }

    @Test fun `living builds from the top down`() {
        val bands = pageLook(PageTransition.Living, PageRole.Enter, 0.4f).bands!!
        assertEquals(LIVING_BANDS, bands.size)
        for (i in 1 until bands.size) assertTrue("band $i drops further than the one above", bands[i] >= bands[i - 1])
    }

    @Test fun `springs overshoot only for the bouncy styles`() {
        assertTrue(pageSpring(PageTransition.Living).dampingRatio < pageSpring(PageTransition.DepthStack).dampingRatio)
    }
}
