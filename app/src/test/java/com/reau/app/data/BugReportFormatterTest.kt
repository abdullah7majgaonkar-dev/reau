package com.reau.app.data

import com.reau.app.settings.REauSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BugReportFormatterTest {
    @Test
    fun `formatMarkdown includes environment, settings, and masked warnings`() {
        val facts = BugReportFormatter.DeviceFacts(
            appVersion = "0.5.0",
            gitCommit = "07ddd0a",
            phoneModel = "Pixel 7",
            androidRelease = "17",
            apiLevel = 36,
            androidAutoVersion = "18.3.0",
            isMediaTek = false,
            dashFirmware = "13.10",
            panelMode = "Tripper Dash",
        )
        val log = """
            10:00:01 info: ok
            10:00:02 dash: W: SSID=SECRET_BIKE_WIFI drop
            10:00:03 video: E: encoder timeout
        """.trimIndent()
        val md = BugReportFormatter.formatMarkdown(facts, REauSettings(), log) { it.replace("SECRET_BIKE_WIFI", "[redacted]") }
        assertTrue(md.contains("0.5.0"))
        assertTrue(md.contains("18.3.0"))
        assertTrue(md.contains("13.10"))
        assertTrue(md.contains("[redacted]"))
        assertFalse(md.contains("SECRET_BIKE_WIFI"))
    }
}
