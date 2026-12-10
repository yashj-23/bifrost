package com.yashj.bifrost.screens.cards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.FolderKind
import com.yashj.bifrost.domain.Section
import com.yashj.bifrost.domain.addCard
import com.yashj.bifrost.domain.topFolders
import com.yashj.bifrost.nav.Folder
import com.yashj.bifrost.nav.Notes
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

// A folder's cards (web CardsPage.test.tsx).
class CardsPageTest {
    @get:Rule val rule = createComposeRule()

    private fun playbook(f: (AppState) -> AppState = { it }): Pair<TestApp, String> {
        val app = TestApp(rule, f)
        val id = topFolders(app.s, Section.Playbook)[0].id
        app.open(com.yashj.bifrost.nav.Section(SectionId.Playbook), Folder(id))
        return app to id
    }

    private fun cards(app: TestApp, id: String) = app.s.cards.filter { it.folderId == id }.sortedBy { it.order }

    @Test fun addCardOnTop() {
        val (app, id) = playbook()
        rule.onNodeWithContentDescription("New card").performTextInput("Shoes by the door")
        rule.onNodeWithContentDescription("New card").performImeAction()
        rule.waitForIdle()
        assertEquals("Shoes by the door", cards(app, id).first().text)
        rule.onNodeWithText("Shoes by the door").assertIsDisplayed()
    }

    @Test fun editCard() {
        val (app, id) = playbook()
        val c = cards(app, id)[1]
        rule.onNodeWithText(c.text).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Card text").performTextClearance()
        rule.onNodeWithContentDescription("Card text").performTextInput("Changed card")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("Changed card", app.s.cards.first { it.id == c.id }.text)
        assertNull(app.store.ui.value.sheet)
    }

    @Test fun deleteCardUndo() {
        val (app, id) = playbook()
        val before = cards(app, id)
        rule.onNodeWithText(before[1].text).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Delete card").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(app.s.cards.none { it.id == before[1].id })
        val t = app.store.ui.value.toasts.single { it.text == "Card deleted" }
        rule.runOnIdle { t.action!!.run() }
        assertEquals(before.map { it.id }, cards(app, id).map { it.id })
    }

    @Test fun notesPageWritesNotes() {
        val app = TestApp(rule).open(com.yashj.bifrost.nav.Section(SectionId.Overview), Notes)
        rule.onNodeWithContentDescription("New note").performTextInput("Call grandma")
        rule.onNodeWithContentDescription("New note").performImeAction()
        rule.waitForIdle()
        val notes = app.s.folders.first { it.kind == FolderKind.Notes }
        assertEquals("Call grandma", cards(app, notes.id).first().text)
    }

    // Review Focus 5: a 280-character note over several lines.
    @Test fun longNoteShowsMainLine() {
        val long = "Main line of the note\n" + "More detail here. ".repeat(14).trim()
        val (app, id) = playbook { s -> addCard(s, topFolders(s, Section.Playbook)[0].id, long, Instant.parse("2026-12-10T08:00:00Z")) }
        rule.onNodeWithText("Main line of the note").assertIsDisplayed()
        rule.onNodeWithText(long).assertDoesNotExist()
        rule.onNodeWithText("Main line of the note").performClick()
        rule.waitForIdle()
        val text = rule.onNodeWithContentDescription("Card text").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text
        assertEquals(app.s.cards.first { it.folderId == id && it.text.startsWith("Main line") }.text, text)
    }
}
