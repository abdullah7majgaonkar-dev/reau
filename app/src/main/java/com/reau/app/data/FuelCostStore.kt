@file:Suppress("ReturnCount")

package com.reau.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.util.Locale

/**
 * Local-only fuel fill, mileage (km/L), and ride-cost tracker with CSV export.
 */
object FuelCostTracker {
    data class Entry(
        val id: String,
        val dateIso: String,
        val odometerKm: Double,
        val liters: Double,
        val totalCost: Double,
        val note: String = "",
    )

    data class Summary(
        val fillCount: Int,
        val totalDistanceKm: Double,
        val totalLiters: Double,
        val totalCost: Double,
        val avgKmPerLiter: Double?,
        val costPerKm: Double?,
        val monthCost: Double,
    )

    private const val MAX_ENTRIES = 200
    private const val SEP = "|"

    fun summarize(entries: List<Entry>, currentMonthPrefix: String): Summary {
        val sorted = entries.sortedBy { it.odometerKm }
        val totalCost = sorted.sumOf { it.totalCost.coerceAtLeast(0.0) }
        val totalLiters = sorted.sumOf { it.liters.coerceAtLeast(0.0) }
        val monthCost = sorted.filter { it.dateIso.startsWith(currentMonthPrefix) }.sumOf { it.totalCost.coerceAtLeast(0.0) }
        val distance = if (sorted.size >= 2) {
            (sorted.last().odometerKm - sorted.first().odometerKm).coerceAtLeast(0.0)
        } else {
            0.0
        }
        val litersUsed = if (sorted.size >= 2) {
            sorted.drop(1).sumOf { it.liters.coerceAtLeast(0.0) }
        } else {
            0.0
        }
        val kmPerL = if (distance > 0.0 && litersUsed > 0.0) distance / litersUsed else null
        val costPerKm = if (distance > 0.0) totalCost / distance else null
        return Summary(sorted.size, distance, totalLiters, totalCost, kmPerL, costPerKm, monthCost)
    }

    fun toCsv(entries: List<Entry>): String = buildString {
        appendLine("date,odometer_km,liters,total_cost,note")
        for (e in entries.sortedBy { it.dateIso }) {
            append(csvCell(e.dateIso)).append(',')
            append(String.format(Locale.US, "%.1f", e.odometerKm)).append(',')
            append(String.format(Locale.US, "%.2f", e.liters)).append(',')
            append(String.format(Locale.US, "%.2f", e.totalCost)).append(',')
            appendLine(csvCell(e.note))
        }
    }.trimEnd()

    fun encode(entries: List<Entry>): String =
        entries.takeLast(MAX_ENTRIES).joinToString("\n") { e ->
            listOf(
                clean(e.id),
                clean(e.dateIso),
                e.odometerKm.toString(),
                e.liters.toString(),
                e.totalCost.toString(),
                clean(e.note),
            ).joinToString(SEP)
        }

    fun decode(raw: String?): List<Entry> =
        raw.orEmpty().lineSequence().mapNotNull(::decodeLine).take(MAX_ENTRIES).toList()

    private fun decodeLine(line: String): Entry? {
        val parts = line.split(SEP)
        if (parts.size < 6) return null
        val odo = parts[2].toDoubleOrNull() ?: return null
        val liters = parts[3].toDoubleOrNull() ?: return null
        val cost = parts[4].toDoubleOrNull() ?: return null
        return Entry(parts[0], parts[1], odo, liters, cost, parts[5])
    }

    private fun clean(s: String): String = s.replace(SEP, " ").replace('\n', ' ').replace('\r', ' ').trim()

    private fun csvCell(s: String): String {
        val escaped = s.replace("\"", "\"\"")
        return if (escaped.any { it == ',' || it == '"' || it == '\n' }) "\"$escaped\"" else escaped
    }
}

class FuelCostStore(private val prefs: SharedPreferences) {
    fun load(): List<FuelCostTracker.Entry> = FuelCostTracker.decode(prefs.getString(KEY_ENTRIES, null))

    fun save(entries: List<FuelCostTracker.Entry>) {
        prefs.edit { putString(KEY_ENTRIES, FuelCostTracker.encode(entries)) }
    }

    companion object {
        private const val FILE = "reau_fuel_cost"
        private const val KEY_ENTRIES = "entries"

        fun open(context: Context): FuelCostStore =
            FuelCostStore(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))
    }
}
