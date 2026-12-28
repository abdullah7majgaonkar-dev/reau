package com.reau.app.service

/**
 * Pure state tracker for Quiet Riding / Auto-DND: saves the rider's previous interruption filter
 * when the bike connects and restores it cleanly on disconnect or disable.
 */
class QuietRidingController {
    var savedFilter: Int? = null
        private set

    fun onBikeStreaming(enabled: Boolean, policyGranted: Boolean, currentFilter: Int): Int? {
        if (!enabled || !policyGranted || savedFilter != null) return null
        savedFilter = currentFilter
        return FILTER_PRIORITY
    }

    fun onBikeStopped(): Int? {
        val previous = savedFilter
        savedFilter = null
        return previous
    }

    companion object {
        /** Mirrors `NotificationManager.INTERRUPTION_FILTER_PRIORITY` (value 2) without Android dep. */
        const val FILTER_PRIORITY = 2
    }
}
