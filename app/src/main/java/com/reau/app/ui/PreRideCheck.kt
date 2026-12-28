package com.reau.app.ui

/**
 * Evaluates a concise pre-ride readiness checklist before starting projection so riders catch
 * common setup issues (server off, battery restrictions, VPN, low battery) while stopped.
 */
object PreRideCheck {
    const val LOW_BATTERY_PERCENT = 25

    enum class Status { READY, WARN, ACTION_REQUIRED }

    enum class ItemId {
        HEAD_UNIT_SERVER,
        BATTERY_OPTIMIZATION,
        LOCATION_PERMISSION,
        BLUETOOTH_ENABLED,
        PHONE_BATTERY,
        VPN_ACTIVE,
        COMPETING_DASH_APP,
        HELMET_HEADSET,
    }

    data class Snapshot(
        val tripperPod: Boolean,
        val headUnitServerRunning: Boolean,
        val batteryOptimizationIgnored: Boolean,
        val locationPermissionGranted: Boolean,
        val bluetoothEnabled: Boolean,
        val batteryPercent: Int,
        val charging: Boolean,
        val vpnActive: Boolean,
        val competingDashAppInstalled: Boolean,
        val helmetConnected: Boolean,
    )

    data class Item(val id: ItemId, val status: Status)

    /** Produces checklist items ordered from most critical to informational. */
    fun evaluate(snapshot: Snapshot): List<Item> = buildList {
        add(Item(ItemId.HEAD_UNIT_SERVER, if (snapshot.headUnitServerRunning) Status.READY else Status.ACTION_REQUIRED))
        add(Item(ItemId.BATTERY_OPTIMIZATION, if (snapshot.batteryOptimizationIgnored) Status.READY else Status.ACTION_REQUIRED))
        if (snapshot.tripperPod) {
            add(Item(ItemId.BLUETOOTH_ENABLED, if (snapshot.bluetoothEnabled) Status.READY else Status.ACTION_REQUIRED))
        } else {
            add(Item(ItemId.LOCATION_PERMISSION, if (snapshot.locationPermissionGranted) Status.READY else Status.ACTION_REQUIRED))
        }
        val batStatus = if (snapshot.batteryPercent >= LOW_BATTERY_PERCENT || snapshot.charging) Status.READY else Status.WARN
        add(Item(ItemId.PHONE_BATTERY, batStatus))
        add(Item(ItemId.VPN_ACTIVE, if (snapshot.vpnActive) Status.WARN else Status.READY))
        if (snapshot.competingDashAppInstalled) add(Item(ItemId.COMPETING_DASH_APP, Status.WARN))
        add(Item(ItemId.HELMET_HEADSET, if (snapshot.helmetConnected) Status.READY else Status.WARN))
    }

    /** True when no item requires immediate user action before starting a ride. */
    fun isReadyToRide(items: List<Item>): Boolean = items.none { it.status == Status.ACTION_REQUIRED }
}
