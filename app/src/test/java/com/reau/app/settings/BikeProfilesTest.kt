package com.reau.app.settings

import com.reau.app.aa.JoystickProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BikeProfilesTest {
    @Test
    fun `capture, activate, and remove manage presets cleanly`() {
        val store = BikeProfiles()
        val touring = REauSettings(tripperPod = false, spokenAlerts = true, infoRing = true, joystickProfile = JoystickProfile.FULL)
        val cityPod = REauSettings(tripperPod = true, spokenAlerts = false, infoRing = false, joystickProfile = JoystickProfile.MAP_ONLY_MEDIA, podDistanceUnit = PodDistanceUnit.MILES)

        assertTrue(store.capture("touring", "Himalayan 450 Touring", touring))
        assertTrue(store.capture("pod", "Tripper Pod", cityPod))
        assertEquals(2, store.list().size)

        val applied = store.activate("pod", touring)
        assertNotNull(applied)
        assertEquals(true, applied?.tripperPod)
        assertEquals(JoystickProfile.MAP_ONLY_MEDIA, applied?.joystickProfile)
        assertEquals(PodDistanceUnit.MILES, applied?.podDistanceUnit)
        assertEquals("pod", store.activeId)

        assertNull(store.activate("missing", touring))
        assertTrue(store.remove("pod"))
        assertEquals("touring", store.activeId)
    }

    @Test
    fun `enforces max profile cap and rejects blank names`() {
        val store = BikeProfiles()
        assertFalse(store.capture("", "No id", REauSettings()))
        assertFalse(store.capture("ok", "   ", REauSettings()))
        for (i in 1..BikeProfiles.MAX_PROFILES) {
            assertTrue(store.capture("p$i", "Bike $i", REauSettings()))
        }
        assertFalse(store.capture("overflow", "Too many", REauSettings()))
    }
}
