package com.yashj.bifrost.screens.identity

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.setNote
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.IdentityPage
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// N8 item 2: the note card (STYLE-BIBLE "Native N8": L2 starlit; autosave; closes with ✕, back or a tap outside).
class NoteCardTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val name = "Independent Engineer"

    private fun open(f: (AppState) -> AppState = { it }): Pair<TestApp, String> {
        val app = TestApp(rule, f)
        val id = app.s.identities.first { it.name == name }.id
        app.open(Section(SectionId.Identity), IdentityPage(id))
        rule.mainClock.autoAdvance = false
        val ring = rule.onNodeWithContentDescription("$name photo")
        val action = ring.fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Open note" }
        rule.runOnUiThread { action.action() }
        rule.mainClock.advanceTimeBy(2000)
        return app to id
    }

    private fun note(app: TestApp, id: String) = app.s.identities.first { it.id == id }.note
    private fun field() = rule.onNode(hasTestTag("noteField"))
    private fun card() = rule.onNode(hasTestTag("noteCard"))

    @Test fun openShowsSavedNote() {
        val (app, _) = open { s -> setNote(s, s.identities.first { it.name == name }.id, "I build things that last.") }
        rule.onNodeWithText("I build things that last.").assertExists()
        rule.onNodeWithText("Your note").assertExists()
        assertTrue(Moment.NoteOpen in app.feel.played)
    }

    @Test fun emptyNoteOpensEditingWithPlaceholder() {
        open()
        rule.onNodeWithText("Describe who you are as a $name…").assertExists()
        field().assertIsFocused()
    }

    @Test fun typingAutosavesAfter500ms() {
        val (app, id) = open()
        field().performTextInput("I ship small.")
        rule.mainClock.advanceTimeBy(250)
        assertEquals("", note(app, id))
        rule.mainClock.advanceTimeBy(500)
        assertEquals("I ship small.", note(app, id))
    }

    @Test fun closeSavesImmediately() {
        val (app, id) = open()
        field().performTextInput("Now.")
        rule.onNodeWithContentDescription("Close note").performClick()
        rule.mainClock.advanceTimeBy(50)
        assertEquals("Now.", note(app, id))
        rule.mainClock.advanceTimeBy(1500)
        card().assertDoesNotExist()
        assertTrue(Moment.Close in app.feel.played)
    }

    @Test fun backClosesNote() {
        open()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.mainClock.advanceTimeBy(1500)
        card().assertDoesNotExist()
        rule.onNodeWithContentDescription("$name photo").assertExists() // still on the identity page
    }

    @Test fun stopFlushesNote() {
        val (app, id) = open()
        field().performTextInput("Before the kill.")
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertEquals("Before the kill.", note(app, id))
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

    @Test fun leavingPageSavesNote() {
        val (app, id) = open()
        field().performTextInput("Gone.")
        rule.runOnUiThread { app.nav.pop() }
        rule.mainClock.advanceTimeBy(2000)
        assertEquals("Gone.", note(app, id))
    }

    @Test fun pasteOverLimitIsCutWhereItEnters() {
        // Review: the field showed 6000 characters while only 5000 were saved; the rest vanished on reopen.
        val (app, id) = open()
        field().performTextInput("a".repeat(LIMITS.NOTE + 1000))
        rule.mainClock.advanceTimeBy(50)
        val shown = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals(LIMITS.NOTE, shown.length)
        assertTrue(app.s.toString(), app.store.ui.value.toasts.any { it.text == "Cut to ${LIMITS.NOTE} characters" })
        rule.mainClock.advanceTimeBy(800)
        assertEquals(LIMITS.NOTE, note(app, id).length)
        rule.onNodeWithText("Saved").assertExists()
    }

    @Test fun blankNoteStillReadsSaved() {
        // Review: a note of only spaces is stored as "", and the footer waited for it forever.
        val (app, id) = open()
        field().performTextInput("   ")
        rule.mainClock.advanceTimeBy(800)
        assertEquals("", note(app, id))
        rule.onNodeWithText("Saved").assertExists()
    }

    @Test fun longNoteKeepsCardSize() {
        open { s -> setNote(s, s.identities.first { it.name == name }.id, (1..400).joinToString("\n") { "Line $it" }) }
        val card = card().fetchSemanticsNode().boundsInRoot
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("card ${card.height} of ${root.height}", card.height <= root.height * .75f)
    }
}
