package com.reau.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Opt-in, local-only ride statistics tracker and GPX 1.1 exporter.
 * Stores points strictly in memory until the rider exports or discards the track (no cloud upload).
 */
class GpxRecorder(private val maxPoints: Int = DEFAULT_MAX_POINTS) {
    data class TrackPoint(
        val lat: Double,
        val lon: Double,
        val altitudeMeters: Double?,
        val speedMps: Float,
        val timestampMs: Long,
    )

    data class Stats(
        val pointCount: Int,
        val distanceMeters: Double,
        val durationMs: Long,
        val movingTimeMs: Long,
        val maxSpeedKmh: Double,
        val avgSpeedKmh: Double,
        val elevationGainMeters: Double,
        val maxAltitudeMeters: Double?,
    )

    private val points = ArrayList<TrackPoint>()

    fun clear() = points.clear()

    /** Appends a GPS fix if valid and within [maxPoints]. Returns true when accepted. */
    fun addPoint(point: TrackPoint): Boolean {
        if (points.size >= maxPoints) return false
        if (point.lat !in -90.0..90.0 || point.lon !in -180.0..180.0) return false
        points += point
        return true
    }

    fun stats(): Stats {
        if (points.isEmpty()) return Stats(0, 0.0, 0L, 0L, 0.0, 0.0, 0.0, null)
        var distance = 0.0
        var movingMs = 0L
        var maxSpeedMps = points.first().speedMps.toDouble().coerceAtLeast(0.0)
        var gain = 0.0
        var maxAlt: Double? = points.first().altitudeMeters
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val cur = points[i]
            val segDist = haversineMeters(prev.lat, prev.lon, cur.lat, cur.lon)
            distance += segDist
            val dt = (cur.timestampMs - prev.timestampMs).coerceAtLeast(0L)
            if (cur.speedMps >= MOVING_SPEED_MPS || (dt > 0L && segDist / (dt / 1000.0) >= MOVING_SPEED_MPS)) {
                movingMs += dt
            }
            if (cur.speedMps > maxSpeedMps) maxSpeedMps = cur.speedMps.toDouble()
            val curAlt = cur.altitudeMeters
            val prevAlt = prev.altitudeMeters
            if (curAlt != null) {
                if (maxAlt == null || curAlt > maxAlt) maxAlt = curAlt
                if (prevAlt != null && curAlt - prevAlt > MIN_ELEVATION_STEP_M) gain += (curAlt - prevAlt)
            }
        }
        val duration = (points.last().timestampMs - points.first().timestampMs).coerceAtLeast(0L)
        val avgKmh = if (duration > 0L) (distance / (duration / 1000.0)) * 3.6 else 0.0
        return Stats(
            pointCount = points.size,
            distanceMeters = distance,
            durationMs = duration,
            movingTimeMs = movingMs,
            maxSpeedKmh = maxSpeedMps * 3.6,
            avgSpeedKmh = avgKmh,
            elevationGainMeters = gain,
            maxAltitudeMeters = maxAlt,
        )
    }

    /** Serializes the recorded track as GPX 1.1 XML with [trackName]. */
    fun toGpx(trackName: String): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val safeName = xmlEscape(trackName.trim().ifEmpty { "REau Ride" })
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<gpx version="1.1" creator="REau" xmlns="http://www.topografix.com/GPX/1/1">""")
            appendLine("  <trk>")
            appendLine("    <name>$safeName</name>")
            appendLine("    <trkseg>")
            for (pt in points) {
                val latStr = "%.6f".format(Locale.US, pt.lat)
                val lonStr = "%.6f".format(Locale.US, pt.lon)
                appendLine("""      <trkpt lat="$latStr" lon="$lonStr">""")
                pt.altitudeMeters?.let { appendLine("        <ele>${"%.1f".format(Locale.US, it)}</ele>") }
                appendLine("        <time>${iso.format(Date(pt.timestampMs))}</time>")
                appendLine("      </trkpt>")
            }
            appendLine("    </trkseg>")
            appendLine("  </trk>")
            appendLine("</gpx>")
        }
    }

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    companion object {
        const val DEFAULT_MAX_POINTS = 20_000
        private const val EARTH_RADIUS_M = 6_371_000.0
        private const val MOVING_SPEED_MPS = 0.8f
        private const val MIN_ELEVATION_STEP_M = 1.5

        fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)
            val a = sin(dLat / 2) * sin(dLat / 2) + cos(rLat1) * cos(rLat2) * sin(dLon / 2) * sin(dLon / 2)
            return EARTH_RADIUS_M * 2 * atan2(sqrt(a), sqrt(1 - a))
        }
    }
}
