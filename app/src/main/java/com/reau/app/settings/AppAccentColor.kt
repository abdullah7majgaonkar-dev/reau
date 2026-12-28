package com.reau.app.settings

/**
 * Selectable app accent palettes layered on top of REau's dark/light neutral surfaces.
 *
 * [GOLD] preserves the exact original Aurum palette as the default so existing contrast and
 * visual invariants remain unchanged unless the rider picks another color.
 */
enum class AppAccentColor(
    val primaryArgb: Long,
    val softArgb: Long,
    val darkContainerArgb: Long,
    val lightContainerArgb: Long,
    val darkOutlineVariantArgb: Long,
) {
    GOLD(
        primaryArgb = 0xFFE1AD01L,
        softArgb = 0xFFC5A059L,
        darkContainerArgb = 0xFF2B2510L,
        lightContainerArgb = 0xFFEBE0C3L,
        darkOutlineVariantArgb = 0xFF393122L,
    ),
    BLUE(
        primaryArgb = 0xFF5B9CF5L,
        softArgb = 0xFF7BA6DFL,
        darkContainerArgb = 0xFF1B232DL,
        lightContainerArgb = 0xFFDBDEE0L,
        darkOutlineVariantArgb = 0xFF29333FL,
    ),
    EMERALD(
        primaryArgb = 0xFF3ECF8EL,
        softArgb = 0xFF62B890L,
        darkContainerArgb = 0xFF172921L,
        lightContainerArgb = 0xFFD7E4D4L,
        darkOutlineVariantArgb = 0xFF24372EL,
    ),
    CRIMSON(
        primaryArgb = 0xFFEF5350L,
        softArgb = 0xFFD68280L,
        darkContainerArgb = 0xFF2D1A19L,
        lightContainerArgb = 0xFFECD5CCL,
        darkOutlineVariantArgb = 0xFF3D2B2AL,
    ),
    COPPER(
        primaryArgb = 0xFFF28C38L,
        softArgb = 0xFFD49A6AL,
        darkContainerArgb = 0xFF2D2117L,
        lightContainerArgb = 0xFFEDDCC9L,
        darkOutlineVariantArgb = 0xFF3D3025L,
    ),
    TEAL(
        primaryArgb = 0xFF2DD4BFL,
        softArgb = 0xFF62B8AEL,
        darkContainerArgb = 0xFF152927L,
        lightContainerArgb = 0xFFD5E5D9L,
        darkOutlineVariantArgb = 0xFF243734L,
    ),
    VIOLET(
        primaryArgb = 0xFFA78BFAL,
        softArgb = 0xFF9C89CCL,
        darkContainerArgb = 0xFF24212EL,
        lightContainerArgb = 0xFFE4DCE0L,
        darkOutlineVariantArgb = 0xFF302C3BL,
    ),
    ;

    companion object {
        val DEFAULT: AppAccentColor = GOLD

        fun fromStorage(raw: String?): AppAccentColor =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}
