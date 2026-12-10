package com.yashj.bifrost.screens.todo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.DumpItem
import com.yashj.bifrost.domain.DumpType
import com.yashj.bifrost.domain.FolderKind
import com.yashj.bifrost.domain.TodoTab
import com.yashj.bifrost.domain.addDump
import com.yashj.bifrost.domain.orderedAreas
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.screens.home.DumpIt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

// The brain dump, Sort it and quick capture (web DumpPane.test.tsx, SortSheet, DumpItSheet, Fab).
class DumpTest {
    @get:Rule val rule = createComposeRule()

    private fun items(vararg t: String): (AppState) -> AppState = { s ->
        s.copy(dump = t.mapIndexed { i, x -> DumpItem("d$i", x, DumpType.Task, "2026-12-10T08:00:00Z") }, settings = s.settings.copy(todoTab = TodoTab.Dump))
    }

    private fun open(f: (AppState) -> AppState) = TestApp(rule, f).open(Section(SectionId.Todo))

    private fun sort() {
        rule.onNodeWithText("Sort it").performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun tap(text: String) {
        rule.onNodeWithText(text).performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test fun addDumpWithType() {
        val app = open(items())
        rule.onNodeWithText("Empty. Your head is clear.").assertIsDisplayed()
        rule.onNodeWithContentDescription("Brain dump").performClick()
        tap("Worry")
        rule.onNodeWithText("Worry").assertIsSelected()
        rule.onNodeWithContentDescription("Brain dump").performTextInput("Pay rent")
        rule.onNodeWithContentDescription("Brain dump").performImeAction()
        rule.waitForIdle()
        assertEquals("Pay rent", app.s.dump[0].text)
        assertEquals(DumpType.Worry, app.s.dump[0].type)
        rule.onNodeWithText("Pay rent").assertIsDisplayed()
        rule.onNodeWithText("1 item · about 1 min").assertIsDisplayed()
    }

    // Yash (N3 feedback 18): the type chips stay hidden until the field is tapped, then come in.
    @Test fun chipsHiddenUntilFocus() {
        open(items())
        for (c in listOf("Task", "Idea", "Worry", "Question", "Note")) rule.onNodeWithText(c).assertDoesNotExist()
        rule.onNodeWithContentDescription("Brain dump").performClick()
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        for (c in listOf("Task", "Idea", "Worry", "Question", "Note")) rule.onNodeWithText(c).assertIsDisplayed()
        rule.onNodeWithText("Task").assertIsSelected()
    }

    @Test fun sortToAreaAddsLastStep() {
        val app = open(items("Read chapter 2"))
        val area = orderedAreas(app.s)[0]
        sort()
        rule.onNodeWithText("1 of 1 · where does this go?").assertIsDisplayed()
        tap("${area.name} · later")
        assertTrue(app.s.dump.isEmpty())
        assertEquals("Read chapter 2", app.s.steps.filter { it.areaId == area.id }.maxBy { it.order }.text)
        assertTrue(app.store.ui.value.toasts.any { it.text == "Brain dump is clear" })
        assertNull(app.store.ui.value.sheet)
    }

    @Test fun sortToNotesAddsNoteCard() {
        val app = open(items("Mum's birthday is 4 May"))
        sort()
        tap("Notes")
        val notes = app.s.folders.first { it.kind == FolderKind.Notes }
        assertTrue(app.s.cards.any { it.folderId == notes.id && it.text == "Mum's birthday is 4 May" })
        assertTrue(app.s.dump.isEmpty())
    }

    @Test fun binDeletesWithUndo() {
        val app = open(items("Old thought"))
        sort()
        tap("Bin it")
        assertTrue(app.s.dump.isEmpty())
        val t = app.store.ui.value.toasts.single { it.text == "Binned" }
        rule.runOnIdle { t.action!!.run() }
        assertEquals(listOf("Old thought"), app.s.dump.map { it.text })
    }

    @Test fun keywordSuggestionFirst() {
        val app = open { s ->
            val gym = s.areas.first { it.name == "Gym" }
            items("Buy SQUAT shoes")(s.copy(areas = s.areas.map { if (it.id == gym.id) it.copy(keywords = listOf("squat")) else it }))
        }
        sort()
        val sug = rule.onNodeWithText("Move to Gym?").fetchSemanticsNode().boundsInRoot
        val first = rule.onNodeWithText("${orderedAreas(app.s)[0].name} · later").fetchSemanticsNode().boundsInRoot
        assertTrue(sug.top < first.top || (sug.top == first.top && sug.left < first.left))
        tap("Move to Gym?")
        assertTrue(app.s.steps.any { it.text == "Buy SQUAT shoes" && it.areaId == app.s.areas.first { a -> a.name == "Gym" }.id })
    }

    // Review Focus 3: the pass is the items there when it opened; the count stays right.
    @Test fun itemsAddedMidSort() {
        val app = open(items("One", "Two"))
        sort()
        rule.runOnIdle { app.store.act { addDump(it, "Three", DumpType.Idea, Instant.parse("2026-12-10T09:00:00Z")) } }
        rule.waitForIdle()
        rule.onNodeWithText("1 of 2 · where does this go?").assertIsDisplayed()
        tap("Keep for now")
        rule.onNodeWithText("2 of 2 · where does this go?").assertIsDisplayed()
        tap("Keep for now")
        assertNull(app.store.ui.value.sheet)
        assertTrue(app.store.ui.value.toasts.any { it.text == "Sorted. The rest can wait." })
        assertEquals(3, app.s.dump.size)
    }

    @Test fun fabTapOpensDumpIt() {
        val app = TestApp(rule)
        val n = app.s.dump.size
        rule.onNodeWithContentDescription("Quick capture. Hold for settings").performClick()
        rule.waitForIdle()
        assertEquals(DumpIt, app.store.ui.value.sheet)
        rule.onNodeWithContentDescription("Brain dump").performTextInput("Call the bank")
        rule.onNodeWithContentDescription("Brain dump").performImeAction()
        rule.waitForIdle()
        assertEquals(n + 1, app.s.dump.size)
        assertEquals("Call the bank", app.s.dump[0].text)
        assertNull(app.store.ui.value.sheet)
        assertTrue(app.store.ui.value.toasts.any { it.text == "In your brain dump" })
    }

    @Test fun fabHoldSaysSettingsComeNext() {
        val app = TestApp(rule)
        rule.onNodeWithContentDescription("Quick capture. Hold for settings").performTouchInput { down(center); advanceEventTime(800); up() }
        rule.mainClock.advanceTimeBy(800)
        rule.waitForIdle()
        assertTrue(app.store.ui.value.toasts.any { it.text == "Settings come in the next build" })
        assertNull(app.store.ui.value.sheet)
    }
}
