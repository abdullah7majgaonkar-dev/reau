package com.reau.app.ui

import com.reau.app.service.AutomationContract

/**
 * Pure presentation model for a compact Android Home Screen status widget showing connection
 * state, active bike profile, battery level, and one-tap Start/Stop & Lock Mode actions.
 */
object WidgetState {
    enum class ConnectionState { OFF, CONNECTING, CONNECTED, ERROR }

    data class Model(
        val state: ConnectionState,
        val panelLabel: String,
        val profileName: String?,
        val batteryPercent: Int?,
        val primaryAction: AutomationContract.Command,
        val canLockScreen: Boolean,
        val statusSummary: String,
    )

    fun build(
        state: ConnectionState,
        tripperPod: Boolean,
        profileName: String?,
        batteryPercent: Int?,
    ): Model {
        val panel = if (tripperPod) "Tripper Pod" else "Tripper Dash"
        val primary = if (state == ConnectionState.OFF || state == ConnectionState.ERROR) {
            AutomationContract.Command.START
        } else {
            AutomationContract.Command.STOP
        }
        val summary = when (state) {
            ConnectionState.OFF -> "Ready · $panel"
            ConnectionState.CONNECTING -> "Connecting · $panel"
            ConnectionState.CONNECTED -> "Live · $panel"
            ConnectionState.ERROR -> "Check connection · $panel"
        }
        return Model(
            state = state,
            panelLabel = panel,
            profileName = profileName?.trim()?.takeIf { it.isNotEmpty() },
            batteryPercent = batteryPercent?.coerceIn(0, 100),
            primaryAction = primary,
            canLockScreen = state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING,
            statusSummary = summary,
        )
    }
}
