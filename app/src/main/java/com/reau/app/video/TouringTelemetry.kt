package com.reau.app.video

import kotlin.math.roundToInt

/**
 * Pure formatting and alert rules for touring overlays on the Tripper Dash:
 * altitude/elevation, 8-point compass heading, trip timer, proactive rain alert, and break reminders.
 */
object TouringTelemetry {
    private const val METERS_TO_FEET = 3.28084
    private val COMPASS_LABELS = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

    /** Formats [altitudeMeters] in meters (`3,420 m`) or feet (`11,220 ft`). */
    fun formatAltitude(altitudeMeters: Double, imperial: Boolean = false): String {
        val value = if (imperial) (altitudeMeters * METERS_TO_FEET).roundToInt() else altitudeMeters.roundToInt()
        val unit = if (imperial) "ft" else "m"
        return "$value $unit"
    }

    /** Maps a bearing in degrees (any range) to an 8-point cardinal heading. */
    fun compassOf(bearingDegrees: Float): String {
        val normalized = ((bearingDegrees % 360f) + 360f) % 360f
        val idx = ((normalized + 22.5f) / 45f).toInt() % COMPASS_LABELS.size
        return COMPASS_LABELS[idx]
    }

    /** Formats a ride duration in milliseconds as `HH:MM` (or `M:SS` below one minute). */
    fun formatTripTimer(elapsedMs: Long): String {
        val totalSec = (elapsedMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0) "%d:%02d".format(java.util.Locale.US, hours, minutes) else "%02d:%02d".format(java.util.Locale.US, minutes, seconds)
    }

    /**
     * Evaluates whether a proactive rain alert banner/voice notice should fire from forecast buckets
     * (each pair is minutes ahead and precipitation probability 0..100).
     */
    fun rainAlertMinutesAhead(
        forecast: List<Pair<Int, Int>>,
        horizonMinutes: Int = 60,
        probabilityThreshold: Int = 60,
    ): Int? = forecast
        .filter { (mins, prob) -> mins in 1..horizonMinutes && prob >= probabilityThreshold }
        .minByOrNull { it.first }
        ?.first

    /**
     * Evaluates whether a rest/hydration break reminder is due after [intervalMinutes] of continuous riding
     * since [lastBreakAtMs].
     */
    fun isBreakDue(nowMs: Long, lastBreakAtMs: Long, intervalMinutes: Int): Boolean {
        if (intervalMinutes <= 0) return false
        return nowMs - lastBreakAtMs >= intervalMinutes * 60_000L
    }
}
