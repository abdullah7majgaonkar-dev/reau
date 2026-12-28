package com.reau.app.video

/**
 * Customizable bike-screen visual style for overlays, welcome greeting, and clock position on the
 * Tripper Dash's 526×300 curved display.
 */
object DashVisualStyle {
    enum class ClockSpot {
        BOTTOM_CENTER,
        TOP_CENTER,
        TOP_LEFT,
        TOP_RIGHT,
        HIDDEN,
        ;

        companion object {
            fun fromStorage(raw: String?): ClockSpot = entries.firstOrNull { it.name == raw } ?: BOTTOM_CENTER
        }
    }

    enum class AccentLook(val argb: Int) {
        AMBER(0xFFFFB300.toInt()),
        ICE_WHITE(0xFFF2F0EA.toInt()),
        EMERALD(0xFF3ECF8E.toInt()),
        CYAN(0xFF2DD4BF.toInt()),
        CRIMSON(0xFFFF6B6B.toInt()),
        ;

        companion object {
            fun fromStorage(raw: String?): AccentLook = entries.firstOrNull { it.name == raw } ?: AMBER
        }
    }

    private const val EDGE_GAP = 10
    private const val TOP_GAP = 12
    private const val SIDE_GAP = 42

    /** Computes the top-left corner for a pill of [boxW]×[boxH] at [spot] within the curved glass. */
    fun position(spot: ClockSpot, boxW: Int, boxH: Int): Pair<Int, Int>? = when (spot) {
        ClockSpot.HIDDEN -> null
        ClockSpot.BOTTOM_CENTER -> (DashGlass.FRAME_W - boxW) / 2 to (DashGlass.FRAME_H - boxH - EDGE_GAP)
        ClockSpot.TOP_CENTER -> (DashGlass.FRAME_W - boxW) / 2 to TOP_GAP
        ClockSpot.TOP_LEFT -> SIDE_GAP to TOP_GAP
        ClockSpot.TOP_RIGHT -> (DashGlass.FRAME_W - boxW - SIDE_GAP).coerceAtLeast(0) to TOP_GAP
    }
}
