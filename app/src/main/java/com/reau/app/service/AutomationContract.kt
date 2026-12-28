package com.reau.app.service

/**
 * Documented automation contract for Tasker, MacroDroid, and optional Bluetooth auto-start triggers.
 * Actions stay pure here so wiring a receiver requires an explicit opt-in toggle in Settings.
 */
object AutomationContract {
    const val ACTION_START = "com.reau.app.action.START"
    const val ACTION_STOP = "com.reau.app.action.STOP"
    const val ACTION_LOCK_SCREEN = "com.reau.app.action.LOCK_SCREEN"
    const val ACTION_CYCLE_JOYSTICK_PROFILE = "com.reau.app.action.CYCLE_JOYSTICK_PROFILE"
    const val ACTION_TOGGLE_INFO_RING = "com.reau.app.action.TOGGLE_INFO_RING"
    const val ACTION_RETRY_PANEL = "com.reau.app.action.RETRY_PANEL"
    const val ACTION_SPEAK_STATUS = "com.reau.app.action.SPEAK_STATUS"

    enum class Command {
        START,
        STOP,
        LOCK_SCREEN,
        CYCLE_JOYSTICK_PROFILE,
        TOGGLE_INFO_RING,
        RETRY_PANEL,
        SPEAK_STATUS,
    }

    private val ACTION_MAP = mapOf(
        ACTION_START to Command.START,
        ACTION_STOP to Command.STOP,
        ACTION_LOCK_SCREEN to Command.LOCK_SCREEN,
        ACTION_CYCLE_JOYSTICK_PROFILE to Command.CYCLE_JOYSTICK_PROFILE,
        ACTION_TOGGLE_INFO_RING to Command.TOGGLE_INFO_RING,
        ACTION_RETRY_PANEL to Command.RETRY_PANEL,
        ACTION_SPEAK_STATUS to Command.SPEAK_STATUS,
    )

    /** Resolves an intent action string to a typed [Command], or null when unknown. */
    fun parseAction(action: String?): Command? = action?.let { ACTION_MAP[it.trim()] }

    /**
     * Pure rule determining whether an opt-in Bluetooth connect event should start REau projection.
     * Matching is case-insensitive and never triggers when disabled or already projecting.
     */
    fun shouldAutoStartOnBluetooth(
        enabled: Boolean,
        alreadyRunning: Boolean,
        connectedDeviceName: String?,
        configuredDeviceNames: Set<String>,
    ): Boolean {
        if (!enabled || alreadyRunning) return false
        val name = connectedDeviceName?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return false
        return configuredDeviceNames.any { it.trim().lowercase() == name }
    }
}
