package com.reau.app.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeBadgeTest {
    @Test
    fun `format shows Welcome plus sanitized rider name or fallback`() {
        assertEquals("Welcome Abdullah", WelcomeBadge.format("  Abdullah  "))
        assertEquals("Welcome, Rider", WelcomeBadge.format(""))
        assertEquals("Welcome, Rider", WelcomeBadge.format("   \n\t  "))
        assertEquals("Welcome, Rider", WelcomeBadge.format(null))
    }

    @Test
    fun `format truncates very long rider names to fit round glass`() {
        val out = WelcomeBadge.format("AlexanderMaximilianTheThird")
        assertTrue(out.startsWith("Welcome "))
        assertTrue(out.endsWith("…"))
        assertTrue(out.length <= "Welcome ".length + WelcomeBadge.MAX_BADGE_NAME_LEN)
    }

    @Test
    fun `selectBadge preserves warning priority over welcome message`() {
        assertEquals("WAIT", WelcomeBadge.selectBadge("WAIT", "STALE", "Welcome Rider"))
        assertEquals("STALE", WelcomeBadge.selectBadge(null, "STALE", "Welcome Rider"))
        assertEquals("Welcome Rider", WelcomeBadge.selectBadge(null, null, "Welcome Rider"))
        assertNull(WelcomeBadge.selectBadge(null, null, null))
    }
}
