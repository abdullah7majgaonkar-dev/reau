package com.reau.app.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTagMarkTest {
    @Test
    fun `records structured line and enforces cooldown window`() {
        val mark = ScreenTagMark(cooldownMs = 2_000L)
        val first = mark.record(
            nowMs = 1_000L,
            predicted = ScreenNet.Screen.MENU,
            confidence = 0.873f,
            reader = BarJudge.Reader.BAR_NET,
            actual = ScreenTagMark.TagKind.MEDIA,
            nightTheme = true,
            androidAutoVersion = "18.3.0",
        )
        assertTrue(first != null && first.contains("actual=MEDIA") && first.contains("conf=0.87") && first.contains("reader=BAR_NET"))
        assertNull(mark.record(2_000L, ScreenNet.Screen.MENU, 0.8f, BarJudge.Reader.BAR_NET, ScreenTagMark.TagKind.MAP, false, "18.3.0"))
        val later = mark.record(3_500L, ScreenNet.Screen.MENU, 0.91f, BarJudge.Reader.BAR, ScreenTagMark.TagKind.MAP, false, "18.3.0")
        assertEquals(true, later?.contains("actual=MAP"))
    }
}
