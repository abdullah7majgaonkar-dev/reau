package com.reau.app.video

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SemicircleMaskTest {
    @Test
    fun `upper corners outside arc are masked while center and bottom edges stay visible`() {
        val w = DashGlass.FRAME_W
        val h = DashGlass.FRAME_H
        // Top-left and top-right corners fall outside the curved glass.
        assertFalse(SemicircleMask.isInside(2.0, 2.0, w, h))
        assertFalse(SemicircleMask.isInside(w - 2.0, 2.0, w, h))
        // Top center, dead center, and full bottom edge stay visible.
        assertTrue(SemicircleMask.isInside(w / 2.0, 2.0, w, h))
        assertTrue(SemicircleMask.isInside(w / 2.0, h / 2.0, w, h))
        assertTrue(SemicircleMask.isInside(1.0, h - 1.0, w, h))
        assertTrue(SemicircleMask.isInside(w - 1.0, h - 1.0, w, h))
    }

    @Test
    fun `handles padded 528x304 video frame cleanly`() {
        assertFalse(SemicircleMask.isInside(1.0, 1.0, 528, 304))
        assertFalse(SemicircleMask.isInside(527.0, 1.0, 528, 304))
        assertTrue(SemicircleMask.isInside(264.0, 152.0, 528, 304))
        assertTrue(SemicircleMask.isInside(1.0, 303.0, 528, 304))
        assertTrue(SemicircleMask.isInside(527.0, 303.0, 528, 304))
    }

    @Test
    fun `semicircleDisplay expands default rectangular fit to full-bleed dome and triggers refit`() {
        val rect = com.reau.app.settings.REauSettings(semicircleDisplay = false)
        val semi = rect.copy(semicircleDisplay = true)
        assertTrue(rect.mapping.dest.w < semi.mapping.dest.w)
        assertTrue(rect.mapping.dest.h < semi.mapping.dest.h)
        assertTrue(semi.mapping.dest.w == semi.frameSize.width)
        assertTrue(semi.mapping.dest.h == semi.frameSize.height)
        assertTrue(rect.refitNeeded(semi))
    }
}
