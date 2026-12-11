package com.yashj.bifrost.nav

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// The Android back button and the pinch, on a real device (TECH-DESIGN §6).
class NavTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val nav = Nav()
    private var sheet = false
    private var sheetCloses = 0
    private var minimised = 0

    private fun start() {
        nav.sheetOpen = { sheet }
        nav.closeSheet = { sheet = false; sheetCloses++ }
        nav.minimise = { minimised++ }
        rule.setContent { App(nav, home = {}, page = {}) }
        rule.waitForIdle()
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun open(r: Route, key: String) {
        rule.runOnUiThread { nav.push(r, key) }
        rule.waitForIdle()
    }

    // The area's identity link swaps the page in place (web replace): same level, same card to close into.
    @Test fun replaceSwapsTopPage() {
        start()
        open(Section(SectionId.Todo), "todo")
        open(Area("a1"), "area:a1")
        rule.runOnUiThread { nav.replace(IdentityPage("i1")) }
        rule.waitForIdle()
        assertEquals(listOf(Section(SectionId.Todo), IdentityPage("i1")), nav.stack)
        assertEquals("area:a1", nav.entries.last().key)
        back()
        assertEquals(listOf<Route>(Section(SectionId.Todo)), nav.stack)
    }

    @Test fun backClosesSheetFirst() {
        start()
        open(Section(SectionId.Playbook), "card-playbook")
        sheet = true
        back()
        assertEquals(1, sheetCloses)
        assertEquals(listOf<Route>(Section(SectionId.Playbook)), nav.stack)
    }

    @Test fun backPopsThenMinimises() {
        start()
        open(Section(SectionId.Playbook), "card-playbook")
        open(Folder("env"), "folder-env")
        back()
        assertEquals(listOf<Route>(Section(SectionId.Playbook)), nav.stack)
        back()
        assertEquals(emptyList<Route>(), nav.stack)
        assertEquals(0, minimised)
        back()
        assertEquals(1, minimised)
    }

    @Test fun pinchBelowCloseLinePops() {
        start()
        open(Section(SectionId.Playbook), "card-playbook")
        rule.onNodeWithTag("top").performTouchInput {
            pinch(center - Offset(300f, 0f), center - Offset(60f, 0f), center + Offset(300f, 0f), center + Offset(60f, 0f))
        }
        rule.waitForIdle()
        assertEquals(emptyList<Route>(), nav.stack)
    }

    @Test fun smallPinchSpringsBack() {
        start()
        open(Section(SectionId.Playbook), "card-playbook")
        rule.onNodeWithTag("top").performTouchInput {
            pinch(center - Offset(300f, 0f), center - Offset(290f, 0f), center + Offset(300f, 0f), center + Offset(290f, 0f))
        }
        rule.waitForIdle()
        assertEquals(listOf<Route>(Section(SectionId.Playbook)), nav.stack)
    }

    // Yash (2026-12-10): back during the 0.6 s zoom was ignored, so a quick in-and-out needed a second press.

    @Test fun backDuringOpenClosesWithoutWaiting() {
        rule.mainClock.autoAdvance = false
        start()
        open(Section(SectionId.Identity), "identity")
        rule.mainClock.advanceTimeBy(200) // a third of the way in
        back()
        rule.mainClock.advanceTimeBy(POP_MS + 300L)
        assertEquals(emptyList<Route>(), nav.stack)
        back() // nothing is stuck: at Home, back minimises
        assertEquals(1, minimised)
    }

    // Yash (N3 feedback 4): a tap on a folder while its section is still zooming open must register.
    @Test fun pushWhileOpeningOpens() {
        rule.mainClock.autoAdvance = false
        start()
        open(Section(SectionId.Identity), "identity")
        rule.mainClock.advanceTimeBy(150) // the section is a quarter of the way in
        open(IdentityPage("i1"), "id:i1")
        repeat(20) { rule.mainClock.advanceTimeBy(100); Thread.sleep(30) }
        assertEquals(listOf(Section(SectionId.Identity), IdentityPage("i1")), nav.stack)
        assertEquals("p=${nav.entries.map { it.p.value }} busy=${nav.busy}", listOf(1f, 1f, 1f), nav.entries.map { it.p.value })
    }

    // Two quick backs from two levels deep close both, ending on Home with nothing left drawn.
    @Test fun backWhileClosingClosesNext() {
        rule.mainClock.autoAdvance = false
        start()
        open(Section(SectionId.Identity), "identity")
        rule.mainClock.advanceTimeBy(PUSH_MS + 300L)
        open(IdentityPage("i1"), "id:i1")
        rule.mainClock.advanceTimeBy(PUSH_MS + 300L)
        assertEquals(2, nav.stack.size)
        back()
        rule.mainClock.advanceTimeBy(100)
        back()
        rule.mainClock.advanceTimeBy(POP_MS + 300L)
        assertEquals(emptyList<Route>(), nav.stack)
        assertEquals(1, nav.entries.size)
    }

    @Test fun tappingTheSameCardDuringCloseOpensItAgain() {
        rule.mainClock.autoAdvance = false
        start()
        open(Section(SectionId.Identity), "identity")
        rule.mainClock.advanceTimeBy(PUSH_MS + 300L)
        back()
        rule.mainClock.advanceTimeBy(150)
        open(Section(SectionId.Identity), "identity")
        rule.mainClock.advanceTimeBy(PUSH_MS + 300L)
        assertEquals(listOf<Route>(Section(SectionId.Identity)), nav.stack)
    }

    @Test fun tappingAnotherCardDuringCloseOpensThatOne() {
        rule.mainClock.autoAdvance = false
        start()
        open(Section(SectionId.Identity), "identity")
        rule.mainClock.advanceTimeBy(PUSH_MS + 300L)
        back()
        rule.mainClock.advanceTimeBy(150)
        open(Section(SectionId.Todo), "todo")
        rule.mainClock.advanceTimeBy(PUSH_MS + 300L)
        assertEquals(listOf<Route>(Section(SectionId.Todo)), nav.stack)
    }

    // Zoom smoothness (2026-12-10): a finger down on a card builds its page ahead, so the zoom has nothing to build.

    private val identity = Section(SectionId.Identity)

    /** Home is one tracked card (it opens Identity) at the top of a scrolling column. */
    private fun startWithCard() {
        rule.setContent {
            App(nav, home = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Box(
                        Modifier.size(200.dp).testTag("card").track(nav, "identity", Color.Red, Color.Blue, opens = identity)
                            .clickable { nav.push(identity, "identity") },
                    )
                    Spacer(Modifier.height(3000.dp))
                }
            }, page = {})
        }
        rule.waitForIdle()
    }

    @Test fun pressBuildsThePageAndReleaseOpensThatSamePage() {
        startWithCard()
        rule.onNodeWithTag("card").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(120) // a finger that stays put
        rule.waitForIdle()
        val built = nav.entries.last()
        assertTrue(built.prepared)
        assertEquals(emptyList<Route>(), nav.stack) // built, not open
        rule.onNodeWithTag("card").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(listOf<Route>(identity), nav.stack)
        assertSame(built, nav.entries.last()) // the page built on the press is the one that opened
        assertFalse(built.prepared)
    }

    // N5 Task 1: building the page on a scroll's first touch made Home's scroll hitch (99th 130 ms on the M13).
    @Test fun scrollStartingOnACardBuildsNothing() {
        startWithCard()
        var builds = 0
        nav.onMove = { if (it.startsWith("prep")) builds++ }
        rule.onNodeWithTag("card").performTouchInput { down(center); advanceEventTime(20); moveBy(Offset(0f, -60f)); advanceEventTime(20); moveBy(Offset(0f, -300f)); up() }
        rule.mainClock.advanceTimeBy(300); rule.waitForIdle()
        assertEquals(0, builds)
        assertEquals(emptyList<Route>(), nav.stack)
    }

    @Test fun scrollFromACardDropsItsPage() {
        startWithCard()
        rule.onNodeWithTag("card").performTouchInput { down(center); moveBy(Offset(0f, -400f)) }
        rule.waitForIdle()
        assertEquals(1, nav.entries.size) // dropped as soon as the scroll took the touch
        rule.onNodeWithTag("card").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(emptyList<Route>(), nav.stack)
        assertEquals(1, nav.entries.size)
    }

    @Test fun backWhileAPageIsBuiltClosesAndLeavesNothingBehind() {
        start()
        open(identity, "identity")
        rule.runOnUiThread { nav.prepare(IdentityPage("i1"), "identity:i1") } // a finger on a folder
        rule.waitForIdle()
        assertEquals(listOf<Route>(identity), nav.stack)
        back()
        assertEquals(emptyList<Route>(), nav.stack)
        assertEquals(1, nav.entries.size)
    }

    @Test fun coveredLevelKeepsWhatItShowedThenCatchesUp() {
        rule.mainClock.autoAdvance = false
        val doc = MutableStateFlow(1)
        var seen = 0
        rule.setContent {
            App(nav, home = { val v by doc.collectShown(); seen = v }, page = {})
        }
        rule.mainClock.advanceTimeBy(100)
        open(identity, "identity")
        // The zoom waits for the page's first real draw, which lags this paused clock: step until it covers Home.
        repeat(200) { if (nav.entries.last().p.value < 1f) { rule.mainClock.advanceTimeBy(16); rule.waitForIdle() } }
        assertEquals(1f, nav.entries.last().p.value)
        doc.value = 2
        rule.mainClock.advanceTimeBy(300)
        assertEquals(1, seen) // Home is hidden: not drawn anew
        rule.mainClock.advanceTimeBy(CATCH_UP_MS)
        assertEquals(2, seen) // the document stayed still: Home catches up
        doc.value = 3
        rule.mainClock.advanceTimeBy(300)
        assertEquals(2, seen)
        back()
        rule.mainClock.advanceTimeBy(100)
        assertEquals(3, seen) // uncovered: at once
    }
}
