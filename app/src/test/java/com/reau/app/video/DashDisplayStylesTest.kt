package com.reau.app.video

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashDisplayStylesTest {
    @Test
    fun `clock and date formatting respect 12h 24h and seconds`() {
        val t = LocalTime.of(14, 5, 9)
        assertEquals("14:05", DashVisualStyle.formatClockText(t, use24h = true, showSeconds = false))
        assertEquals("14:05:09", DashVisualStyle.formatClockText(t, use24h = true, showSeconds = true))
        assertEquals("2:05 PM", DashVisualStyle.formatClockText(t, use24h = false, showSeconds = false))
        assertEquals("2:05:09 PM", DashVisualStyle.formatClockText(t, use24h = false, showSeconds = true))
        assertEquals("30 Dec", DashVisualStyle.formatDateText(LocalDate.of(2026, 12, 30)))
    }

    @Test
    fun `battery tint and overspeed warning evaluate cleanly`() {
        val base = DashVisualStyle.AccentLook.CYAN.argb
        assertEquals(base, DashVisualStyle.batteryColorArgb(null, base))
        assertEquals(base, DashVisualStyle.batteryColorArgb(65, base))
        assertEquals(DashVisualStyle.LOW_BATTERY_AMBER, DashVisualStyle.batteryColorArgb(18, base))
        assertEquals(DashVisualStyle.LOW_BATTERY_RED, DashVisualStyle.batteryColorArgb(8, base))
        assertFalse(DashVisualStyle.isOverspeed(90, 0))
        assertFalse(DashVisualStyle.isOverspeed(80, 80))
        assertTrue(DashVisualStyle.isOverspeed(85, 80))
    }

    @Test
    fun `dash theme presets and storage parsers round trip with safe fallbacks`() {
        for (theme in DashVisualStyle.DashTheme.entries) {
            assertEquals(theme, DashVisualStyle.DashTheme.fromStorage(theme.name))
        }
        assertEquals(DashVisualStyle.DashTheme.CUSTOM, DashVisualStyle.DashTheme.fromStorage("NOPE"))
        assertEquals(DashVisualStyle.ClockLook.CLASSIC, DashVisualStyle.ClockLook.fromStorage("NOPE"))
        assertEquals(DashVisualStyle.SpeedLook.OFF, DashVisualStyle.SpeedLook.fromStorage("NOPE"))
        assertEquals(DashVisualStyle.DashOpeningStyle.TEXT_ONLY, DashVisualStyle.DashOpeningStyle.fromStorage("NOPE"))
        assertEquals(10, DashVisualStyle.AccentLook.entries.size)
    }

    @Test
    fun `hud state layer detection and speed placement avoid clock collisions`() {
        assertFalse(DashVisualStyle.DashHudState().hasAnyLayer)
        assertTrue(DashVisualStyle.DashHudState(calibrationFrame = true).hasAnyLayer)
        assertTrue(DashVisualStyle.DashHudState(clockEnabled = true, clockSpot = DashVisualStyle.ClockSpot.TOP_CENTER).hasAnyLayer)
        assertFalse(DashVisualStyle.DashHudState(clockEnabled = true, clockSpot = DashVisualStyle.ClockSpot.HIDDEN).hasAnyLayer)
        assertTrue(DashVisualStyle.DashHudState(speedLook = DashVisualStyle.SpeedLook.RALLY_BAR).hasAnyLayer)

        val (leftX, _) = DashVisualStyle.speedPosition(DashVisualStyle.ClockSpot.TOP_RIGHT, 88, 40)
        val (rightX, _) = DashVisualStyle.speedPosition(DashVisualStyle.ClockSpot.TOP_LEFT, 88, 40)
        assertTrue("Speed moves left when clock is top-right", leftX < 200)
        assertTrue("Speed moves right when clock is top-left", rightX > 260)
    }
}
