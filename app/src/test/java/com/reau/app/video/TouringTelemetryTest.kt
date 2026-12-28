package com.reau.app.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TouringTelemetryTest {
    @Test
    fun `formats altitude, compass heading, and trip timer`() {
        assertEquals("3420 m", TouringTelemetry.formatAltitude(3420.2, imperial = false))
        assertEquals("3281 ft", TouringTelemetry.formatAltitude(1000.0, imperial = true))
        assertEquals("N", TouringTelemetry.compassOf(359f))
        assertEquals("E", TouringTelemetry.compassOf(92f))
        assertEquals("SW", TouringTelemetry.compassOf(-135f))
        assertEquals("05:12", TouringTelemetry.formatTripTimer(312_000L))
        assertEquals("2:05", TouringTelemetry.formatTripTimer(7_500_000L))
    }

    @Test
    fun `rainAlertMinutesAhead and isBreakDue follow thresholds cleanly`() {
        val buckets = listOf(15 to 20, 35 to 75, 55 to 90, 90 to 100)
        assertEquals(35, TouringTelemetry.rainAlertMinutesAhead(buckets))
        assertNull(TouringTelemetry.rainAlertMinutesAhead(listOf(20 to 30, 80 to 90)))
        assertFalse(TouringTelemetry.isBreakDue(nowMs = 60_000L, lastBreakAtMs = 0L, intervalMinutes = 90))
        assertTrue(TouringTelemetry.isBreakDue(nowMs = 5_400_000L, lastBreakAtMs = 0L, intervalMinutes = 90))
        assertFalse(TouringTelemetry.isBreakDue(nowMs = 99_999_999L, lastBreakAtMs = 0L, intervalMinutes = 0))
    }
}
