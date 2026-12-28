package com.reau.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenanceRemindersTest {
    @Test
    fun `evaluates distance and time reminders and resets on markDone`() {
        val defaults = MaintenanceReminders.defaults(nowMs = 0L)
        val initial = MaintenanceReminders.evaluate(defaults, odometerKm = 100.0, nowMs = 30 * 60_000L)
        assertTrue(initial.none { it.due })

        val due = MaintenanceReminders.evaluate(defaults, odometerKm = 520.0, nowMs = 95 * 60_000L)
        assertEquals(3, due.count { it.due })

        val resetChain = MaintenanceReminders.markDone(defaults.first(), odometerKm = 520.0, nowMs = 95 * 60_000L)
        val after = MaintenanceReminders.evaluate(listOf(resetChain), odometerKm = 600.0, nowMs = 100 * 60_000L).single()
        assertFalse(after.due)
        assertEquals(420.0, after.remainingKm ?: 0.0, 0.01)
    }
}
