package com.reau.app.video

import com.reau.app.settings.RiderGreeting

/**
 * Formats and decides when to show the temporary "Welcome <Rider name>" pill on the bike's TFT
 * display as the dash starts streaming.
 */
object WelcomeBadge {
    /** How long the welcome pill stays on the bike's display after connecting. */
    const val SHOW_MS = 8_000L

    /** Caps the displayed rider name so the pill always fits cleanly inside the circular glass. */
    const val MAX_BADGE_NAME_LEN = 20

    /** Clamped startup greeting duration range in seconds. */
    val DURATION_SEC_RANGE = 3..20
    const val DEFAULT_DURATION_SEC = 8
    const val MAX_TEMPLATE_LEN = 36

    /** Computes duration in milliseconds clamped to [DURATION_SEC_RANGE]. */
    fun durationMs(seconds: Int): Long = seconds.coerceIn(DURATION_SEC_RANGE) * 1_000L

    /**
     * Builds the badge text shown on the dash. If [customTemplate] is non-blank, replaces `{name}`
     * with the sanitized rider name (or `"Rider"` if blank). Otherwise falls back to [namedFormat]/[fallback].
     */
    fun format(
        riderName: String?,
        namedFormat: (String) -> String = { "Welcome $it" },
        fallback: String = "Welcome, Rider",
        customTemplate: String = "",
    ): String {
        val clean = RiderGreeting.displayNameOrNull(riderName)
        val shortened = clean?.let {
            if (it.length > MAX_BADGE_NAME_LEN) it.take(MAX_BADGE_NAME_LEN - 1).trimEnd() + "…" else it
        }
        val tpl = customTemplate.replace('\n', ' ').replace('\r', ' ').trim().take(MAX_TEMPLATE_LEN)
        return when {
            tpl.isNotEmpty() -> tpl.replace("{name}", shortened ?: "Rider")
            shortened != null -> namedFormat(shortened)
            else -> fallback
        }
    }

    /**
     * Priority resolution for the single bottom badge slot on the dash video:
     * waiting for Android Auto > stale picture > temporary rider welcome > none.
     */
    fun selectBadge(waiting: String?, stale: String?, welcome: String?): String? =
        waiting ?: stale ?: welcome
}
