package com.yashj.bifrost.screens.identity

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.IdentityPage
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// N8 item 2: hold the photo ring 4 s, once the photo buttons have faded, to open the identity's note.
class NoteHoldTest {
    @get:Rule val rule = createComposeRule()

    private fun open(): TestApp {
        val app = TestApp(rule)
        val id = app.s.identities.first { it.name == "Independent Engineer" }.id
        app.open(Section(SectionId.Identity), IdentityPage(id))
        rule.mainClock.autoAdvance = false
        return app
    }

    private fun ring() = rule.onNodeWithContentDescription("Independent Engineer photo")

    private fun waitButtons() { rule.mainClock.advanceTimeBy(4300) }

    /** Press at [at] (offset from the ring's centre, px), keep the finger down [ms], optionally move it, then lift. */
    private fun press(ms: Long, at: Offset = Offset.Zero, moveBy: Offset? = null) {
        ring().performTouchInput { down(center + at) }
        if (moveBy != null) {
            rule.mainClock.advanceTimeBy(300)
            ring().performTouchInput { moveBy(moveBy) }
            rule.mainClock.advanceTimeBy(ms - 300)
        } else rule.mainClock.advanceTimeBy(ms)
        ring().performTouchInput { up() }
        rule.mainClock.advanceTimeBy(500)
    }

    private fun noteShown() = rule.onNodeWithText("Your note")

    @Test fun hold4sAfterButtonsFadeOpensNote() {
        val app = open(); waitButtons()
        press(4100)
        noteShown().assertExists()
        assertEquals(1, app.feel.noteHolds)
        assertEquals(1, app.feel.noteStops)
    }

    @Test fun holdBeforeButtonsFadeDoesNothing() {
        val app = open()
        rule.mainClock.advanceTimeBy(1000)
        press(4100)
        noteShown().assertDoesNotExist()
        assertEquals(0, app.feel.noteHolds)
    }

    @Test fun releaseAt3sDoesNothing() {
        val app = open(); waitButtons()
        press(3000)
        noteShown().assertDoesNotExist()
        assertEquals(1, app.feel.noteStops)
    }

    @Test fun drift40dpCancels() {
        open(); waitButtons()
        val px = with(rule.density) { 40f * density }
        press(4100, moveBy = Offset(px, 0f))
        noteShown().assertDoesNotExist()
    }

    @Test fun smallDriftStillOpens() {
        open(); waitButtons()
        val px = with(rule.density) { 12f * density }
        press(4100, moveBy = Offset(px, px))
        noteShown().assertExists()
    }

    @Test fun holdOnTickLabelDoesNothing() {
        open(); waitButtons()
        // The "Thought" label sits in the ring box's top-right corner, outside the circle.
        val corner = with(rule.density) { Offset(100f * density, -100f * density) }
        press(4100, at = corner)
        noteShown().assertDoesNotExist()
    }

    @Test fun verticalScrollFromRingDoesNotOpen() {
        open(); waitButtons()
        val top = ring().fetchSemanticsNode().boundsInRoot.top
        ring().performTouchInput { down(center); repeat(10) { moveBy(Offset(0f, -40f)) } }
        rule.mainClock.advanceTimeBy(4100)
        ring().performTouchInput { up() }
        rule.mainClock.advanceTimeBy(500)
        noteShown().assertDoesNotExist()
        // The finger scrolled the page: the ring moved up with it (without this, a gesture that did nothing passes).
        val moved = top - ring().fetchSemanticsNode().boundsInRoot.top
        assertTrue("page scrolled $moved px", moved >= 40f)
    }

    private fun openNoteAction() {
        val action = ring().fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Open note" }
        rule.runOnIdle { action.action() }
    }

    // N8 leftover: a second tap on the close button while the note closes played the close sound twice.
    @Test fun secondCloseDuringCloseDoesNothing() {
        val app = open()
        openNoteAction(); rule.mainClock.advanceTimeBy(2000)
        val before = app.feel.played.count { it == Moment.Close }
        rule.onNodeWithContentDescription("Close note").performClick()
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithContentDescription("Close note").performClick()
        rule.mainClock.advanceTimeBy(1500)
        assertEquals(1, app.feel.played.count { it == Moment.Close } - before)
        noteShown().assertDoesNotExist()
    }

    // ...and opening it again while it is open restarted the bloom and its sound.
    @Test fun openNoteWhileOpenDoesNotRestart() {
        val app = open()
        openNoteAction(); rule.mainClock.advanceTimeBy(2000)
        openNoteAction(); rule.mainClock.advanceTimeBy(500)
        noteShown().assertExists()
        assertEquals(1, app.feel.played.count { it == Moment.NoteOpen })
    }

    @Test fun talkBackOpenNoteAction() {
        open()
        val action = ring().fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Open note" }
        rule.runOnIdle { action.action() }
        rule.mainClock.advanceTimeBy(2000)
        noteShown().assertExists()
    }
}
