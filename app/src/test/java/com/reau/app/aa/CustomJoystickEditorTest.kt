package com.reau.app.aa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomJoystickEditorTest {
    @Test
    fun `rejects locked slots and disallowed info ring assignment`() {
        val lockedMapUp = JoystickBindings.Slot(JoystickBindings.Mode.MAP, JoystickBindings.Control.UP, JoystickBindings.Gesture.ONCE)
        val mediaLeft = JoystickBindings.Slot(JoystickBindings.Mode.MEDIA, JoystickBindings.Control.LEFT, JoystickBindings.Gesture.ONCE)
        assertTrue(CustomJoystickEditor.allowedActions(lockedMapUp).isEmpty())
        assertNull(CustomJoystickEditor.assign(JoystickBindings.DEFAULT, lockedMapUp, JoystickBindings.Action.HOME))
        assertNull(CustomJoystickEditor.assign(JoystickBindings.DEFAULT, mediaLeft, JoystickBindings.Action.INFO_RING))

        val updated = CustomJoystickEditor.assign(JoystickBindings.DEFAULT, mediaLeft, JoystickBindings.Action.PREVIOUS_SONG)
        assertNotNull(updated)
        assertEquals(JoystickBindings.Action.PREVIOUS_SONG, updated?.get(mediaLeft))
    }

    @Test
    fun `swap exchanges valid slots and refuses swapping info ring out of its slot`() {
        val left = JoystickBindings.Slot(JoystickBindings.Mode.MEDIA, JoystickBindings.Control.LEFT, JoystickBindings.Gesture.ONCE)
        val right = JoystickBindings.Slot(JoystickBindings.Mode.MEDIA, JoystickBindings.Control.RIGHT, JoystickBindings.Gesture.ONCE)
        val swapped = CustomJoystickEditor.swap(JoystickBindings.DEFAULT, left, right)
        assertNotNull(swapped)
        assertEquals(JoystickBindings.Action.WHEEL_NEXT, swapped?.get(left))
        assertEquals(JoystickBindings.Action.WHEEL_PREVIOUS, swapped?.get(right))

        assertNull(CustomJoystickEditor.swap(JoystickBindings.DEFAULT, JoystickBindings.INFO_RING_SLOT, left))
    }

    @Test
    fun `nextProfile wraps around all presets`() {
        assertEquals(JoystickProfile.MAP_AND_MUSIC, CustomJoystickEditor.nextProfile(JoystickProfile.FULL))
        assertEquals(JoystickProfile.MAP_ONLY_MEDIA, CustomJoystickEditor.nextProfile(JoystickProfile.MAP_AND_MUSIC))
        assertEquals(JoystickProfile.FULL, CustomJoystickEditor.nextProfile(JoystickProfile.MAP_ONLY_MEDIA))
    }
}
