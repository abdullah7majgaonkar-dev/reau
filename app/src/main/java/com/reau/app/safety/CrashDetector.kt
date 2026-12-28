package com.reau.app.safety

import kotlin.math.sqrt

/**
 * Pure 2-stage crash/impact detector: requires BOTH a high-G accelerometer spike AND a sustained
 * post-impact stillness window before raising a countdown alarm so potholes and drops rarely
 * trigger false alerts.
 *
 * Disclaimer: opt-in software aid only — not a substitute for certified emergency equipment or
 * cellular coverage. Never places calls or SMS silently without rider confirmation.
 */
class CrashDetector(
    private val impactThresholdG: Double = DEFAULT_IMPACT_G,
    private val stillnessWindowMs: Long = DEFAULT_STILLNESS_MS,
    private val countdownSec: Int = DEFAULT_COUNTDOWN_SEC,
) {
    enum class State { IDLE, CHECKING_STILLNESS, COUNTDOWN, ALERT_READY, CANCELLED }

    var state: State = State.IDLE
        private set

    var remainingSec: Int = countdownSec
        private set

    private var impactAtMs: Long? = null
    private var countdownStartMs: Long? = null

    /** Feeds acceleration (m/s^2) and GPS speed (km/h) at [nowMs]; returns updated [State]. */
    fun onSample(nowMs: Long, ax: Double, ay: Double, az: Double, speedKmh: Double): State {
        val gForce = sqrt(ax * ax + ay * ay + az * az) / GRAVITY
        val stopped = speedKmh <= STILL_SPEED_KMH
        state = when (state) {
            State.IDLE, State.CANCELLED -> if (gForce >= impactThresholdG) {
                impactAtMs = nowMs
                State.CHECKING_STILLNESS
            } else {
                State.IDLE
            }
            State.CHECKING_STILLNESS -> nextAfterImpact(nowMs, stopped)
            State.COUNTDOWN -> tickCountdown(nowMs)
            State.ALERT_READY -> State.ALERT_READY
        }
        return state
    }

    /** Rider tapped "I'm OK — Cancel". */
    fun cancel() {
        state = State.CANCELLED
        impactAtMs = null
        countdownStartMs = null
        remainingSec = countdownSec
    }

    fun reset() {
        state = State.IDLE
        impactAtMs = null
        countdownStartMs = null
        remainingSec = countdownSec
    }

    private fun nextAfterImpact(nowMs: Long, stopped: Boolean): State {
        val start = impactAtMs ?: nowMs
        return when {
            !stopped -> {
                impactAtMs = null
                State.IDLE
            }
            nowMs - start >= stillnessWindowMs -> {
                countdownStartMs = nowMs
                remainingSec = countdownSec
                State.COUNTDOWN
            }
            else -> State.CHECKING_STILLNESS
        }
    }

    private fun tickCountdown(nowMs: Long): State {
        val start = countdownStartMs ?: nowMs
        val elapsedSec = ((nowMs - start) / 1000L).toInt().coerceAtLeast(0)
        remainingSec = (countdownSec - elapsedSec).coerceAtLeast(0)
        return if (remainingSec == 0) State.ALERT_READY else State.COUNTDOWN
    }

    companion object {
        const val GRAVITY = 9.80665
        const val DEFAULT_IMPACT_G = 4.2
        const val DEFAULT_STILLNESS_MS = 10_000L
        const val DEFAULT_COUNTDOWN_SEC = 30
        const val STILL_SPEED_KMH = 3.0
    }
}
