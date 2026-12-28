package com.reau.app.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationContractTest {
    @Test
    fun `parseAction maps documented actions and rejects unknown strings`() {
        assertEquals(AutomationContract.Command.START, AutomationContract.parseAction(AutomationContract.ACTION_START))
        assertEquals(AutomationContract.Command.TOGGLE_INFO_RING, AutomationContract.parseAction(AutomationContract.ACTION_TOGGLE_INFO_RING))
        assertEquals(AutomationContract.Command.RETRY_PANEL, AutomationContract.parseAction(AutomationContract.ACTION_RETRY_PANEL))
        assertNull(AutomationContract.parseAction("com.example.UNKNOWN"))
        assertNull(AutomationContract.parseAction(null))
    }

    @Test
    fun `shouldAutoStartOnBluetooth requires opt-in, stopped state, and exact case-insensitive device match`() {
        val devices = setOf("Sena 50S", "Cardo Packtalk")
        assertTrue(AutomationContract.shouldAutoStartOnBluetooth(true, false, "sena 50s", devices))
        assertFalse(AutomationContract.shouldAutoStartOnBluetooth(false, false, "Sena 50S", devices))
        assertFalse(AutomationContract.shouldAutoStartOnBluetooth(true, true, "Sena 50S", devices))
        assertFalse(AutomationContract.shouldAutoStartOnBluetooth(true, false, "Other Headset", devices))
        assertFalse(AutomationContract.shouldAutoStartOnBluetooth(true, false, null, devices))
    }
}
