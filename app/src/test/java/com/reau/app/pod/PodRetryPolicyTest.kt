package com.reau.app.pod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PodRetryPolicyTest {
    @Test
    fun `backs off exponentially, pauses after window unless keepWaiting, and resets on manual retry`() {
        val policy = PodRetryPolicy(initialWindowMs = 60_000L, baseBackoffMs = 2_000L, maxBackoffMs = 16_000L)
        policy.onSearchStarted(0L)
        assertEquals(PodRetryPolicy.Decision.RetryIn(2_000L), policy.onAttemptFailed(1_000L, bluetoothEnabled = true, keepWaiting = false))
        assertEquals(PodRetryPolicy.Decision.RetryIn(4_000L), policy.onAttemptFailed(5_000L, bluetoothEnabled = true, keepWaiting = false))
        assertEquals(PodRetryPolicy.Decision.OfferManualRetry, policy.onAttemptFailed(60_000L, bluetoothEnabled = true, keepWaiting = false))
        assertTrue(policy.onAttemptFailed(65_000L, bluetoothEnabled = true, keepWaiting = true) is PodRetryPolicy.Decision.RetryIn)
        assertEquals(PodRetryPolicy.Decision.OfferManualRetry, policy.onAttemptFailed(66_000L, bluetoothEnabled = false, keepWaiting = true))

        policy.onManualRetry(70_000L)
        assertEquals(PodRetryPolicy.Decision.RetryIn(2_000L), policy.onAttemptFailed(71_000L, bluetoothEnabled = true, keepWaiting = false))
    }
}
