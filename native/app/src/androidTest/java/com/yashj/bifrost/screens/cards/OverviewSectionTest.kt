package com.yashj.bifrost.screens.cards

import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.FolderKind
import com.yashj.bifrost.domain.Section
import com.yashj.bifrost.domain.addFolder
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Overview, level 2 (web OverviewSection.test.tsx).
class OverviewSectionTest {
    @get:Rule val rule = createComposeRule()

    private val goals: (AppState) -> AppState = { addFolder(it, Section.Overview, "Goals", "#22C55E") }

    private fun open(f: (AppState) -> AppState = { it }) = TestApp(rule, f).open(com.yashj.bifrost.nav.Section(SectionId.Overview))

    @Test fun showsPrioritiesNotesAndOwnFolders() {
        val app = open(goals)
        rule.onNodeWithText("What matters most, and the notes you want to keep.").assertIsDisplayed()
        for (n in listOf("Priorities", "Notes", "Goals")) rule.onNodeWithText(n).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("${app.s.priorities.size} areas").assertExists()
        rule.onNodeWithText("Add").performScrollTo().assertIsDisplayed()
    }

    @Test fun addNoteGoesIntoNotes() {
        val app = open()
        rule.onNodeWithText("Add").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("New note").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Note").performTextInput("Buy a lamp for the desk")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.waitForIdle()
        val notes = app.s.folders.first { it.kind == FolderKind.Notes }
        assertTrue(app.s.cards.any { it.folderId == notes.id && it.text == "Buy a lamp for the desk" })
        assertTrue(app.store.ui.value.toasts.any { it.text == "Note saved" })
    }

    @Test fun addFolderFromAdd() {
        val app = open()
        rule.onNodeWithText("Add").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("New folder").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Folder name").performTextInput("Ideas")
        rule.onNodeWithText("Create").performScrollTo().performClick()
        rule.waitForIdle()
        val f = app.s.folders.last()
        assertEquals("Ideas", f.name)
        assertEquals(Section.Overview, f.section)
        assertTrue(app.store.ui.value.toasts.any { it.text == "Folder added" })
        rule.onNodeWithText("Ideas").performScrollTo().assertIsDisplayed()
    }

    @Test fun longPressOpensFolderMenu() {
        val app = open(goals)
        val id = app.s.folders.first { it.name == "Goals" }.id
        rule.onNodeWithText("Goals").performScrollTo().performTouchInput { longClick() }
        rule.waitForIdle()
        assertEquals(FolderMenu(id), app.store.ui.value.sheet)
        assertEquals(1, app.nav.stack.size)
    }

    // Final review: a tile shows at most two lines of its first card.
    @Test fun longNoteLineClampedOnTile() {
        val long = "A very long first line of a note that goes on and on ".repeat(5).trim()
        TestApp(rule, { s -> com.yashj.bifrost.domain.addCard(s, s.folders.first { it.kind == com.yashj.bifrost.domain.FolderKind.Notes }.id, long, java.time.Instant.parse("2026-12-10T08:00:00Z")) })
            .open(com.yashj.bifrost.nav.Section(com.yashj.bifrost.nav.SectionId.Overview))
        val h = rule.onNodeWithText(long, useUnmergedTree = true).fetchSemanticsNode().size.height
        val max = with(rule.density) { 40.dp.roundToPx() }
        org.junit.Assert.assertTrue("tile line is $h px", h <= max)
    }
}
