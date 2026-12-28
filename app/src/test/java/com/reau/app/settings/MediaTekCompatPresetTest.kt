package com.reau.app.settings

import com.reau.app.dash.DashConfig
import com.reau.app.dash.video.VideoEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaTekCompatPresetTest {
    @Test
    fun `apply switches to conservative software encoding and marks preset applied`() {
        val base = REauSettings(
            videoEncoder = VideoEncoder.PHONE,
            videoPace = VideoPace.REAU,
            fpsCeiling = DashConfig.PROFILE_FULL_FPS,
            streamBitrateBps = DashConfig.PROFILE_FULL_BPS,
            strongerVideo = true,
            containBigFrames = false,
        )
        assertFalse(MediaTekCompatPreset.isApplied(base))

        val compat = MediaTekCompatPreset.apply(base)
        assertEquals(VideoEncoder.SOFTWARE, compat.videoEncoder)
        assertEquals(VideoPace.ORIGINAL, compat.videoPace)
        assertEquals(DashConfig.PROFILE_REDUCED_FPS, compat.fpsCeiling)
        assertEquals(DashConfig.PROFILE_REDUCED_LIGHT_BPS, compat.streamBitrateBps)
        assertFalse(compat.strongerVideo)
        assertTrue(compat.containBigFrames)
        assertTrue(MediaTekCompatPreset.isApplied(compat))
    }

    @Test
    fun `shouldSuggest triggers only on MediaTek phones with repeated drops when not applied`() {
        val normal = REauSettings(videoEncoder = VideoEncoder.PHONE, strongerVideo = true)
        assertFalse(MediaTekCompatPreset.shouldSuggest(isMediaTek = false, dashDrops = 5, settings = normal))
        assertFalse(MediaTekCompatPreset.shouldSuggest(isMediaTek = true, dashDrops = 1, settings = normal))
        assertTrue(MediaTekCompatPreset.shouldSuggest(isMediaTek = true, dashDrops = 2, settings = normal))
        assertFalse(MediaTekCompatPreset.shouldSuggest(isMediaTek = true, dashDrops = 5, settings = MediaTekCompatPreset.apply(normal)))
    }
}
