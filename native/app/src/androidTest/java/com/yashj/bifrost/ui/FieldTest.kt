package com.yashj.bifrost.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertIsDisplayed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

// Port of src/ui/Field.test.tsx on a device: the counter and the cut toast.
class FieldTest {
    @get:Rule val rule = createComposeRule()

    private var value = ""
    private val toasts = mutableListOf<String>()

    private fun start(initial: String, max: Int = 100) {
        value = initial
        rule.setContent {
            var v by remember { mutableStateOf(initial) }
            Field(v, max, onChange = { v = it; value = it }, onCutToast = { toasts += it }, placeholder = "New card")
        }
    }

    @Test fun counterShowsAt81Of100() {
        start("a".repeat(81))
        rule.onNodeWithText("81/100").assertIsDisplayed()
    }

    @Test fun pasteOverLimitCutsAndToasts() {
        start("")
        rule.onNodeWithTag("field").performTextInput("x".repeat(150))
        rule.waitForIdle()
        assertEquals("x".repeat(100), value)
        assertEquals(listOf("Cut to 100 characters"), toasts)
    }
}
