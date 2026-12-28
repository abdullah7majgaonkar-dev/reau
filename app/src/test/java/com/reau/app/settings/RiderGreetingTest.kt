package com.reau.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RiderGreetingTest {
    @Test
    fun `sanitizeName strips newlines, trims spaces, and caps length`() {
        assertEquals("Aarav Sharma", RiderGreeting.sanitizeName("  Aarav\n\tSharma  "))
        assertEquals(RiderGreeting.MAX_NAME_LEN, RiderGreeting.sanitizeName("A".repeat(80)).length)
        assertNull(RiderGreeting.displayNameOrNull("   \n  "))
        assertEquals("Rider", RiderGreeting.displayNameOrNull(" Rider "))
    }

    @Test
    fun `partOfDay classifies 24-hour clock buckets`() {
        assertEquals(RiderGreeting.PartOfDay.MORNING, RiderGreeting.partOfDay(7))
        assertEquals(RiderGreeting.PartOfDay.AFTERNOON, RiderGreeting.partOfDay(14))
        assertEquals(RiderGreeting.PartOfDay.EVENING, RiderGreeting.partOfDay(21))
        assertEquals(RiderGreeting.PartOfDay.EVENING, RiderGreeting.partOfDay(2))
    }
}
