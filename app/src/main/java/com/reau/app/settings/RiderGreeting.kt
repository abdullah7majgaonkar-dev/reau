package com.reau.app.settings

/**
 * Pure helper for personalizing rider greetings on the home screen and optional spoken ride welcome.
 * Keeps rider names short, single-line, and strictly local to the device.
 */
object RiderGreeting {
    const val MAX_NAME_LEN = 40

    /** Normalizes a rider name: collapses line breaks/tabs, trims surrounding spaces, and caps length. */
    fun sanitizeName(raw: String?): String =
        raw.orEmpty().replace(Regex("""[\r\n\t]+"""), " ").trim().take(MAX_NAME_LEN)

    /** Returns the greeting display name, or null when blank so callers can fall back cleanly. */
    fun displayNameOrNull(raw: String?): String? = sanitizeName(raw).takeIf { it.isNotEmpty() }

    /**
     * Time-of-day bucket for greeting copy without relying on Android `Context`.
     */
    enum class PartOfDay { MORNING, AFTERNOON, EVENING }

    fun partOfDay(hour24: Int): PartOfDay = when (hour24.coerceIn(0, 23)) {
        in 5..11 -> PartOfDay.MORNING
        in 12..17 -> PartOfDay.AFTERNOON
        else -> PartOfDay.EVENING
    }
}
