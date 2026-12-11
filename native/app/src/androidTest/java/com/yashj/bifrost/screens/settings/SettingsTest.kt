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
import com.yashj.bifrost.domain.archiveArea
import com.yashj.bifrost.domain.previewRuleChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// The Settings sheet (web Settings.test.tsx, StreakRule.test.tsx), opened by holding quick capture.
class SettingsTest {
    @get:Rule val rule = createComposeRule()

    private fun open(f: (AppState) -> AppState = { it }): TestApp {
        val app = TestApp(rule, f)
        rule.onNodeWithContentDescription("Quick capture. Hold for settings").performTouchInput { down(center); advanceEventTime(800); up() }
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        return app
    }

    private fun tap(text: String) { rule.onNodeWithText(text).performScrollTo().performClick(); rule.waitForIdle() }

    @Test fun holdOpensSettings() {
        val app = open()
        assertEquals(Settings, app.store.ui.value.sheet)
        rule.onNodeWithText("Last backup: never").performScrollTo()
        rule.onNodeWithText("Version 0.9.0-next").performScrollTo()
    }

    @Test fun dailyBackupTogglePersists() {
        val app = open()
        val was = app.s.settings.autoBackup
        rule.onNodeWithContentDescription("Daily backup").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals(!was, app.s.settings.autoBackup)
        if (was) rule.onNodeWithContentDescription("Daily backup").assertIsOff() else rule.onNodeWithContentDescription("Daily backup").assertIsOn()
    }

    // Review Focus 4: picking a rule shows what would change; Cancel changes nothing, Apply saves it.
    @Test fun rulePreviewAndCancel() {
        val app = open()
        val min = app.s.settings.streakMinTicks
        val other = if (min == 1) 2 else 1
        tap(if (other == 1) "1 tick" else "$other ticks")
        val changes = previewRuleChange(app.s, other, app.today, app.store.zone())
        if (changes.isEmpty()) rule.onNodeWithText("No streak changes.").performScrollTo()
        else for (c in changes) rule.onNodeWithText("${c.name}: ${c.from} → ${c.to} days").performScrollTo()
        tap("Cancel")
        assertEquals(min, app.s.settings.streakMinTicks)
        tap(if (other == 1) "1 tick" else "$other ticks")
        tap("Apply")
        assertEquals(other, app.s.settings.streakMinTicks)
    }

    // Yash (N3 feedback 5): archived things can be found and brought back.
    @Test fun restoreArchivedArea() {
        lateinit var name: String
        val app = open { s -> name = s.areas[0].name; archiveArea(s, s.areas[0].id) }
        val id = app.s.areas.first { it.name == name }.id
        assertTrue(app.s.areas.first { it.id == id }.archived)
        rule.onNodeWithContentDescription("Restore $name").performScrollTo().performClick(); rule.waitForIdle()
        assertFalse(app.s.areas.first { it.id == id }.archived)
        assertTrue(app.store.ui.value.toasts.any { it.text == "$name is back" })
    }

    @Test fun nothingArchivedSaysSo() {
        open()
        rule.onNodeWithText("Nothing archived.").performScrollTo()
    }
}
