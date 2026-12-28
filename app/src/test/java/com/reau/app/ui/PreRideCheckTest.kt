package com.reau.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreRideCheckTest {
    private val cleanDash = PreRideCheck.Snapshot(
        tripperPod = false,
        headUnitServerRunning = true,
        batteryOptimizationIgnored = true,
        locationPermissionGranted = true,
        bluetoothEnabled = true,
        batteryPercent = 80,
        charging = false,
        vpnActive = false,
        competingDashAppInstalled = false,
        helmetConnected = true,
    )

    @Test
    fun `dash mode checks location and passes when core items are ready`() {
        val items = PreRideCheck.evaluate(cleanDash)
        assertTrue(PreRideCheck.isReadyToRide(items))
        assertTrue(items.any { it.id == PreRideCheck.ItemId.LOCATION_PERMISSION && it.status == PreRideCheck.Status.READY })
        assertFalse(items.any { it.id == PreRideCheck.ItemId.COMPETING_DASH_APP })
    }

    @Test
    fun `flags action required for missing server and warns on low battery, vpn, and competing app`() {
        val items = PreRideCheck.evaluate(
            cleanDash.copy(headUnitServerRunning = false, batteryPercent = 18, vpnActive = true, competingDashAppInstalled = true),
        )
        assertFalse(PreRideCheck.isReadyToRide(items))
        assertEquals(PreRideCheck.Status.ACTION_REQUIRED, items.first { it.id == PreRideCheck.ItemId.HEAD_UNIT_SERVER }.status)
        assertEquals(PreRideCheck.Status.WARN, items.first { it.id == PreRideCheck.ItemId.PHONE_BATTERY }.status)
        assertEquals(PreRideCheck.Status.WARN, items.first { it.id == PreRideCheck.ItemId.VPN_ACTIVE }.status)
        assertEquals(PreRideCheck.Status.WARN, items.first { it.id == PreRideCheck.ItemId.COMPETING_DASH_APP }.status)
    }

    @Test
    fun `pod mode requires bluetooth instead of location`() {
        val items = PreRideCheck.evaluate(cleanDash.copy(tripperPod = true, bluetoothEnabled = false, locationPermissionGranted = false))
        assertFalse(PreRideCheck.isReadyToRide(items))
        assertTrue(items.any { it.id == PreRideCheck.ItemId.BLUETOOTH_ENABLED && it.status == PreRideCheck.Status.ACTION_REQUIRED })
    }
}
