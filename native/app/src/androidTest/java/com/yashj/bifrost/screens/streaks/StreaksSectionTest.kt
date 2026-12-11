package com.yashj.bifrost.screens.streaks

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.StreakMode
import com.yashj.bifrost.domain.allIdentityDays
import com.yashj.bifrost.domain.identityDays
import com.yashj.bifrost.domain.isTicked
import com.yashj.bifrost.domain.streakStats
import com.yashj.bifrost.domain.ticksOf
import com.yashj.bifrost.domain.weekday
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.nav.Streak
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.swipe
import org.junit.Rule
import org.junit.Test

// Streaks, level 2 (web StreaksSection.test.tsx).
class StreaksSectionTest {
    @get:Rule val rule = createComposeRule()

    private fun start(f: (AppState) -> AppState = { it }) = TestApp(rule, f).open(Section(SectionId.Streaks))

    @Test fun gridsForIdentitiesThenRoutines() {
        val app = start()
        val names = app.s.identities.filter { !it.archived }.sortedBy { it.order }.map { it.name } +
            app.s.routines.filter { !it.archived }.sortedBy { it.order }.map { it.name }
        val shown = rule.onAllNodesWithContentDescription("Open ", substring = true).fetchSemanticsNodes()
            .map { it.config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].first().removePrefix("Open ") }
        assertEquals(names, shown)
    }

    @Test fun cardShowsDayBestAndOfLast35FromStreakStats() {
        val app = start()
        val s = app.s
        val today = app.store.today.value
        val zone = app.store.zone()
        val top = s.identities.filter { !it.archived }.sortedBy { it.order }.let { l -> l.firstOrNull { it.onHome } ?: l.first() }
        val min = s.settings.streakMinTicks
        val all = streakStats(allIdentityDays(s, top.id, today, zone), min, today)
        val last = streakStats(identityDays(s, top.id, today, zone, 35), min, today)
        rule.onNodeWithText("Day ${all.current} · best ${all.best} · ${last.counted} of last 35").assertIsDisplayed()
    }

    @Test fun switchToDotsPersists() {
        val app = start()
        rule.onNodeWithText("Flowers").performClick()
        rule.waitForIdle()
        assertEquals(StreakMode.Flowers, app.s.settings.streakMode)
        rule.onNodeWithText("Dots").performClick()
        rule.waitForIdle()
        assertEquals(StreakMode.Dots, app.s.settings.streakMode)
        rule.onNodeWithText("Brighter = more ticks · grey = slipped, never red").also { app.scrollPageTo(it) }.assertIsDisplayed()
    }

    @Test fun checkInFillsTodayIdentityAndRoutine() {
        val app = start()
        val i = app.s.identities.first { !it.archived }
        val r = app.s.routines.first { !it.archived }
        val today = app.store.today.value
        rule.onNodeWithContentDescription("Check in ${i.name}").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf(true, true, true, true), ticksOf(app.s, i.id, today))
        rule.onNodeWithContentDescription("Check in ${r.name}").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(isTicked(app.s, r.id, today))
    }

    // Yash (N3 feedback 13): a check-in can be undone the same day.
    @Test fun uncheckToday() {
        val app = start()
        val i = app.s.identities.first { !it.archived }
        val r = app.s.routines.first { !it.archived && com.yashj.bifrost.domain.activeToday(it, app.today) }
        val today = app.store.today.value
        for (n in listOf(i.name, r.name)) {
            rule.onNodeWithContentDescription("Check in $n").performScrollTo().performClick(); rule.waitForIdle()
            rule.onNodeWithContentDescription("Checked in $n").performScrollTo().performClick(); rule.waitForIdle()
            rule.onNodeWithContentDescription("Check in $n").assertExists()
        }
        assertEquals(listOf(false, false, false, false), ticksOf(app.s, i.id, today))
        assertTrue(!isTicked(app.s, r.id, today))
    }

    // Review Focus 3: yesterday's check-in can't be removed: the button only ever touches today.
    @Test fun cannotUncheckYesterday() {
        val app = start()
        val i = app.s.identities.first { !it.archived }
        val yesterday = app.store.today.value
        rule.onNodeWithContentDescription("Check in ${i.name}").performScrollTo().performClick(); rule.waitForIdle()
        app.now = app.now.plus(java.time.Duration.ofDays(1))
        rule.runOnIdle { app.store.onDayCheck() }
        rule.mainClock.advanceTimeBy(2000); rule.waitForIdle()
        val today = app.store.today.value
        rule.onNodeWithContentDescription("Check in ${i.name}").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("Checked in ${i.name}").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals(listOf(true, true, true, true), ticksOf(app.s, i.id, yesterday))
        assertEquals(listOf(false, false, false, false), ticksOf(app.s, i.id, today))
    }

    // Review Focus: a routine on one of its days off has no Check in, only "Day off".
    @Test fun dayOffRoutine() {
        var name = ""
        val app = start { s ->
            val off = weekday("2026-12-10")
            val r = s.routines.first()
            name = r.name
            s.copy(routines = s.routines.map { if (it.id == r.id) it.copy(days = (0..6).filter { d -> d != off }) else it })
        }
        rule.onNodeWithContentDescription("Check in $name").assertDoesNotExist()
        rule.onNodeWithContentDescription("Day off $name").performScrollTo().assertIsDisplayed()
        assertTrue(app.s.routines.isNotEmpty())
    }

    @Test fun tappingGridOpensBigPage() {
        val app = start()
        val i = app.s.identities.first { !it.archived }
        rule.onNodeWithContentDescription("Open ${i.name}").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf(Section(SectionId.Streaks), Streak(i.id, false)), app.nav.stack)
    }

    // Yash (N5 feedback 10): going back from a streak page, the shine covers the whole card: title, grid and Check in.
    @Test fun streakShineCoversWholeCard() {
        val app = start()
        val i = app.s.identities.filter { !it.archived }.minBy { it.order }
        val card = app.nav.cards.getValue(com.yashj.bifrost.nav.navKey(Streak(i.id, false)))
        val btn = rule.onNodeWithContentDescription("in ${i.name}", substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("card=$card btn=$btn", card.top <= btn.top && card.bottom >= btn.bottom && card.left <= btn.left && card.right >= btn.right)
    }

    // Review N5: a held press on Check in must not build the streak page (only the title and grid open it).
    @Test fun holdOnCheckInBuildsNoPage() {
        val app = start()
        val i = app.s.identities.filter { !it.archived }.minBy { it.order }
        val n = app.nav.entries.size
        val btn = rule.onNodeWithContentDescription("Check in ${i.name}")
        btn.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(200); rule.waitForIdle()
        assertEquals(n, app.nav.entries.size)
        btn.performTouchInput { up() }
        rule.waitForIdle()
    }

    // N8 item 3: swipe between Dots and Flowers; the swipe saves settings.streakMode like the switch does.
    @Test fun streaksSwipeSavesStreakMode() {
        val app = start()
        assertEquals(StreakMode.Flowers, app.s.settings.streakMode)
        rule.onNode(hasTestTag("streakSides")).performTouchInput { swipe(Offset(centerX - 300f, 900f), Offset(centerX + 300f, 900f), 200) }; rule.waitForIdle()
        assertEquals(StreakMode.Dots, app.s.settings.streakMode)
        rule.onNodeWithText("Brighter = more ticks · grey = slipped, never red").also { app.scrollPageTo(it) }.assertIsDisplayed()
        rule.onNode(hasTestTag("streakSides")).performTouchInput { swipe(Offset(centerX + 300f, 900f), Offset(centerX - 300f, 900f), 200) }; rule.waitForIdle()
        assertEquals(StreakMode.Flowers, app.s.settings.streakMode)
    }

    @Test fun switchingStreakModeKeepsEveryCardFindable() {
        // Review: both swipe pages registered the same streak cards; disposing the hidden one after a switch removed
        // every card from nav.levels, so a tap during a close no longer reopened a card (and a released ghost stayed).
        val app = start()
        val keys = app.nav.cards.keys.filter { it.startsWith("streak") }.toSet()
        assertTrue("streak cards tracked: ${app.nav.cards.keys}", keys.isNotEmpty())
        rule.onNode(hasTestTag("streakSides")).performTouchInput { swipe(Offset(centerX - 300f, 900f), Offset(centerX + 300f, 900f), 200) }; rule.waitForIdle()
        assertEquals(StreakMode.Dots, app.s.settings.streakMode)
        for (k in keys) assertTrue("$k lost its level after the switch", app.nav.levels.containsKey(k))
    }
}
