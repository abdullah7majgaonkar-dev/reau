package com.reau.app.pod

/**
 * Pure retry policy extending Tripper Pod Bluetooth recovery beyond the initial 30-minute window
 * with capped exponential backoff and an explicit "Retry now" action state.
 */
class PodRetryPolicy(
    private val initialWindowMs: Long = DEFAULT_INITIAL_WINDOW_MS,
    private val baseBackoffMs: Long = DEFAULT_BASE_BACKOFF_MS,
    private val maxBackoffMs: Long = DEFAULT_MAX_BACKOFF_MS,
) {
    sealed interface Decision {
        data class RetryIn(val delayMs: Long) : Decision
        data object OfferManualRetry : Decision
    }

    private var waitingSinceMs: Long? = null
    private var attempt = 0

    fun onSearchStarted(nowMs: Long) {
        if (waitingSinceMs == null) waitingSinceMs = nowMs
    }

    fun onConnected() {
        waitingSinceMs = null
        attempt = 0
    }

    /** Computes the next action after a scan/connect attempt failed at [nowMs]. */
    fun onAttemptFailed(nowMs: Long, bluetoothEnabled: Boolean, keepWaiting: Boolean): Decision {
        val started = waitingSinceMs ?: nowMs.also { waitingSinceMs = it }
        return if (!bluetoothEnabled || (!keepWaiting && nowMs - started >= initialWindowMs)) {
            Decision.OfferManualRetry
        } else {
            val shift = attempt.coerceAtMost(MAX_SHIFT)
            val delay = (baseBackoffMs * (1L shl shift)).coerceAtMost(maxBackoffMs)
            attempt++
            Decision.RetryIn(delay)
        }
    }

    /** Resets the timeout clock when the rider taps "Retry Pod" from the notification shade. */
    fun onManualRetry(nowMs: Long) {
        waitingSinceMs = nowMs
        attempt = 0
    }

    companion object {
        const val DEFAULT_INITIAL_WINDOW_MS = 30L * 60_000L
        const val DEFAULT_BASE_BACKOFF_MS = 2_000L
        const val DEFAULT_MAX_BACKOFF_MS = 60_000L
        private const val MAX_SHIFT = 5
    }
}
