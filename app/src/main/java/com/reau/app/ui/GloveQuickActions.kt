package com.reau.app.ui

import com.reau.app.service.AutomationContract

/**
 * Pure descriptor for oversized, glove-friendly quick-control buttons surfaced on REau's lock
 * screen or quick notification panel while the motorcycle is stopped.
 */
object GloveQuickActions {
    const val MIN_TOUCH_TARGET_DP = 64

    enum class ActionId(val command: AutomationContract.Command, val shortLabel: String) {
        CYCLE_JOYSTICK(AutomationContract.Command.CYCLE_JOYSTICK_PROFILE, "Joystick"),
        TOGGLE_INFO_RING(AutomationContract.Command.TOGGLE_INFO_RING, "Info ring"),
        SPEAK_STATUS(AutomationContract.Command.SPEAK_STATUS, "Speak ETA"),
        RETRY_PANEL(AutomationContract.Command.RETRY_PANEL, "Retry"),
        STOP_PROJECTION(AutomationContract.Command.STOP, "Stop"),
    }

    data class Tile(val id: ActionId, val enabled: Boolean, val minSizeDp: Int = MIN_TOUCH_TARGET_DP)

    /** Builds the glove-friendly tile layout appropriate for the active panel and link state. */
    fun tiles(tripperPod: Boolean, connected: Boolean, spokenAlertsEnabled: Boolean): List<Tile> = buildList {
        if (!tripperPod) add(Tile(ActionId.CYCLE_JOYSTICK, enabled = true))
        if (!tripperPod) add(Tile(ActionId.TOGGLE_INFO_RING, enabled = connected))
        if (spokenAlertsEnabled) add(Tile(ActionId.SPEAK_STATUS, enabled = connected))
        add(Tile(ActionId.RETRY_PANEL, enabled = !connected))
        add(Tile(ActionId.STOP_PROJECTION, enabled = true))
    }
}
