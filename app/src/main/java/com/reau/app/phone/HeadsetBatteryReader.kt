package com.reau.app.phone

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context

/**
 * Reads connected Bluetooth headset / intercom battery level safely without requiring any new
 * permissions beyond the existing `BLUETOOTH_CONNECT`.
 */
object HeadsetBatteryReader {
    data class Reading(val name: String, val percent: Int)

    const val LOW_PERCENT = 20

    /** Returns the first connected device with a valid reported battery percentage (0..100). */
    fun formatSummary(readings: List<Reading>): String? =
        readings.firstOrNull()?.let { r ->
            val tag = if (r.percent <= LOW_PERCENT) " (low)" else ""
            "${r.name}: ${r.percent} percent$tag"
        }

    fun isLow(percent: Int): Boolean = percent in 0..LOW_PERCENT

    @SuppressLint("MissingPermission")
    @Suppress("TooGenericExceptionCaught", "ReturnCount")
    fun readConnected(context: Context): List<Reading> = runCatching {
        val manager = context.getSystemService(BluetoothManager::class.java)
        val adapter: BluetoothAdapter? = manager?.adapter
        if (adapter == null || !adapter.isEnabled) return emptyList()
        val getter = BluetoothDevice::class.java.getMethod("getBatteryLevel")
        adapter.bondedDevices.orEmpty().mapNotNull { device ->
            val level = runCatching { getter.invoke(device) as? Int }.getOrNull() ?: -1
            if (level in 0..100) Reading(device.name ?: "Headset", level) else null
        }.sortedBy { it.percent }
    }.getOrDefault(emptyList())
}
