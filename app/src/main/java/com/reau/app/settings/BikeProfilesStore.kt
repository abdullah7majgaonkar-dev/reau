package com.reau.app.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.reau.app.aa.JoystickProfile

/**
 * Persists [BikeProfiles] in its own preferences file so [SettingsStore]'s empty-file check
 * for new installs stays unaffected.
 */
class BikeProfilesStore(private val prefs: SharedPreferences) {
    fun load(): BikeProfiles {
        val raw = prefs.getString(KEY_DATA, null)
        val activeId = prefs.getString(KEY_ACTIVE, null)
        return BikeProfiles(BikeProfilesCodec.decode(raw), activeId)
    }

    fun save(profiles: BikeProfiles) {
        prefs.edit {
            putString(KEY_DATA, BikeProfilesCodec.encode(profiles.list()))
            val active = profiles.activeId
            if (active == null) remove(KEY_ACTIVE) else putString(KEY_ACTIVE, active)
        }
    }

    companion object {
        const val FILE = "reau_bike_profiles"
        private const val KEY_DATA = "profiles"
        private const val KEY_ACTIVE = "active_id"

        fun open(context: Context): BikeProfilesStore =
            BikeProfilesStore(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))
    }
}

/** Pure line-based codec for [BikeProfiles.Profile] lists (no Android dependency). */
internal object BikeProfilesCodec {
    private const val FIELD_SEP = "\t"
    private const val RECORD_SEP = "\n"

    fun encode(profiles: List<BikeProfiles.Profile>): String = profiles.joinToString(RECORD_SEP) { p ->
        listOf(
            clean(p.id),
            clean(p.name),
            p.tripperPod.toString(),
            SettingsBackup.encodeFit(p.navFit),
            SettingsBackup.encodeFit(p.appsFit),
            p.joystickProfile.name,
            clean(p.joystickPage),
            p.spokenAlerts.toString(),
            p.infoRing.toString(),
            p.podDistanceUnit.name,
        ).joinToString(FIELD_SEP)
    }

    fun decode(raw: String?): List<BikeProfiles.Profile> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence().mapNotNull(::decodeLine).take(BikeProfiles.MAX_PROFILES).toList()
    }

    @Suppress("ReturnCount")
    private fun decodeLine(line: String): BikeProfiles.Profile? {
        val parts = line.split(FIELD_SEP)
        if (parts.size != 10) return null
        val id = parts[0].trim().takeIf { it.isNotEmpty() } ?: return null
        val name = parts[1].trim().takeIf { it.isNotEmpty() } ?: return null
        val tripperPod = parts[2].toBooleanStrictOrNull() ?: return null
        val navFit = SettingsBackup.decodeFit(parts[3]) ?: return null
        val appsFit = SettingsBackup.decodeFit(parts[4]) ?: return null
        val joystickProfile = JoystickProfile.of(parts[5])
        val spokenAlerts = parts[7].toBooleanStrictOrNull() ?: return null
        val infoRing = parts[8].toBooleanStrictOrNull() ?: return null
        val unit = PodDistanceUnit.entries.firstOrNull { it.name == parts[9] } ?: PodDistanceUnit.AUTO
        return BikeProfiles.Profile(id, name, tripperPod, navFit, appsFit, joystickProfile, parts[6], spokenAlerts, infoRing, unit)
    }

    private fun clean(text: String): String = text.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ").replace("\r", " ")
}
