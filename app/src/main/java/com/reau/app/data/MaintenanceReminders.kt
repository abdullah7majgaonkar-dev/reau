package com.reau.app.data

/**
 * Offline distance- and time-based maintenance & touring reminders (e.g., chain lube every 500 km,
 * fuel stop, hydration break, or periodic service). Stored strictly on-device with no backend.
 */
object MaintenanceReminders {
    enum class Kind { CHAIN_LUBE, FUEL_STOP, OIL_SERVICE, HYDRATION_BREAK, CUSTOM }

    data class Reminder(
        val id: String,
        val kind: Kind,
        val label: String,
        val intervalKm: Double? = null,
        val lastResetKm: Double = 0.0,
        val intervalMinutes: Int? = null,
        val lastResetMs: Long = 0L,
        val enabled: Boolean = true,
    )

    data class DueStatus(
        val reminder: Reminder,
        val remainingKm: Double?,
        val remainingMinutes: Int?,
        val due: Boolean,
    )

    /** Evaluates each enabled reminder against current [odometerKm] and [nowMs]. */
    fun evaluate(reminders: List<Reminder>, odometerKm: Double, nowMs: Long): List<DueStatus> =
        reminders.filter { it.enabled }.map { r ->
            val remKm = r.intervalKm?.let { it - (odometerKm - r.lastResetKm) }
            val remMin = r.intervalMinutes?.let { it - ((nowMs - r.lastResetMs) / 60_000L).toInt() }
            val isDue = (remKm != null && remKm <= 0.0) || (remMin != null && remMin <= 0)
            DueStatus(r, remKm, remMin, isDue)
        }

    /** Marks a reminder completed at [odometerKm] / [nowMs]. */
    fun markDone(reminder: Reminder, odometerKm: Double, nowMs: Long): Reminder =
        reminder.copy(lastResetKm = odometerKm, lastResetMs = nowMs)

    /** Default touring starter reminders for Himalayan 450 owners. */
    fun defaults(nowMs: Long = 0L): List<Reminder> = listOf(
        Reminder("chain", Kind.CHAIN_LUBE, "Chain lube", intervalKm = 500.0, lastResetKm = 0.0),
        Reminder("fuel", Kind.FUEL_STOP, "Fuel check", intervalKm = 300.0, lastResetKm = 0.0),
        Reminder("break", Kind.HYDRATION_BREAK, "Hydration break", intervalMinutes = 90, lastResetMs = nowMs),
    )
}
