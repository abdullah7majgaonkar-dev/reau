package com.reau.app.weather

/**
 * Pure evaluator over hourly Open-Meteo precipitation forecasts to warn the rider before riding
 * into rain. Reuses REau's existing weather data flow (no extra API keys or background tracking).
 */
object RainSoonChecker {
    enum class Level { DRY, LIGHT_SOON, HEAVY_SOON, RAINING_NOW }

    data class HourSlot(
        val minutesFromNow: Int,
        val probabilityPct: Int,
        val precipMmPerHour: Double,
    )

    data class Alert(
        val level: Level,
        val inMinutes: Int?,
        val precipMmPerHour: Double,
        val probabilityPct: Int,
    )

    private const val HEAVY_MM = 2.5
    private const val LIGHT_MM = 0.2
    private const val MIN_PROB_PCT = 40
    private const val LOOKAHEAD_MIN = 180

    fun evaluate(slots: List<HourSlot>): Alert {
        val upcoming = slots.filter { it.minutesFromNow in 0..LOOKAHEAD_MIN }.sortedBy { it.minutesFromNow }
        val wet = upcoming.firstOrNull { it.precipMmPerHour >= LIGHT_MM || it.probabilityPct >= MIN_PROB_PCT }
        return if (wet == null) {
            Alert(Level.DRY, null, 0.0, 0)
        } else {
            val level = when {
                wet.minutesFromNow <= 15 && wet.precipMmPerHour >= LIGHT_MM -> Level.RAINING_NOW
                wet.precipMmPerHour >= HEAVY_MM -> Level.HEAVY_SOON
                else -> Level.LIGHT_SOON
            }
            Alert(level, wet.minutesFromNow, wet.precipMmPerHour, wet.probabilityPct)
        }
    }
}
