package com.reau.app.ui

import com.reau.app.service.AutomationContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetStateTest {
    @Test
    fun `maps connection state to primary command and lock screen availability`() {
        val off = WidgetState.build(WidgetState.ConnectionState.OFF, tripperPod = false, profileName = "H450", batteryPercent = 82)
        assertEquals(AutomationContract.Command.START, off.primaryAction)
        assertFalse(off.canLockScreen)
        assertEquals("Tripper Dash", off.panelLabel)
        assertEquals("H450", off.profileName)

        val live = WidgetState.build(WidgetState.ConnectionState.CONNECTED, tripperPod = true, profileName = " ", batteryPercent = 120)
        assertEquals(AutomationContract.Command.STOP, live.primaryAction)
        assertTrue(live.canLockScreen)
        assertEquals(100, live.batteryPercent)
        assertEquals("Tripper Pod", live.panelLabel)
    }
}
