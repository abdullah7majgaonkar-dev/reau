@file:Suppress("ReturnCount")

package com.reau.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Local ride history store persisting saved ride summaries (distance, duration, speed, climb, GPX file).
 */
object RideHistory {
    data class Ride(
        val id: String,
        val title: String,
        val dateIso: String,
        val distanceKm: Double,
        val durationMin: Int,
        val avgSpeedKmh: Double,
        val maxSpeedKmh: Double,
        val elevationGainM: Int,
        val gpxFileName: String = "",
    )

    private const val MAX_RIDES = 100
    private const val SEP = "|"

    fun encode(rides: List<Ride>): String =
        rides.takeLast(MAX_RIDES).joinToString("\n") { r ->
            listOf(
                clean(r.id),
                clean(r.title),
                clean(r.dateIso),
                r.distanceKm.toString(),
                r.durationMin.toString(),
                r.avgSpeedKmh.toString(),
                r.maxSpeedKmh.toString(),
                r.elevationGainM.toString(),
                clean(r.gpxFileName),
            ).joinToString(SEP)
        }

    fun decode(raw: String?): List<Ride> =
        raw.orEmpty().lineSequence().mapNotNull(::decodeLine).take(MAX_RIDES).toList()

    private fun decodeLine(line: String): Ride? {
        val parts = line.split(SEP)
        if (parts.size < 9) return null
        val dist = parts[3].toDoubleOrNull() ?: return null
        val dur = parts[4].toIntOrNull() ?: return null
        val avg = parts[5].toDoubleOrNull() ?: return null
        val max = parts[6].toDoubleOrNull() ?: return null
        val elev = parts[7].toIntOrNull() ?: return null
        return Ride(parts[0], parts[1], parts[2], dist, dur, avg, max, elev, parts[8])
    }

    private fun clean(s: String): String = s.replace(SEP, " ").replace('\n', ' ').replace('\r', ' ').trim()
}

class RideHistoryStore(private val prefs: SharedPreferences) {
    fun load(): List<RideHistory.Ride> = RideHistory.decode(prefs.getString(KEY_RIDES, null))

    fun save(rides: List<RideHistory.Ride>) {
        prefs.edit { putString(KEY_RIDES, RideHistory.encode(rides)) }
    }

    companion object {
        private const val FILE = "reau_ride_history"
        private const val KEY_RIDES = "rides"

        fun open(context: Context): RideHistoryStore =
            RideHistoryStore(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))
    }
}
