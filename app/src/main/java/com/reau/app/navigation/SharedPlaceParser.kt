@file:Suppress("ReturnCount")

package com.reau.app.navigation

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Pure parser and local store for links/places shared into REau from Google Maps or other apps.
 */
object SharedPlaceParser {
    data class Destination(
        val id: String,
        val label: String,
        val targetUri: String,
        val savedDateIso: String,
    )

    private val GEO_URI = Regex("""^geo:(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)(?:\?q=([^&]+))?""")
    private val URL_RE = Regex("""https?://\S+""")
    private const val MAX_ITEMS = 30
    private const val SEP = "|"

    fun parse(sharedText: String?, id: String, dateIso: String): Destination? {
        val raw = sharedText?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val geo = GEO_URI.find(raw)
        if (geo != null) {
            val coords = "${geo.groupValues[1]},${geo.groupValues[2]}"
            val label = geo.groupValues[3].ifBlank { coords }.replace('+', ' ')
            return Destination(id, clean(label), raw, dateIso)
        }
        val url = URL_RE.find(raw)?.value
        return if (url != null) {
            val before = raw.substringBefore(url).trim().trimEnd('-', ':')
            val label = before.ifBlank { "Shared location" }.take(60)
            Destination(id, clean(label), url, dateIso)
        } else {
            val label = raw.take(60)
            Destination(id, clean(label), "geo:0,0?q=${label.replace(' ', '+')}", dateIso)
        }
    }

    fun encode(items: List<Destination>): String =
        items.takeLast(MAX_ITEMS).joinToString("\n") { d ->
            listOf(clean(d.id), clean(d.label), clean(d.targetUri), clean(d.savedDateIso)).joinToString(SEP)
        }

    fun decode(raw: String?): List<Destination> =
        raw.orEmpty().lineSequence().mapNotNull(::decodeLine).take(MAX_ITEMS).toList()

    private fun decodeLine(line: String): Destination? {
        val parts = line.split(SEP)
        if (parts.size < 4 || parts[2].isBlank()) return null
        return Destination(parts[0], parts[1], parts[2], parts[3])
    }

    private fun clean(s: String): String = s.replace(SEP, " ").replace('\n', ' ').replace('\r', ' ').trim()
}

class SharedPlacesStore(private val prefs: SharedPreferences) {
    fun load(): List<SharedPlaceParser.Destination> =
        SharedPlaceParser.decode(prefs.getString(KEY_PLACES, null))

    fun add(destination: SharedPlaceParser.Destination) {
        val next = (load().filterNot { it.targetUri == destination.targetUri } + destination).takeLast(30)
        prefs.edit { putString(KEY_PLACES, SharedPlaceParser.encode(next)) }
    }

    fun remove(id: String) {
        val next = load().filterNot { it.id == id }
        prefs.edit { putString(KEY_PLACES, SharedPlaceParser.encode(next)) }
    }

    companion object {
        private const val FILE = "reau_shared_places"
        private const val KEY_PLACES = "places"

        fun open(context: Context): SharedPlacesStore =
            SharedPlacesStore(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))

        fun captureIntent(context: Context, intent: android.content.Intent?): Boolean {
            if (intent?.action != android.content.Intent.ACTION_SEND || intent.type?.startsWith("text/") != true) return false
            val text = intent.getStringExtra(android.content.Intent.EXTRA_TEXT)
            val now = System.currentTimeMillis()
            val today = java.time.LocalDate.now().toString()
            val dest = SharedPlaceParser.parse(text, id = "place_$now", dateIso = today) ?: return false
            open(context).add(dest)
            intent.removeExtra(android.content.Intent.EXTRA_TEXT)
            return true
        }
    }
}
