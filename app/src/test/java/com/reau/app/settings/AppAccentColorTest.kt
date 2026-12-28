package com.reau.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppAccentColorTest {
    @Test
    fun `gold default matches original aurum hex values`() {
        assertEquals(AppAccentColor.GOLD, AppAccentColor.DEFAULT)
        assertEquals(0xFFE1AD01L, AppAccentColor.GOLD.primaryArgb)
        assertEquals(0xFFC5A059L, AppAccentColor.GOLD.softArgb)
        assertEquals(0xFF2B2510L, AppAccentColor.GOLD.darkContainerArgb)
        assertEquals(0xFFEBE0C3L, AppAccentColor.GOLD.lightContainerArgb)
        assertEquals(0xFF393122L, AppAccentColor.GOLD.darkOutlineVariantArgb)
    }

    @Test
    fun `fromStorage falls back to GOLD for unknown or null values`() {
        assertEquals(AppAccentColor.GOLD, AppAccentColor.fromStorage(null))
        assertEquals(AppAccentColor.GOLD, AppAccentColor.fromStorage("UNKNOWN"))
        for (color in AppAccentColor.entries) {
            assertEquals(color, AppAccentColor.fromStorage(color.name))
        }
    }

    @Test
    fun `all palettes have readable primary contrast against Grafite`() {
        val grafite = 0xFF121212L
        for (color in AppAccentColor.entries) {
            val ratio = contrast(color.primaryArgb, grafite)
            assertTrue("${color.name} primary contrast on Grafite too low: $ratio", ratio >= 4.5)
        }
    }

    private fun luminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val v = ((argb shr shift) and 0xFFL) / 255.0
            return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }
}
