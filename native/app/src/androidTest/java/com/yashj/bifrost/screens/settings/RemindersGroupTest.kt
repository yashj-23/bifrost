package com.yashj.bifrost.screens.settings

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

// N9 Task 7: Settings > Reminders.
class RemindersGroupTest {
    @get:Rule val rule = createComposeRule()

    private fun open(f: (AppState) -> AppState = { it }): TestApp {
        val app = TestApp(rule, f)
        rule.onNodeWithContentDescription("Quick capture. Hold for settings").performTouchInput { down(center); advanceEventTime(800); up() }
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        return app
    }

    private fun toggle(name: String) { rule.onNodeWithContentDescription(name).performScrollTo().performClick(); rule.waitForIdle() }

    @Test fun showsThreeRowsWithDefaultTimes() {
        open()
        rule.onNodeWithText("Reminders").performScrollTo()
        for ((name, time) in listOf("Morning" to "08:00", "Afternoon" to "14:00", "Night" to "21:30")) {
            rule.onNodeWithContentDescription(name).performScrollTo().assertIsOn()
            rule.onNodeWithContentDescription("$name reminder at $time. Change time").performScrollTo()
        }
    }

    @Test fun turningAfternoonOffSavesNull() {
        val app = open()
        toggle("Afternoon")
        assertNull(app.s.settings.reminders.afternoon)
        rule.onNodeWithContentDescription("Afternoon").assertIsOff()
        assertEquals("08:00", app.s.settings.reminders.morning)
    }

    @Test fun turningItBackOnRestores1400() {
        val app = open { it.copy(settings = it.settings.copy(reminders = it.settings.reminders.copy(afternoon = null))) }
        toggle("Afternoon")
        assertEquals("14:00", app.s.settings.reminders.afternoon)
    }

    @Test fun hintIsShown() {
        open()
        rule.onNodeWithText("If reminders come late, set Bifrost's battery use to Unrestricted.").performScrollTo()
    }
}
