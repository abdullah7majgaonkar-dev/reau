package com.reau.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Persists offline [MaintenanceReminders] and optional local trip odometer in its own
 * preferences file (zero network or cloud backup).
 */
class MaintenanceRemindersStore(private val prefs: SharedPreferences) {
    fun load(nowMs: Long = System.currentTimeMillis()): List<MaintenanceReminders.Reminder> {
        val raw = prefs.getString(KEY_REMINDERS, null) ?: return MaintenanceReminders.defaults(nowMs)
        return MaintenanceRemindersCodec.decode(raw).ifEmpty { MaintenanceReminders.defaults(nowMs) }
    }

    fun save(reminders: List<MaintenanceReminders.Reminder>) {
        prefs.edit { putString(KEY_REMINDERS, MaintenanceRemindersCodec.encode(reminders)) }
    }

    fun loadOdometerKm(): Double = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_ODOMETER_BITS, 0L)).coerceAtLeast(0.0)

    fun saveOdometerKm(km: Double) {
        prefs.edit { putLong(KEY_ODOMETER_BITS, java.lang.Double.doubleToRawLongBits(km.coerceAtLeast(0.0))) }
    }

    companion object {
        const val FILE = "reau_maintenance_reminders"
        private const val KEY_REMINDERS = "reminders"
        private const val KEY_ODOMETER_BITS = "odometer_bits"

        fun open(context: Context): MaintenanceRemindersStore =
            MaintenanceRemindersStore(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))
    }
}

/** Pure line-based codec for [MaintenanceReminders.Reminder] lists. */
internal object MaintenanceRemindersCodec {
    private const val FIELD_SEP = "\t"
    private const val RECORD_SEP = "\n"

    fun encode(reminders: List<MaintenanceReminders.Reminder>): String = reminders.joinToString(RECORD_SEP) { r ->
        listOf(
            clean(r.id),
            r.kind.name,
            clean(r.label),
            r.intervalKm?.toString().orEmpty(),
            r.lastResetKm.toString(),
            r.intervalMinutes?.toString().orEmpty(),
            r.lastResetMs.toString(),
            r.enabled.toString(),
        ).joinToString(FIELD_SEP)
    }

    fun decode(raw: String?): List<MaintenanceReminders.Reminder> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence().mapNotNull(::decodeLine).toList()
    }

    @Suppress("ReturnCount")
    private fun decodeLine(line: String): MaintenanceReminders.Reminder? {
        val parts = line.split(FIELD_SEP)
        if (parts.size != 8) return null
        val id = parts[0].trim().takeIf { it.isNotEmpty() } ?: return null
        val kind = MaintenanceReminders.Kind.entries.firstOrNull { it.name == parts[1] } ?: MaintenanceReminders.Kind.CUSTOM
        val label = parts[2].trim().takeIf { it.isNotEmpty() } ?: return null
        val intervalKm = parts[3].toDoubleOrNull()
        val lastResetKm = parts[4].toDoubleOrNull() ?: 0.0
        val intervalMin = parts[5].toIntOrNull()
        val lastResetMs = parts[6].toLongOrNull() ?: 0L
        val enabled = parts[7].toBooleanStrictOrNull() ?: true
        return MaintenanceReminders.Reminder(id, kind, label, intervalKm, lastResetKm, intervalMin, lastResetMs, enabled)
    }

    private fun clean(text: String): String = text.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ").replace("\r", " ")
}
