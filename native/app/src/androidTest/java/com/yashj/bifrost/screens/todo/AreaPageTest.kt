package com.yashj.bifrost.screens.todo

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.addArea
import com.yashj.bifrost.domain.addStep
import com.yashj.bifrost.domain.laterSteps
import com.yashj.bifrost.domain.markDone
import com.yashj.bifrost.domain.nextStep
import com.yashj.bifrost.domain.orderedAreas
import com.yashj.bifrost.domain.todaySteps
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Area
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.Instant

// An area, level 3 (web AreaPage.test.tsx).
class AreaPageTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun open(f: (AppState) -> AppState = { it }, pick: (AppState) -> String = { orderedAreas(it)[0].id }): Pair<TestApp, String> {
        val app = TestApp(rule, f)
        val id = pick(app.s)
        app.open(Section(SectionId.Todo), Area(id))
        return app to id
    }

    private fun holdDone(ms: Long = 700) {
        rule.onNodeWithText("Hold to mark done").performScrollTo().performTouchInput { down(center); advanceEventTime(ms); up() }
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
    }

    @Test fun holdNextMarksDoneAndShowsToast() {
        val (app, id) = open()
        val next = nextStep(app.s, id, app.today)!!
        holdDone()
        assertEquals(app.today, app.s.steps.first { it.id == next.id }.doneOn)
        assertTrue(app.store.ui.value.toasts.any { it.text == DONE_TOAST })
        assertTrue(Moment.Done in app.feel.played)
        assertNotEquals(next.id, nextStep(app.s, id, app.today)?.id)
    }

    // Phone check: hold-to-done works again and again (the M13 took only the first).
    @Test fun holdTwiceMarksTwoDone() {
        val (app, id) = open()
        val first = nextStep(app.s, id, app.today)!!
        holdDone()
        rule.mainClock.advanceTimeBy(3000)
        val second = nextStep(app.s, id, app.today)!!
        holdDone()
        assertEquals(app.today, app.s.steps.first { it.id == first.id }.doneOn)
        assertEquals(app.today, app.s.steps.first { it.id == second.id }.doneOn)
    }

    @Test fun todayShowsAtMost3Open() {
        val more: (AppState) -> AppState = { s0 ->
            val a = orderedAreas(s0)[0].id
            (1..4).fold(s0) { s, n -> addStep(s, a, "Extra $n", "2026-12-10", false) }
        }
        val (app, id) = open(more)
        val today = todaySteps(app.s, id, app.today)
        val later = laterSteps(app.s, id, app.today)
        assertEquals(3, today.count { it.doneOn == null })
        assertTrue(later.isNotEmpty())
        rule.onNodeWithText("Today · max 3").performScrollTo().assertIsDisplayed()
        // The first open step shows twice: on NEXT and in its row.
        for (x in today) assertTrue(rule.onAllNodesWithText(x.text).fetchSemanticsNodes().isNotEmpty())
        for (x in later) rule.onNodeWithText(x.text).assertDoesNotExist()
        rule.onNodeWithText("Later · ${later.size} more").performScrollTo().performClick()
        for (x in later) rule.onNodeWithText(x.text).performScrollTo().assertIsDisplayed()
    }

    @Test fun leaveNoteHiddenFromNextUntilTomorrow() {
        val (app, id) = open()
        val next = nextStep(app.s, id, app.today)!!
        rule.onNodeWithContentDescription("Next step for later").performScrollTo().performTextInput("Redo question 4")
        rule.onNodeWithContentDescription("Next step for later").performImeAction()
        rule.waitForIdle()
        assertTrue(app.store.ui.value.toasts.any { it.text == "Saved for tomorrow" })
        val note = app.s.steps.single { it.text == "Redo question 4" }
        assertEquals(next.id, nextStep(app.s, id, app.today)!!.id)
        rule.onNodeWithText("Later · ", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("from past you").performScrollTo().assertIsDisplayed()
        // Tomorrow it is first.
        app.now = app.now.plus(Duration.ofDays(1))
        rule.runOnIdle { app.store.onDayCheck() }
        rule.waitForIdle()
        assertEquals(note.id, nextStep(app.s, id, app.store.today.value)!!.id)
        assertTrue(rule.onAllNodesWithText("Redo question 4").fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun longPressEditStep() {
        val (app, id) = open()
        val x = todaySteps(app.s, id, app.today).last()
        rule.onNodeWithText(x.text).performScrollTo().performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithText("Edit").performClick()
        rule.onNodeWithContentDescription("Edit step").performTextClearance()
        rule.onNodeWithContentDescription("Edit step").performTextInput("Changed step")
        rule.onNodeWithContentDescription("Edit step").performImeAction()
        rule.waitForIdle()
        assertEquals("Changed step", app.s.steps.first { it.id == x.id }.text)
        assertNull(app.store.ui.value.sheet)
    }

    @Test fun deleteStepUndo() {
        val (app, id) = open()
        val x = todaySteps(app.s, id, app.today).last()
        rule.onNodeWithText(x.text).performScrollTo().performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithText("Delete").performClick()
        rule.waitForIdle()
        assertTrue(app.s.steps.none { it.id == x.id })
        val t = app.store.ui.value.toasts.single { it.text == "Step deleted" }
        rule.runOnIdle { t.action!!.run() }
        assertTrue(app.s.steps.any { it.id == x.id })
    }

    // Review Focus 1: every step done.
    @Test fun allDone() {
        val done: (AppState) -> AppState = { s0 ->
            val a = orderedAreas(s0)[0].id
            s0.steps.filter { it.areaId == a }.fold(s0) { s, x -> markDone(s, x.id, "2026-12-10") }
        }
        val (app, id) = open(done)
        rule.onNodeWithText("All done for today").assertIsDisplayed()
        rule.onNodeWithText("Hold to mark done").assertDoesNotExist()
        for (x in todaySteps(app.s, id, app.today)) assertTrue(rule.onAllNodesWithText(x.text).fetchSemanticsNodes().isNotEmpty())
        assertTrue(todaySteps(app.s, id, app.today).isNotEmpty())
    }

    private val empty: (AppState) -> AppState = { addArea(it, "Music", null, Instant.parse("2026-12-10T08:00:00Z")) }

    // Review Focus 2: a brand-new area.
    @Test fun emptyArea() {
        open(empty) { s -> s.areas.single { it.name == "Music" }.id }
        rule.onNodeWithText("Write your first step below").assertIsDisplayed()
        rule.waitUntil(3000) { runCatching { rule.onNodeWithContentDescription("New step").assertIsFocused() }.isSuccess }
    }

    // Review Focus 5: the keyboard must not cover the add box.
    @Test fun addBoxVisibleWithIme() {
        open(empty) { s -> s.areas.single { it.name == "Music" }.id }
        val view = rule.activity.window.decorView
        fun ime() = ViewCompat.getRootWindowInsets(view)?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
        rule.waitUntil(5000) { ime() > 0 }
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        val box = rule.onNodeWithContentDescription("New step").fetchSemanticsNode().boundsInWindow
        assertTrue("box bottom ${box.bottom} vs ime top ${view.height - ime()}", box.bottom <= view.height - ime())
    }
}
