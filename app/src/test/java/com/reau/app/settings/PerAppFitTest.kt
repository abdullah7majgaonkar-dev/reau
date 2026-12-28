package com.reau.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PerAppFitTest {
    @Test
    fun `stores, resolves with fallback, and round-trips encoded overrides`() {
        val defaultNav = FitParams(Fit.CROP, 75, 96, 62, 0, 0, 100)
        val wazeFit = FitParams(Fit.CROP, 70, 80, 55, 0, 4, 108)
        val store = PerAppFit()

        assertTrue(store.put("com.waze", wazeFit))
        assertFalse(store.put("invalid package!", wazeFit))
        assertEquals(wazeFit, store.resolve("COM.WAZE", defaultNav))
        assertEquals(defaultNav, store.resolve("com.google.android.apps.maps", defaultNav))

        val decoded = PerAppFit.decode(store.encode())
        assertEquals(wazeFit, decoded.resolve("com.waze", defaultNav))
    }
}
