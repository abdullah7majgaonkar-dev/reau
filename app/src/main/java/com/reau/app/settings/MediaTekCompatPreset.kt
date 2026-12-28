package com.reau.app.settings

import com.reau.app.dash.DashConfig
import com.reau.app.dash.video.VideoEncoder

/**
 * One-tap conservative video compatibility preset for MediaTek phones (or older Tripper Dash
 * firmware that restarts under heavy hardware-encoded H.264 streams).
 */
object MediaTekCompatPreset {
    /** Dash restarts seen in one ride before suggesting the compatibility preset. */
    const val SUGGEST_AFTER_DROPS = 2

    /** Conservative settings aimed at preventing dash firmware restarts on MediaTek chipsets. */
    fun apply(settings: REauSettings): REauSettings = settings.copy(
        videoEncoder = VideoEncoder.SOFTWARE,
        videoEncoderMediaTekDefault = false,
        videoPace = VideoPace.ORIGINAL,
        fpsCeiling = DashConfig.PROFILE_REDUCED_FPS,
        streamBitrateBps = DashConfig.PROFILE_REDUCED_LIGHT_BPS,
        keyframeSec = DashConfig.PROFILE_KEYFRAME_SEC,
        strongerVideo = false,
        containBigFrames = true,
    )

    /** True when [settings] already matches the conservative compatibility preset values. */
    fun isApplied(settings: REauSettings): Boolean =
        settings.videoEncoder == VideoEncoder.SOFTWARE &&
            settings.videoPace == VideoPace.ORIGINAL &&
            settings.fpsCeiling <= DashConfig.PROFILE_REDUCED_FPS &&
            settings.streamBitrateBps <= DashConfig.PROFILE_REDUCED_LIGHT_BPS &&
            !settings.strongerVideo &&
            settings.containBigFrames

    /** True when the UI should surface a one-tap hint to enable the MediaTek compatibility preset. */
    fun shouldSuggest(isMediaTek: Boolean, dashDrops: Int, settings: REauSettings): Boolean =
        isMediaTek && dashDrops >= SUGGEST_AFTER_DROPS && !isApplied(settings)
}
