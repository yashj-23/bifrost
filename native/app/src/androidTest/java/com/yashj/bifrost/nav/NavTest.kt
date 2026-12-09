package com.yashj.bifrost.nav

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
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
}
