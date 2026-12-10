package com.yashj.bifrost.screens.cards

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.addPriority
import com.yashj.bifrost.nav.Priorities
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Priorities, level 3 (web PrioritiesPage.tsx).
class PrioritiesPageTest {
    @get:Rule val rule = createComposeRule()

    private fun open(f: (AppState) -> AppState = { it }) = TestApp(rule, f).open(Section(SectionId.Overview), Priorities)
    private fun name(app: TestApp, i: Int) = app.s.areas.first { it.id == app.s.priorities[i].areaId }.name

    @Test fun moveUpSwapsRanks() {
        val app = open()
        val (a, b) = name(app, 0) to name(app, 1)
        rule.onNodeWithContentDescription("1. $a").assertIsDisplayed()
        rule.onNodeWithContentDescription("Move $b up").performClick()
        rule.waitForIdle()
        assertEquals(listOf(b, a), listOf(name(app, 0), name(app, 1)))
        rule.onNodeWithContentDescription("1. $b").assertIsDisplayed()
        rule.onNodeWithContentDescription("Move ${name(app, 0)} up").assertDoesNotExist()
    }

    @Test fun removeWithUndo() {
        val app = open()
        val before = app.s.priorities
        val b = name(app, 1)
        rule.onNodeWithContentDescription("2. $b").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Priority 2. Remove it from the list? Its steps stay in To-do.").assertIsDisplayed()
        rule.onNodeWithText("Remove").performClick()
        rule.waitForIdle()
        assertTrue(app.s.priorities.none { it.areaId == before[1].areaId })
        val t = app.store.ui.value.toasts.single { it.text == "Priority removed" }
        rule.runOnIdle { t.action!!.run() }
        assertEquals(before, app.s.priorities)
    }

    @Test fun addFromRemainingAreas() {
        val app = open()
        val free = app.s.areas.filter { a -> !a.archived && app.s.priorities.none { it.areaId == a.id } }
        assertTrue(free.isNotEmpty())
        rule.onNodeWithText("+ ${free[0].name}").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(free[0].id, app.s.priorities.last().areaId)
        rule.onNodeWithContentDescription("${app.s.priorities.size}. ${free[0].name}").assertExists()
    }

    // Review Focus 4: every area ranked.
    @Test fun allAreasRankedHidesAdd() {
        open { s -> s.areas.fold(s) { st, a -> addPriority(st, a.id) } }
        assertEquals(0, rule.onAllNodesWithText("+ ", substring = true).fetchSemanticsNodes().size)
    }

    // Yash (N3 feedback 6): no colour in the square corners outside a row's rounded edge. Each corner of the second
    // row's frame (just inside its bounds) must look like the page at the far right of the screen on that line.
    @Test fun priorityRowsClipGlow() {
        val app = open()
        rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
        val b = rule.onNodeWithContentDescription("2. ${name(app, 1)}").fetchSemanticsNode().boundsInRoot
        val img = rule.onRoot().captureToImage().toPixelMap()
        val d = rule.density.density
        val l = (b.left - 8 * d + 2 * d).toInt(); val r = (b.right + 64 * d - 2 * d).toInt() // + spacing 10 + up button 44 + end padding 10
        val t0 = (b.top - 8 * d + 2 * d).toInt(); val t1 = (b.bottom + 8 * d - 2 * d).toInt()
        var worst = 0f
        for ((x, y) in listOf(l to t0, l to t1, r to t0, r to t1)) {
            val a = img[x, y]; val ref = img[img.width - 2, y]
            worst = maxOf(worst, kotlin.math.abs(a.red - ref.red) + kotlin.math.abs(a.green - ref.green) + kotlin.math.abs(a.blue - ref.blue))
        }
        assertTrue("colour outside the row's rounded edge: $worst", worst < .04f)
    }
}
