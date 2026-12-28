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

    /**
     * Builds the badge text shown on the dash. Returns [fallback] when [riderName] is blank or
     * contains no printable characters after sanitization.
     */
    fun format(
        riderName: String?,
        namedFormat: (String) -> String = { "Welcome $it" },
        fallback: String = "Welcome, Rider",
    ): String {
        val clean = RiderGreeting.displayNameOrNull(riderName) ?: return fallback
        val shortened = if (clean.length > MAX_BADGE_NAME_LEN) {
            clean.take(MAX_BADGE_NAME_LEN - 1).trimEnd() + "…"
        } else {
            clean
        }
        return namedFormat(shortened)
    }

    /**
     * Priority resolution for the single bottom badge slot on the dash video:
     * waiting for Android Auto > stale picture > temporary rider welcome > none.
     */
    fun selectBadge(waiting: String?, stale: String?, welcome: String?): String? =
        waiting ?: stale ?: welcome
}
