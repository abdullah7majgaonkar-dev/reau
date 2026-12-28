package com.reau.app.settings

import com.reau.app.aa.JoystickProfile
import com.reau.app.dash.video.VideoEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {
    @Test
    fun `round-trip preserves tuning fields and never emits credential keys`() {
        val original = REauSettings(
            density = 200,
            cropPercent = 72,
            cropX = 12,
            cropY = 48,
            zoom = 110,
            videoPace = VideoPace.REAU,
            videoEncoder = VideoEncoder.SOFTWARE,
            joystickProfile = JoystickProfile.MAP_AND_MUSIC,
            spokenAlerts = true,
            infoRing = false,
            tripperPod = true,
            podDistanceUnit = PodDistanceUnit.MILES,
            accentColor = AppAccentColor.EMERALD,
            semicircleMode = SemicircleMode.OPTIMIZED,
            navFit = FitParams(Fit.CROP, 70, 50, 40, 2, -2, 105),
            menuFit = FitParams(Fit.WHOLE_VISIBLE, 90, null, null, 0, 0, 100),
        )
        val json = SettingsBackup.exportJson(original)
        assertFalse(json.contains("password", ignoreCase = true))
        assertFalse(json.contains("ssid", ignoreCase = true))

        val res = SettingsBackup.importJson(json)
        assertTrue(res is SettingsBackup.ImportResult.Ok)
        val ok = res as SettingsBackup.ImportResult.Ok
        assertEquals(emptyList<String>(), ok.ignoredKeys)
        assertEquals(original.density, ok.settings.density)
        assertEquals(original.videoPace, ok.settings.videoPace)
        assertEquals(original.videoEncoder, ok.settings.videoEncoder)
        assertEquals(original.joystickProfile, ok.settings.joystickProfile)
        assertEquals(original.spokenAlerts, ok.settings.spokenAlerts)
        assertEquals(original.infoRing, ok.settings.infoRing)
        assertEquals(original.tripperPod, ok.settings.tripperPod)
        assertEquals(original.podDistanceUnit, ok.settings.podDistanceUnit)
        assertEquals(original.accentColor, ok.settings.accentColor)
        assertEquals(original.semicircleMode, ok.settings.semicircleMode)
    }

    @Test
    fun `importJson rejects forbidden credential keys, unsupported schema, and malformed json`() {
        assertTrue(SettingsBackup.importJson("""{"schema":1,"wifi_password":"secret"}""") is SettingsBackup.ImportResult.Failed)
        assertTrue(SettingsBackup.importJson("""{"schema":99}""") is SettingsBackup.ImportResult.Failed)
        assertTrue(SettingsBackup.importJson("""not-json""") is SettingsBackup.ImportResult.Failed)
    }

    @Test
    fun `importJson reports unknown keys and keeps valid ones`() {
        val res = SettingsBackup.importJson("""{"schema":1,"futureFlag":true,"spokenAlerts":true}""")
        assertTrue(res is SettingsBackup.ImportResult.Ok)
        val ok = res as SettingsBackup.ImportResult.Ok
        assertEquals(listOf("futureFlag"), ok.ignoredKeys)
        assertTrue(ok.settings.spokenAlerts)
    }
}
