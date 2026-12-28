package com.reau.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GloveQuickActionsTest {
    @Test
    fun `omits dash-only controls on Tripper Pod and enforces minimum glove touch target`() {
        val dashTiles = GloveQuickActions.tiles(tripperPod = false, connected = true, spokenAlertsEnabled = true)
        assertTrue(dashTiles.any { it.id == GloveQuickActions.ActionId.CYCLE_JOYSTICK })
        assertTrue(dashTiles.any { it.id == GloveQuickActions.ActionId.SPEAK_STATUS && it.enabled })
        assertTrue(dashTiles.all { it.minSizeDp >= 64 })

        val podTiles = GloveQuickActions.tiles(tripperPod = true, connected = false, spokenAlertsEnabled = false)
        assertFalse(podTiles.any { it.id == GloveQuickActions.ActionId.CYCLE_JOYSTICK })
        assertFalse(podTiles.any { it.id == GloveQuickActions.ActionId.TOGGLE_INFO_RING })
        assertEquals(true, podTiles.first { it.id == GloveQuickActions.ActionId.RETRY_PANEL }.enabled)
    }
}
