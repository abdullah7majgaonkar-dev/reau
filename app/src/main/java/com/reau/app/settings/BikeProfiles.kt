package com.reau.app.settings

import com.reau.app.aa.JoystickProfile

/**
 * Pure manager for named multi-bike or riding-style presets (e.g., "Himalayan 450 Touring",
 * "City Commute", "Tripper Pod"). Stores non-credential tuning snapshots safely with capped size.
 */
class BikeProfiles(profiles: List<Profile> = emptyList(), activeId: String? = null) {
    data class Profile(
        val id: String,
        val name: String,
        val tripperPod: Boolean,
        val navFit: FitParams,
        val appsFit: FitParams,
        val joystickProfile: JoystickProfile,
        val joystickPage: String,
        val spokenAlerts: Boolean,
        val infoRing: Boolean,
        val podDistanceUnit: PodDistanceUnit = PodDistanceUnit.AUTO,
    ) {
        /** Applies this profile's display, panel, joystick, and alert choices over [base]. */
        fun applyTo(base: REauSettings): REauSettings = base.copy(
            tripperPod = tripperPod,
            navFit = navFit,
            fit = appsFit.fit,
            cropPercent = appsFit.cropPercent,
            cropX = appsFit.cropX,
            cropY = appsFit.cropY,
            moveX = appsFit.moveX,
            moveY = appsFit.moveY,
            zoom = appsFit.zoom,
            cover = appsFit.cover,
            joystickProfile = joystickProfile,
            joystick = joystickPage,
            spokenAlerts = spokenAlerts,
            infoRing = infoRing,
            podDistanceUnit = podDistanceUnit,
        ).sanitized()
    }

    private val items: MutableList<Profile> = profiles.take(MAX_PROFILES).toMutableList()
    var activeId: String? = activeId?.takeIf { id -> items.any { it.id == id } }
        private set

    fun list(): List<Profile> = items.toList()

    fun active(): Profile? = activeId?.let { id -> items.firstOrNull { it.id == id } }

    /** Saves or updates a profile; refuses empty names/IDs or exceeding [MAX_PROFILES] on new additions. */
    fun save(profile: Profile): Boolean {
        val cleanId = profile.id.trim().take(MAX_ID_LEN)
        val cleanName = profile.name.trim().take(MAX_NAME_LEN)
        val existingIdx = items.indexOfFirst { it.id == cleanId }
        return when {
            cleanId.isEmpty() || cleanName.isEmpty() -> false
            existingIdx >= 0 -> {
                items[existingIdx] = profile.copy(id = cleanId, name = cleanName)
                true
            }
            items.size >= MAX_PROFILES -> false
            else -> {
                items += profile.copy(id = cleanId, name = cleanName)
                if (activeId == null) activeId = cleanId
                true
            }
        }
    }

    /** Captures the current [settings] into a named profile. */
    fun capture(id: String, name: String, settings: REauSettings): Boolean = save(
        Profile(
            id = id,
            name = name,
            tripperPod = settings.tripperPod,
            navFit = settings.navFit,
            appsFit = settings.appsFit,
            joystickProfile = settings.joystickProfile,
            joystickPage = settings.joystick,
            spokenAlerts = settings.spokenAlerts,
            infoRing = settings.infoRing,
            podDistanceUnit = settings.podDistanceUnit,
        ),
    )

    /** Activates [id] and applies its settings over [base], or returns null if not found. */
    fun activate(id: String, base: REauSettings): REauSettings? {
        val found = items.firstOrNull { it.id == id } ?: return null
        activeId = found.id
        return found.applyTo(base)
    }

    /** Deletes profile [id], clearing [activeId] if it matched. */
    fun remove(id: String): Boolean {
        val removed = items.removeAll { it.id == id }
        if (removed && activeId == id) activeId = items.firstOrNull()?.id
        return removed
    }

    companion object {
        const val MAX_PROFILES = 8
        const val MAX_NAME_LEN = 32
        const val MAX_ID_LEN = 32
    }
}
