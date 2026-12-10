package com.yashj.bifrost.screens.todo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.addRoutine
import com.yashj.bifrost.domain.isTicked
import com.yashj.bifrost.domain.routinesForToday
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Routines
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.Instant

// Routines, level 3 (web RoutinesPage.tsx). 2026-12-10 is a Thursday.
class RoutinesPageTest {
    @get:Rule val rule = createComposeRule()

    private fun open(f: (AppState) -> AppState = { it }) = TestApp(rule, f).open(Section(SectionId.Todo), Routines)

    private val weekend: (AppState) -> AppState = { addRoutine(it, "Weekend run", null, Instant.parse("2026-12-01T08:00:00Z"), listOf(0, 6)) }

    @Test fun onlyTodaysRoutines() {
        val app = open(weekend)
        val today = routinesForToday(app.s, app.today)
        assertTrue(today.isNotEmpty())
        for (r in today) rule.onNodeWithText(r.name).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Weekend run").assertDoesNotExist()
    }

    @Test fun nothingToday() {
        open { s -> s.copy(routines = s.routines.map { it.copy(days = listOf(0)) }) }
        rule.onNodeWithText("Nothing today. Add a routine below.").assertIsDisplayed()
    }

    @Test fun tickThenNextDayUnticked() {
        val app = open()
        val r = routinesForToday(app.s, app.today).first()
        rule.onNodeWithText(r.name).performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(isTicked(app.s, r.id, app.today))
        assertTrue(Moment.On in app.feel.played)
        app.now = app.now.plus(Duration.ofDays(1))
        rule.runOnIdle { app.store.onDayCheck() }
        // The new day re-plans and may reorder the list: let the screen settle before tapping a row again.
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        val tomorrow = app.store.today.value
        assertFalse(isTicked(app.s, r.id, tomorrow))
        rule.onNodeWithText(r.name).performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(isTicked(app.s, r.id, tomorrow))
    }

    @Test fun addRoutine() {
        val app = open()
        val n = app.s.routines.size
        rule.onNodeWithContentDescription("New routine").performScrollTo().performTextInput("Stretch 5 min")
        rule.onNodeWithContentDescription("New routine").performImeAction()
        rule.waitForIdle()
        assertEquals(n + 1, app.s.routines.size)
        assertEquals("Stretch 5 min", app.s.routines.last().name)
        rule.onNodeWithText("Stretch 5 min").performScrollTo().assertIsDisplayed()
    }

    @Test fun longPressOpensRoutineSheet() {
        val app = open()
        val r = routinesForToday(app.s, app.today).first()
        rule.onNodeWithText(r.name).performScrollTo().performTouchInput { longClick() }
        rule.waitForIdle()
        assertEquals(RoutineEdit(r.id), app.store.ui.value.sheet)
    }
}
