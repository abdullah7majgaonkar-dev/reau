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
    fun `OPTIMIZED and WIDE reflow Android Auto inside safe semicircle without clipping options`() {
        val base = com.reau.app.settings.REauSettings(marginW = 20, marginH = 10)
        val opt = base.copy(semicircleMode = com.reau.app.settings.SemicircleMode.OPTIMIZED)
        val wide = base.copy(semicircleMode = com.reau.app.settings.SemicircleMode.WIDE)
        val full = base.copy(semicircleMode = com.reau.app.settings.SemicircleMode.FULL_DOME)

        // OFF preserves manual margins untouched.
        assertTrue(base.effectiveMargins.marginW == 20 && base.effectiveMargins.marginH == 10)

        // OPTIMIZED and WIDE announce native AA margins so AA reflows all controls cleanly.
        assertTrue(opt.aaConfig.margins.marginW == 0 && opt.aaConfig.margins.marginH == 60)
        assertTrue(wide.aaConfig.margins.marginW == 0 && wide.aaConfig.margins.marginH == 100)
        assertTrue(opt.mapping.dest.w > base.copy(marginW = 0, marginH = 0).mapping.dest.w)
        assertTrue(wide.mapping.dest.w > opt.mapping.dest.w)

        // All 4 corners of OPTIMIZED and WIDE sit completely inside DashGlass (zero clipping).
        for (mode in listOf(com.reau.app.settings.SemicircleMode.OPTIMIZED, com.reau.app.settings.SemicircleMode.WIDE)) {
            val m = base.copy(videoFrame = com.reau.app.dash.DashConfig.FULL_FRAME.id, semicircleMode = mode).mapping.dest
            assertTrue(DashGlass.isVisible(m.x + 0.5, m.y + 0.5))
            assertTrue(DashGlass.isVisible(m.right - 0.5, m.y + 0.5))
            assertTrue(DashGlass.isVisible(m.x + 0.5, m.bottom - 0.5))
            assertTrue(DashGlass.isVisible(m.right - 0.5, m.bottom - 0.5))
        }

        // FULL_DOME fills the full composed video frame edge-to-edge.
        assertTrue(full.mapping.dest.w == full.frameSize.width)
        assertTrue(full.mapping.dest.h == full.frameSize.height)

        // Switching to OPTIMIZED restarts AA session so AA immediately reflows its layout.
        assertTrue(
            com.reau.app.service.LiveTuning.Step.NEW_ANDROID_AUTO_SESSION in
                com.reau.app.service.LiveTuning.steps(base, opt),
        )
    }

    @Test
    fun `legacy semicircleDisplay flag migrates cleanly to OPTIMIZED mode`() {
        assertTrue(
            com.reau.app.settings.SemicircleMode.fromStorage(null, legacyEnabled = true) ==
                com.reau.app.settings.SemicircleMode.OPTIMIZED,
        )
        assertTrue(
            com.reau.app.settings.SemicircleMode.fromStorage(null, legacyEnabled = false) ==
                com.reau.app.settings.SemicircleMode.OFF,
        )
        assertTrue(
            com.reau.app.settings.SemicircleMode.fromStorage("WIDE", legacyEnabled = false) ==
                com.reau.app.settings.SemicircleMode.WIDE,
        )
    }
}
