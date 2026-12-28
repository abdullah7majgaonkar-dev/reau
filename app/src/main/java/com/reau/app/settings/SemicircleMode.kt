package com.reau.app.settings

import com.reau.app.video.AaMargins

/**
 * Display modes for adapting Android Auto's rectangular output to the curved Himalayan 450
 * Tripper Dash glass.
 *
 * [OPTIMIZED] and [WIDE] use Android Auto's native [AaMargins] so Android Auto itself reflows
 * its rail, clock, turn cards, and buttons strictly inside the visible semicircle arc without
 * clipping options. [FULL_DOME] keeps the full-bleed curved crop introduced earlier.
 */
enum class SemicircleMode(
    private val overrideMarginW: Int?,
    private val overrideMarginH: Int?,
    val fillsWholeDome: Boolean,
    val usesArcMask: Boolean,
) {
    /** Standard REau behavior using the rider's own fit and manual margins. */
    OFF(overrideMarginW = null, overrideMarginH = null, fillsWholeDome = false, usesArcMask = false),

    /**
     * Native Android Auto reflow inside 800×420 (`marginH = 60`), displayed whole inside the dome
     * (398×209 px, mathematically the largest inscribed safe rectangle — 0% options clipped).
     */
    OPTIMIZED(overrideMarginW = 0, overrideMarginH = 60, fillsWholeDome = false, usesArcMask = true),

    /**
     * Native Android Auto reflow inside a wider 800×380 canvas (`marginH = 100`), displayed whole
     * inside the dome (416×198 px, +46 px wider and +12% larger text/icons — 0% options clipped).
     */
    WIDE(overrideMarginW = 0, overrideMarginH = 100, fillsWholeDome = false, usesArcMask = true),

    /**
     * Full-bleed edge-to-edge semicircle crop with curved corner mask (fills 100% of the glass;
     * extreme upper corners of Android Auto are trimmed by the bezel).
     */
    FULL_DOME(overrideMarginW = 0, overrideMarginH = 0, fillsWholeDome = true, usesArcMask = true),
    ;

    /** Returns the Android Auto margins to announce when this mode is active. */
    fun effectiveMargins(manualW: Int, manualH: Int): AaMargins =
        if (overrideMarginW != null && overrideMarginH != null) {
            AaMargins(overrideMarginW, overrideMarginH)
        } else {
            AaMargins(manualW, manualH)
        }

    companion object {
        val DEFAULT: SemicircleMode = OFF

        fun fromStorage(raw: String?, legacyEnabled: Boolean = false): SemicircleMode =
            entries.firstOrNull { it.name == raw } ?: if (legacyEnabled) OPTIMIZED else DEFAULT
    }
}
