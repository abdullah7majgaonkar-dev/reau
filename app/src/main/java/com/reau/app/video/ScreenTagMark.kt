package com.reau.app.video

/**
 * Formats rate-limited, pixel-free ride-log markers when a rider flags that Android Auto 18.3+
 * screen classification ([BarJudge] / [ScreenNetBar]) picked the wrong screen type.
 */
class ScreenTagMark(private val cooldownMs: Long = DEFAULT_COOLDOWN_MS) {
    private var lastMarkMs = Long.MIN_VALUE

    enum class TagKind { MAP, MENU, MEDIA, OTHER }

    /** Builds a ride-log line if outside the cooldown window; returns null when suppressed. */
    @Suppress("LongParameterList")
    fun record(
        nowMs: Long,
        predicted: ScreenNet.Screen,
        confidence: Float,
        reader: BarJudge.Reader,
        actual: TagKind,
        nightTheme: Boolean,
        androidAutoVersion: String?,
    ): String? {
        if (lastMarkMs != Long.MIN_VALUE && nowMs - lastMarkMs < cooldownMs) return null
        lastMarkMs = nowMs
        val conf = "%.2f".format(java.util.Locale.US, confidence.coerceIn(0f, 1f))
        val aa = androidAutoVersion?.takeIf { it.isNotBlank() } ?: "unknown"
        return "screen_tag: predicted=${predicted.name} conf=$conf reader=${reader.name} actual=${actual.name} night=$nightTheme aa=$aa"
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS = 2_000L
    }
}
