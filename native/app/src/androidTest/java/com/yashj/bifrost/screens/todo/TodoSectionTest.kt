package com.yashj.bifrost.screens.todo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.TodoTab
import com.yashj.bifrost.domain.nextColor
import com.yashj.bifrost.domain.orderedAreas
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.swipe
import org.junit.Rule
import org.junit.Test

// To-do, level 2 (web TodoSection.test.tsx).
class TodoSectionTest {
    @get:Rule val rule = createComposeRule()

    private fun start() = TestApp(rule).open(Section(SectionId.Todo))

    /** Folder names in reading order (row by row, left to right). */
    private fun order(names: List<String>): List<String> = names.map { n ->
        val r = rule.onNodeWithText(n).fetchSemanticsNode().boundsInRoot
        Triple(n, r.top, r.left)
    }.sortedWith(compareBy({ (it.second / 50).toInt() }, { it.third })).map { it.first }

    @Test fun areasInPriorityOrder() {
        val app = start()
        val names = orderedAreas(app.s).map { it.name }
        assertEquals(names + "Routines", order(names + "Routines"))
        rule.onNodeWithText("#1 · ", substring = true).assertExists()
        rule.onNodeWithText("New area").also { app.scrollPageTo(it) }.assertIsDisplayed()
    }

    @Test fun tabPersists() {
        val app = start()
        val n = app.s.dump.size
        rule.onNodeWithText(if (n > 0) "Brain dump · $n" else "Brain dump").performClick()
        rule.waitForIdle()
        assertEquals(TodoTab.Dump, app.s.settings.todoTab)
        rule.onNodeWithText("Areas").performClick()
        rule.waitForIdle()
        assertEquals(TodoTab.Areas, app.s.settings.todoTab)
    }

    @Test fun newAreaAppearsLast() {
        val app = start()
        val colour = nextColor(app.s)
        rule.onNodeWithText("New area").also { app.scrollPageTo(it) }.performClick()
        rule.onNodeWithContentDescription("Area name").performTextInput("Music")
        rule.onNodeWithText("Create").performScrollTo().performClick()
        rule.waitForIdle()
        val music = app.s.areas.last()
        assertEquals("Music", music.name)
        assertEquals(colour, music.color)
        assertEquals("Music", orderedAreas(app.s).last().name)
        assert(app.store.ui.value.toasts.any { it.text == "Area added" })
        rule.onNodeWithText("Music").also { app.scrollPageTo(it) }.assertIsDisplayed()
    }

    // N8 item 3: swipe between Areas and Brain dump, like Compass folders; the choice is saved.
    private fun sides() = rule.onNode(hasTestTag("todoSides"))

    @Test fun swipeLeftOpensBrainDumpAndSavesTab() {
        val app = start()
        assertEquals(TodoTab.Areas, app.s.settings.todoTab)
        sides().performTouchInput { swipe(Offset(centerX + 300f, 900f), Offset(centerX - 300f, 900f), 200) }
        rule.waitForIdle()
        assertEquals(TodoTab.Dump, app.s.settings.todoTab)
    }

    @Test fun swipeRightBackToAreas() {
        val app = start()
        sides().performTouchInput { swipe(Offset(centerX + 300f, 900f), Offset(centerX - 300f, 900f), 200) }; rule.waitForIdle()
        sides().performTouchInput { swipe(Offset(centerX - 300f, 900f), Offset(centerX + 300f, 900f), 200) }; rule.waitForIdle()
        assertEquals(TodoTab.Areas, app.s.settings.todoTab)
        rule.onNodeWithText("New area").also { app.scrollPageTo(it) }.assertIsDisplayed()
    }

    @Test fun verticalSwipeDoesNotTurnPage() {
        val app = start()
        sides().performTouchInput { swipeUp() }; rule.waitForIdle()
        assertEquals(TodoTab.Areas, app.s.settings.todoTab)
    }
}
