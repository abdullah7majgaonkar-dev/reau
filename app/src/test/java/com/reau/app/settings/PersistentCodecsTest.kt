package com.reau.app.settings

import com.reau.app.aa.JoystickProfile
import com.reau.app.data.MaintenanceReminders
import com.reau.app.data.MaintenanceRemindersCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class PersistentCodecsTest {
    @Test
    fun `BikeProfilesCodec round-trips profiles and strips delimiters`() {
        val profiles = listOf(
            BikeProfiles.Profile(
                id = "h450",
                name = "H450\tTouring",
                tripperPod = false,
                navFit = FitParams(Fit.CROP, 75, 96, 62, 0, 0, 100),
                appsFit = FitParams(Fit.WHOLE_VISIBLE, 64, null, null, 0, 0, 100),
                joystickProfile = JoystickProfile.MAP_AND_MUSIC,
                joystickPage = REauSettings.DEFAULT_JOYSTICK,
                spokenAlerts = true,
                infoRing = true,
                podDistanceUnit = PodDistanceUnit.KILOMETERS,
            ),
        )
        val decoded = BikeProfilesCodec.decode(BikeProfilesCodec.encode(profiles))
        assertEquals(1, decoded.size)
        assertEquals("h450", decoded[0].id)
        assertEquals("H450 Touring", decoded[0].name)
        assertEquals(JoystickProfile.MAP_AND_MUSIC, decoded[0].joystickProfile)
    }

    @Test
    fun `MaintenanceRemindersCodec round-trips reminders accurately`() {
        val defaults = MaintenanceReminders.defaults(nowMs = 123_456L)
        val decoded = MaintenanceRemindersCodec.decode(MaintenanceRemindersCodec.encode(defaults))
        assertEquals(defaults, decoded)
    }
}
