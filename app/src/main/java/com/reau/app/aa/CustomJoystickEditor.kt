package com.reau.app.aa

/**
 * Pure helper for per-button custom joystick remapping on top of [JoystickBindings] and
 * [JoystickProfile], preventing edits to dash-reserved keys or disallowed slot actions.
 */
object CustomJoystickEditor {
    /** Slots the rider is allowed to customize (one-tap, non-reserved controls). */
    fun editableSlots(): List<JoystickBindings.Slot> =
        JoystickBindings.SLOTS.filter { it.gesture == JoystickBindings.Gesture.ONCE && !JoystickBindings.isLocked(it) }

    /** Actions allowed for [slot]; empty when [slot] is locked or gesture is unsupported. */
    fun allowedActions(slot: JoystickBindings.Slot): List<JoystickBindings.Action> {
        if (slot.gesture != JoystickBindings.Gesture.ONCE || JoystickBindings.isLocked(slot)) return emptyList()
        return JoystickBindings.Action.entries.filter { it.allowedAt(slot) }
    }

    /** Assigns [action] to [slot] if valid, returning the updated bindings or null if rejected. */
    fun assign(bindings: JoystickBindings, slot: JoystickBindings.Slot, action: JoystickBindings.Action): JoystickBindings? {
        if (slot.gesture != JoystickBindings.Gesture.ONCE || JoystickBindings.isLocked(slot) || !action.allowedAt(slot)) return null
        return bindings.with(slot, action)
    }

    /** Swaps the actions of two editable slots when both actions are valid in the opposite slot. */
    fun swap(bindings: JoystickBindings, first: JoystickBindings.Slot, second: JoystickBindings.Slot): JoystickBindings? {
        if (first.gesture != JoystickBindings.Gesture.ONCE || second.gesture != JoystickBindings.Gesture.ONCE) return null
        if (JoystickBindings.isLocked(first) || JoystickBindings.isLocked(second)) return null
        val a = bindings[first]
        val b = bindings[second]
        if (!b.allowedAt(first) || !a.allowedAt(second)) return null
        return bindings.with(first, b).with(second, a)
    }

    /** Cycles to the next [JoystickProfile] preset in declaration order. */
    fun nextProfile(current: JoystickProfile): JoystickProfile {
        val all = JoystickProfile.entries
        return all[(current.ordinal + 1) % all.size]
    }
}
