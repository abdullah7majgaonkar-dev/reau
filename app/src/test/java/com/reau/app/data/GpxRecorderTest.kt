package com.reau.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GpxRecorderTest {
    @Test
    fun `computes distance, elevation gain, speed stats, and GPX xml`() {
        val recorder = GpxRecorder()
        assertFalse(recorder.addPoint(GpxRecorder.TrackPoint(99.0, 0.0, 0.0, 0f, 0L)))
        assertTrue(recorder.addPoint(GpxRecorder.TrackPoint(32.243, 77.189, 2050.0, 10f, 1_000L)))
        assertTrue(recorder.addPoint(GpxRecorder.TrackPoint(32.253, 77.189, 2100.0, 12f, 101_000L)))

        val stats = recorder.stats()
        assertEquals(2, stats.pointCount)
        assertTrue(stats.distanceMeters > 1000.0 && stats.distanceMeters < 1200.0)
        assertEquals(50.0, stats.elevationGainMeters, 0.01)
        assertEquals(2100.0, stats.maxAltitudeMeters ?: 0.0, 0.01)
        assertEquals(43.2, stats.maxSpeedKmh, 0.2)

        val gpx = recorder.toGpx("Manali & Solang")
        assertTrue(gpx.contains("<gpx version=\"1.1\""))
        assertTrue(gpx.contains("Manali &amp; Solang"))
        assertTrue(gpx.contains("<ele>2050.0</ele>"))
        assertTrue(gpx.contains("<trkpt"))
    }
}
