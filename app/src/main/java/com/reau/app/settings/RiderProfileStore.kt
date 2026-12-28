@file:Suppress("ReturnCount")

package com.reau.app.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Local-only rider profile, medical/ICE card, motorcycle details, and document expiry wallet.
 * Never exported into [SettingsBackup] or [com.reau.app.data.BugReportFormatter].
 */
object RiderProfile {
    enum class BloodGroup(val label: String) {
        UNKNOWN("Unknown"),
        A_POS("A+"),
        A_NEG("A-"),
        B_POS("B+"),
        B_NEG("B-"),
        AB_POS("AB+"),
        AB_NEG("AB-"),
        O_POS("O+"),
        O_NEG("O-"),
        ;

        companion object {
            fun fromStorage(raw: String?): BloodGroup = entries.firstOrNull { it.name == raw } ?: UNKNOWN
        }
    }

    enum class PaperKind { RC, INSURANCE, PUC, LICENSE, ROADSIDE }

    enum class DueState { NONE, OK, DUE_SOON, EXPIRED }

    data class Paper(
        val kind: PaperKind,
        val reference: String = "",
        val expiryIso: String = "",
    )

    data class Profile(
        val bikeModel: String = "Himalayan 450",
        val plateLabel: String = "",
        val odometerKm: Int = 0,
        val nextServiceKm: Int = 0,
        val bloodGroup: BloodGroup = BloodGroup.UNKNOWN,
        val emergencyName: String = "",
        val emergencyPhone: String = "",
        val medicalNotes: String = "",
        val papers: List<Paper> = PaperKind.entries.map { Paper(it) },
    )

    const val DUE_SOON_DAYS = 30L
    const val DIGILOCKER_PACKAGE = "com.digilocker.android"
    const val MPARIVAHAN_PACKAGE = "com.nic.mparivahan"
    private const val MAX_FIELD = 64
    private const val MAX_NOTES = 180

    fun sanitize(text: String?, maxLen: Int = MAX_FIELD): String =
        text.orEmpty().replace('\n', ' ').replace('\r', ' ').replace('|', ' ').trim().take(maxLen)

    /** Evaluates expiry status relative to [today]; blank or invalid dates return [DueState.NONE]. */
    fun dueState(expiryIso: String, today: LocalDate = LocalDate.now()): DueState {
        val parsed = parseDate(expiryIso) ?: return DueState.NONE
        val days = ChronoUnit.DAYS.between(today, parsed)
        return when {
            days < 0 -> DueState.EXPIRED
            days <= DUE_SOON_DAYS -> DueState.DUE_SOON
            else -> DueState.OK
        }
    }

    /** Days remaining until expiry (negative if overdue); null if date is blank or invalid. */
    fun daysUntil(expiryIso: String, today: LocalDate = LocalDate.now()): Long? =
        parseDate(expiryIso)?.let { ChronoUnit.DAYS.between(today, it) }

    fun encodePapers(papers: List<Paper>): String =
        papers.joinToString("\n") { p -> "${p.kind.name}|${sanitize(p.reference)}|${sanitize(p.expiryIso, 16)}" }

    fun decodePapers(raw: String?): List<Paper> {
        val byKind = LinkedHashMap<PaperKind, Paper>()
        PaperKind.entries.forEach { byKind[it] = Paper(it) }
        raw.orEmpty().lineSequence().forEach { line ->
            val parts = line.split('|')
            val kind = PaperKind.entries.firstOrNull { it.name == parts.firstOrNull() }
            if (kind != null && parts.size >= 3) {
                byKind[kind] = Paper(kind, sanitize(parts[1]), sanitize(parts[2], 16))
            }
        }
        return byKind.values.toList()
    }

    fun normalize(profile: Profile): Profile = profile.copy(
        bikeModel = sanitize(profile.bikeModel).ifBlank { "Himalayan 450" },
        plateLabel = sanitize(profile.plateLabel, 24),
        odometerKm = profile.odometerKm.coerceAtLeast(0),
        nextServiceKm = profile.nextServiceKm.coerceAtLeast(0),
        emergencyName = sanitize(profile.emergencyName),
        emergencyPhone = sanitize(profile.emergencyPhone, 24),
        medicalNotes = sanitize(profile.medicalNotes, MAX_NOTES),
        papers = decodePapers(encodePapers(profile.papers)),
    )

    private fun parseDate(iso: String): LocalDate? =
        runCatching { if (iso.isBlank()) null else LocalDate.parse(iso.trim()) }.getOrNull()
}

class RiderProfileStore(private val prefs: SharedPreferences) {
    fun load(): RiderProfile.Profile = RiderProfile.normalize(
        RiderProfile.Profile(
            bikeModel = prefs.getString(KEY_BIKE_MODEL, "Himalayan 450").orEmpty(),
            plateLabel = prefs.getString(KEY_PLATE, "").orEmpty(),
            odometerKm = prefs.getInt(KEY_ODO, 0),
            nextServiceKm = prefs.getInt(KEY_NEXT_SERVICE, 0),
            bloodGroup = RiderProfile.BloodGroup.fromStorage(prefs.getString(KEY_BLOOD, null)),
            emergencyName = prefs.getString(KEY_ICE_NAME, "").orEmpty(),
            emergencyPhone = prefs.getString(KEY_ICE_PHONE, "").orEmpty(),
            medicalNotes = prefs.getString(KEY_NOTES, "").orEmpty(),
            papers = RiderProfile.decodePapers(prefs.getString(KEY_PAPERS, null)),
        ),
    )

    fun save(profile: RiderProfile.Profile) {
        val clean = RiderProfile.normalize(profile)
        prefs.edit {
            putString(KEY_BIKE_MODEL, clean.bikeModel)
            putString(KEY_PLATE, clean.plateLabel)
            putInt(KEY_ODO, clean.odometerKm)
            putInt(KEY_NEXT_SERVICE, clean.nextServiceKm)
            putString(KEY_BLOOD, clean.bloodGroup.name)
            putString(KEY_ICE_NAME, clean.emergencyName)
            putString(KEY_ICE_PHONE, clean.emergencyPhone)
            putString(KEY_NOTES, clean.medicalNotes)
            putString(KEY_PAPERS, RiderProfile.encodePapers(clean.papers))
        }
    }

    companion object {
        private const val FILE = "reau_rider_profile"
        private const val KEY_BIKE_MODEL = "bike_model"
        private const val KEY_PLATE = "plate_label"
        private const val KEY_ODO = "odometer_km"
        private const val KEY_NEXT_SERVICE = "next_service_km"
        private const val KEY_BLOOD = "blood_group"
        private const val KEY_ICE_NAME = "ice_name"
        private const val KEY_ICE_PHONE = "ice_phone"
        private const val KEY_NOTES = "medical_notes"
        private const val KEY_PAPERS = "papers"

        fun open(context: Context): RiderProfileStore =
            RiderProfileStore(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))
    }
}
