package com.reau.app.video

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Clean-room bike-screen visual style model for the Tripper Dash's 526×300 curved display.
 * Covers ClockSpot layouts/looks, SpeedLook gauges with silent overspeed tint, unified
 * [DashTheme] presets, custom vector startup bike cards, and calibration frame state.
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

    enum class ClockLook {
        CLASSIC,
        MINIMAL,
        GLASS,
        NEON,
        LCD,
        CHIPS,
        ;

        companion object {
            fun fromStorage(raw: String?): ClockLook = entries.firstOrNull { it.name == raw } ?: CLASSIC
        }
    }

    enum class SpeedLook {
        OFF,
        DIGITAL_PILL,
        BOLD_CORNER,
        RALLY_BAR,
        MINIMAL_ARC,
        RETRO_LCD,
        ;

        companion object {
            fun fromStorage(raw: String?): SpeedLook = entries.firstOrNull { it.name == raw } ?: OFF
        }
    }

    enum class DashOpeningStyle {
        TEXT_ONLY,
        HIMALAYAN_450,
        GUERRILLA_450,
        BEAR_650,
        ;

        companion object {
            fun fromStorage(raw: String?): DashOpeningStyle = entries.firstOrNull { it.name == raw } ?: TEXT_ONLY
        }
    }

    enum class AccentLook(val argb: Int) {
        AMBER(0xFFFFB300.toInt()),
        GOLD(0xFFE1AD01.toInt()),
        ICE_WHITE(0xFFF2F0EA.toInt()),
        EMERALD(0xFF3ECF8E.toInt()),
        CYAN(0xFF2DD4BF.toInt()),
        MINT(0xFF6EE7B7.toInt()),
        ROSE(0xFFFB7185.toInt()),
        LIME(0xFFA3E635.toInt()),
        ORANGE(0xFFFB923C.toInt()),
        CRIMSON(0xFFFF5252.toInt()),
        ;

        companion object {
            fun fromStorage(raw: String?): AccentLook = entries.firstOrNull { it.name == raw } ?: AMBER
        }
    }

    /** One-tap cohesive presets styling ClockSpot, SpeedLook, accent color, and opening style together. */
    enum class DashTheme(
        val clockLook: ClockLook,
        val clockSpot: ClockSpot,
        val speedLook: SpeedLook,
        val accentLook: AccentLook,
        val openingStyle: DashOpeningStyle,
        val clockEnabled: Boolean,
    ) {
        CLASSIC_AURUM(ClockLook.CLASSIC, ClockSpot.BOTTOM_CENTER, SpeedLook.DIGITAL_PILL, AccentLook.GOLD, DashOpeningStyle.HIMALAYAN_450, true),
        STEALTH_MINIMAL(ClockLook.MINIMAL, ClockSpot.TOP_CENTER, SpeedLook.MINIMAL_ARC, AccentLook.ICE_WHITE, DashOpeningStyle.TEXT_ONLY, true),
        RALLY_LCD(ClockLook.LCD, ClockSpot.TOP_LEFT, SpeedLook.RETRO_LCD, AccentLook.AMBER, DashOpeningStyle.HIMALAYAN_450, true),
        NIGHT_NEON(ClockLook.NEON, ClockSpot.TOP_CENTER, SpeedLook.BOLD_CORNER, AccentLook.CYAN, DashOpeningStyle.GUERRILLA_450, true),
        TOURING_TEAL(ClockLook.GLASS, ClockSpot.TOP_RIGHT, SpeedLook.RALLY_BAR, AccentLook.MINT, DashOpeningStyle.BEAR_650, true),
        HIGH_CONTRAST_DAY(ClockLook.CHIPS, ClockSpot.TOP_CENTER, SpeedLook.DIGITAL_PILL, AccentLook.ORANGE, DashOpeningStyle.HIMALAYAN_450, true),
        CUSTOM(ClockLook.CLASSIC, ClockSpot.BOTTOM_CENTER, SpeedLook.OFF, AccentLook.AMBER, DashOpeningStyle.TEXT_ONLY, false),
        ;

        companion object {
            fun fromStorage(raw: String?): DashTheme = entries.firstOrNull { it.name == raw } ?: CUSTOM
        }
    }

    /** Snapshot passed to [DashHudRenderer] for both the live bike GL layer and the settings dome preview. */
    data class DashHudState(
        val semicircleMask: Boolean = false,
        val calibrationFrame: Boolean = false,
        val clockEnabled: Boolean = false,
        val clockSpot: ClockSpot = ClockSpot.BOTTOM_CENTER,
        val clockLook: ClockLook = ClockLook.CLASSIC,
        val clock24h: Boolean = true,
        val clockSeconds: Boolean = false,
        val clockShowDate: Boolean = false,
        val clockShowBattery: Boolean = true,
        val speedLook: SpeedLook = SpeedLook.OFF,
        val speedLimitKmh: Int = 0,
        val accentLook: AccentLook = AccentLook.AMBER,
        val timeText: String = "",
        val dateText: String = "",
        val batteryPercent: Int? = null,
        val speedKmh: Int? = null,
        val imperial: Boolean = false,
    ) {
        /** True if any pixel needs to be uploaded into the compositor mask/HUD texture slot. */
        val hasAnyLayer: Boolean
            get() = semicircleMask || calibrationFrame || (clockEnabled && clockSpot != ClockSpot.HIDDEN) || speedLook != SpeedLook.OFF
    }

    const val OVERSPEED_RED = 0xFFFF5252.toInt()
    const val LOW_BATTERY_AMBER = 0xFFFFB300.toInt()
    const val LOW_BATTERY_RED = 0xFFFF5252.toInt()
    const val CALIBRATION_CYAN = 0xFF00E5FF.toInt()
    val SPEED_LIMIT_RANGE = 0..200

    private const val EDGE_GAP = 10
    private const val TOP_GAP = 14
    private const val SIDE_GAP = 48

    /** Computes the top-left corner for a pill of [boxW]×[boxH] at [spot] within the curved glass. */
    fun position(spot: ClockSpot, boxW: Int, boxH: Int): Pair<Int, Int>? = when (spot) {
        ClockSpot.HIDDEN -> null
        ClockSpot.BOTTOM_CENTER -> (DashGlass.FRAME_W - boxW) / 2 to (DashGlass.FRAME_H - boxH - EDGE_GAP)
        ClockSpot.TOP_CENTER -> (DashGlass.FRAME_W - boxW) / 2 to TOP_GAP
        ClockSpot.TOP_LEFT -> SIDE_GAP to TOP_GAP
        ClockSpot.TOP_RIGHT -> (DashGlass.FRAME_W - boxW - SIDE_GAP).coerceAtLeast(0) to TOP_GAP
    }

    /** Formats a clock string from [time] according to [use24h] and [showSeconds]. */
    fun formatClockText(time: LocalTime, use24h: Boolean, showSeconds: Boolean): String {
        val pattern = when {
            use24h && showSeconds -> "HH:mm:ss"
            use24h -> "HH:mm"
            showSeconds -> "h:mm:ss a"
            else -> "h:mm a"
        }
        return time.format(DateTimeFormatter.ofPattern(pattern, Locale.US))
    }

    /** Formats a compact date badge string from [date]. */
    fun formatDateText(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))

    /** Returns red/amber warning tint on low phone battery, or [baseArgb] when healthy/unknown. */
    fun batteryColorArgb(percent: Int?, baseArgb: Int): Int = when {
        percent == null -> baseArgb
        percent <= 10 -> LOW_BATTERY_RED
        percent <= 20 -> LOW_BATTERY_AMBER
        else -> baseArgb
    }

    /** True when [speedKmh] exceeds a positive [limitKmh] threshold. */
    fun isOverspeed(speedKmh: Int?, limitKmh: Int): Boolean =
        limitKmh > 0 && speedKmh != null && speedKmh > limitKmh

    /** Places the SpeedLook badge away from [clockSpot] inside the visible semicircle dome. */
    fun speedPosition(clockSpot: ClockSpot, boxW: Int, boxH: Int): Pair<Int, Int> {
        val bottomLeft = 40 to (DashGlass.FRAME_H - boxH - EDGE_GAP)
        val bottomRight = (DashGlass.FRAME_W - boxW - 40).coerceAtLeast(0) to (DashGlass.FRAME_H - boxH - EDGE_GAP)
        val topRight = (DashGlass.FRAME_W - boxW - SIDE_GAP).coerceAtLeast(0) to TOP_GAP
        return when (clockSpot) {
            ClockSpot.BOTTOM_CENTER -> bottomRight
            ClockSpot.TOP_RIGHT -> bottomLeft
            ClockSpot.TOP_LEFT -> topRight
            else -> bottomRight
        }
    }
}
