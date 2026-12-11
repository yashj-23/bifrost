package com.yashj.bifrost.screens.streaks

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.addDays
import com.yashj.bifrost.domain.allIdentityDays
import com.yashj.bifrost.domain.identityDays
import com.yashj.bifrost.domain.perTickCounts
import com.yashj.bifrost.domain.streakStats
import com.yashj.bifrost.domain.toggleTick
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.nav.Streak
import com.yashj.bifrost.screens.identity.IdentityEdit
import com.yashj.bifrost.screens.todo.RoutineEdit
import com.yashj.bifrost.ui.dayLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// The big streak page and the routine sheet (web BigStreak.test.tsx, RoutinesPage.test.tsx).
class BigStreakTest {
    @get:Rule val rule = createComposeRule()

    private val today = "2026-12-10"

    /** The first identity started 20 days ago; some ticks on the last 12 days (k = day % 4, plus Thought every day). */
    private val history: (AppState) -> AppState = { s0 ->
        val id = s0.identities[0].id
        var s = s0.copy(identities = s0.identities.map { if (it.id == id) it.copy(createdAt = "2026-11-20T08:00:00Z") else it })
        for (n in 0 until 12) {
            val d = addDays(today, -n)
            s = toggleTick(s, id, 0, d)
            if (n % 4 != 0) s = toggleTick(s, id, n % 4, d)
        }
        s
    }

    private fun big(f: (AppState) -> AppState = history, routine: Boolean = false): Pair<TestApp, String> {
        val app = TestApp(rule, f)
        val id = if (routine) app.s.routines[0].id else app.s.identities[0].id
        app.open(Section(SectionId.Streaks), Streak(id, routine))
        return app to id
    }

    @Test fun numbersMatchStreakStats() {
        val (app, id) = big()
        val s = app.s
        val zone = app.store.zone()
        val all = streakStats(allIdentityDays(s, id, today, zone), s.settings.streakMinTicks, today)
        val win = streakStats(identityDays(s, id, today, zone), s.settings.streakMinTicks, today)
        assertEquals(12, all.current)
        rule.onNodeWithContentDescription("${all.current} day streak").assertIsDisplayed()
        rule.onNodeWithContentDescription("${all.best} best").assertIsDisplayed()
        rule.onNodeWithContentDescription("${win.counted} of 31 days").assertIsDisplayed()
        rule.onNodeWithContentDescription("${win.blooms} full blooms").assertIsDisplayed()
    }

    @Test fun tapDayShowsItsLabel() {
        val (app, id) = big()
        rule.onNodeWithContentDescription("Last 31 days").performScrollTo().performClick() // the middle cell
        rule.waitForIdle()
        val labels = identityDays(app.s, id, today, app.store.zone()).map { dayLabel(it) }
        val shown = app.store.ui.value.toasts.map { it.text }
        assertTrue("toast $shown", shown.any { it in labels })
    }

    @Test fun tickBarsMatchPerTickCounts() {
        val (app, id) = big()
        val counts = perTickCounts(app.s, id, today, app.store.zone())
        assertEquals(12, counts[0])
        for ((k, n) in listOf("Thought", "Choice", "Behavior", "Feeling").withIndex()) {
            rule.onNodeWithContentDescription("$n: ${counts[k]} of 31 days").performScrollTo().assertIsDisplayed()
        }
    }

    @Test fun routinePageHidesTickBars() {
        big(routine = true)
        rule.onNodeWithText("How a day grows").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Which ticks you kept").assertDoesNotExist()
    }

    @Test fun identityEditOpensEditIdentity() {
        val (app, id) = big()
        val name = app.s.identities.first { it.id == id }.name
        rule.onNodeWithContentDescription("Edit $name").performClick()
        rule.waitForIdle()
        assertEquals(IdentityEdit(id), app.store.ui.value.sheet)
    }

    @Test fun routineDaysChangeKeepsHistory() {
        val (app, id) = big({ s -> s.copy(routineLog = s.routineLog + (s.routines[0].id to listOf("2026-12-08", "2026-12-09"))) }, routine = true)
        val name = app.s.routines.first { it.id == id }.name
        rule.onNodeWithContentDescription("Edit $name").performClick()
        rule.waitForIdle()
        assertEquals(RoutineEdit(id), app.store.ui.value.sheet)
        rule.onNodeWithText("Mon").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Routine name").performTextClearance()
        rule.onNodeWithContentDescription("Routine name").performTextInput("Water 3 L")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.waitForIdle()
        val r = app.s.routines.first { it.id == id }
        assertEquals("Water 3 L", r.name)
        assertEquals(listOf(0, 2, 3, 4, 5, 6), r.days.sorted())
        assertEquals(listOf("2026-12-08", "2026-12-09"), app.s.routineLog[id])
    }

    @Test fun archivingRoutineGoesBackAndDropsCard() {
        val (app, id) = big(routine = true)
        val name = app.s.routines.first { it.id == id }.name
        rule.onNodeWithContentDescription("Edit $name").performClick()
        rule.onNodeWithText("Archive routine").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(app.s.routines.first { it.id == id }.archived)
        assertEquals(listOf(Section(SectionId.Streaks)), app.nav.stack)
        rule.onNodeWithContentDescription("Open $name").assertDoesNotExist()
    }

    @Test fun newRoutineViaSheetAppearsInStreaks() {
        val app = TestApp(rule).open(Section(SectionId.Streaks))
        rule.runOnIdle { app.store.openSheet(RoutineEdit(null)) }
        rule.onNodeWithText("New routine").assertIsDisplayed()
        rule.onNodeWithText("Archive routine").assertDoesNotExist()
        rule.onNodeWithContentDescription("Routine name").performTextInput("Stretch")
        rule.onNodeWithText("Create").performScrollTo().performClick()
        rule.waitForIdle()
        val r = app.s.routines.single { it.name == "Stretch" }
        assertEquals((0..6).toList(), r.days.sorted())
        assertFalse(r.archived)
        rule.onNodeWithContentDescription("Open Stretch").also { app.scrollPageTo(it) }.assertIsDisplayed()
    }
}
