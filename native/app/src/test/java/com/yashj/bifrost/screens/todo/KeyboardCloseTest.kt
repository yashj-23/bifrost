package com.yashj.bifrost.screens.todo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Final review: closing the keyboard (Back) leaves the brain-dump field, so its ring stops turning.
class KeyboardCloseTest {
    @Test fun keyboardClosingWhileFocusedLeaves() = assertTrue(leavesOnKeyboard(wasUp = true, up = false, focused = true))
    @Test fun keyboardOpeningStays() = assertFalse(leavesOnKeyboard(wasUp = false, up = true, focused = true))
    @Test fun notFocusedNothingToLeave() = assertFalse(leavesOnKeyboard(wasUp = true, up = false, focused = false))
    // Focus lands before the keyboard comes up: that first "keyboard down" moment must not leave.
    @Test fun keyboardNotYetUpStays() = assertFalse(leavesOnKeyboard(wasUp = false, up = false, focused = true))
}
