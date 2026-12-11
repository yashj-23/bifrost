package com.yashj.bifrost.screens.todo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.doubleClick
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
import androidx.compose.ui.test.swipeUp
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
        hold(r.name)
        assertTrue(isTicked(app.s, r.id, app.today))
        assertTrue(Moment.On in app.feel.played)
        app.now = app.now.plus(Duration.ofDays(1))
        rule.runOnIdle { app.store.onDayCheck() }
        // The new day re-plans and may reorder the list: let the screen settle before tapping a row again.
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        val tomorrow = app.store.today.value
        assertFalse(isTicked(app.s, r.id, tomorrow))
        hold(r.name)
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

    private fun hold(name: String, ms: Long = 900) {
        rule.onNodeWithText(name).performScrollTo().performTouchInput { down(center); advanceEventTime(ms); up() }
        rule.waitForIdle()
    }

    // Yash (N3 feedback 16): routines tick by hold, so a stray tap ticks nothing.
    @Test fun routineTapDoesNotTick() {
        val app = open()
        val r = routinesForToday(app.s, app.today).first()
        rule.onNodeWithText(r.name).performScrollTo().performClick()
        rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        assertFalse(isTicked(app.s, r.id, app.today))
        rule.onNodeWithText("Hold to tick").assertExists()
    }

    @Test fun routineHoldTicks() {
        val app = open()
        val r = routinesForToday(app.s, app.today).first()
        hold(r.name)
        assertTrue(isTicked(app.s, r.id, app.today))
        assertTrue(Moment.On in app.feel.played)
        hold(r.name)
        assertFalse(isTicked(app.s, r.id, app.today))
    }

    // Review Focus 4: letting go early ticks nothing.
    @Test fun routineEarlyReleaseNoTick() {
        val app = open()
        val r = routinesForToday(app.s, app.today).first()
        hold(r.name, 300)
        rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        assertFalse(isTicked(app.s, r.id, app.today))
    }

    // Final review: a scroll or quick touch that starts on a row must not buzz, sound or fill.
    @Test fun scrollOrQuickTouchNoHoldFeel() {
        val app = open()
        val r = routinesForToday(app.s, app.today).first()
        rule.onNodeWithText(r.name).performScrollTo().performTouchInput { down(center); advanceEventTime(60); up() }
        rule.onNodeWithText(r.name).performTouchInput { swipeUp(durationMillis = 200) }
        rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        assertEquals(0, app.feel.holds)
        assertFalse(isTicked(app.s, r.id, app.today))
    }

    @Test fun doubleTapOpensRoutineSheet() {
        val app = open()
        val r = routinesForToday(app.s, app.today).first()
        rule.onNodeWithText(r.name).performScrollTo().performTouchInput { doubleClick() }
        rule.waitForIdle()
        assertEquals(RoutineEdit(r.id), app.store.ui.value.sheet)
    }
}
