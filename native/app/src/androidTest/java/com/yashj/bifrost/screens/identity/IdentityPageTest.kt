package com.yashj.bifrost.screens.identity

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.NewIdentity
import com.yashj.bifrost.domain.createIdentity
import com.yashj.bifrost.domain.ticksOf
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.IdentityPage
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// An identity, level 3 (web IdentityPage.test.tsx).
class IdentityPageTest {
    @get:Rule val rule = createComposeRule()

    private fun open(name: String, f: (com.yashj.bifrost.domain.AppState) -> com.yashj.bifrost.domain.AppState = { it }): Pair<TestApp, String> {
        val app = TestApp(rule, f)
        val id = app.s.identities.first { it.name == name }.id
        app.open(Section(SectionId.Identity), IdentityPage(id))
        return app to id
    }

    private fun tile(name: String) = rule.onNodeWithContentDescription("$name:", substring = true)

    private fun hold(name: String, ms: Long = 700) {
        tile(name).performScrollTo().performTouchInput { down(center); advanceEventTime(ms); up() }
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
    }

    @Test fun pageShowsHeaderIamDayAndTiles() {
        val (app, id) = open("Independent Engineer")
        val i = app.s.identities.first { it.id == id }
        rule.onNodeWithText("Coding · identity").assertIsDisplayed()
        rule.onNodeWithText(i.iam).assertIsDisplayed()
        rule.onNodeWithText("Day 0 · best 0", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(i.lists.behavior[0], substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test fun holdTile650msTicksToday() {
        val (app, id) = open("Independent Engineer")
        hold("Choice")
        assertEquals(listOf(false, true, false, false), ticksOf(app.s, id, app.today))
        assertTrue(Moment.On in app.feel.played)
        rule.onNodeWithText("Day 1 · best 1", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test fun holdAgainUnticks() {
        val (app, id) = open("Independent Engineer")
        hold("Thought"); hold("Thought")
        assertEquals(listOf(false, false, false, false), ticksOf(app.s, id, app.today))
        assertTrue(Moment.Off in app.feel.played)
    }

    @Test fun shortPressDoesNotTick() {
        val (app, id) = open("Independent Engineer")
        hold("Thought", ms = 300)
        assertEquals(listOf(false, false, false, false), ticksOf(app.s, id, app.today))
        assertEquals(app.feel.holds, app.feel.stops) // the hold sound stopped
    }

    @Test fun doubleTapOpensFullList() {
        val (app, id) = open("Independent Engineer")
        val lines = app.s.identities.first { it.id == id }.lists.behavior
        tile("Behavior").performScrollTo().performTouchInput { click(center); advanceEventTime(120); click(center) }
        rule.waitForIdle()
        rule.onNodeWithText("Behaviors").assertIsDisplayed()
        for (l in lines) rule.onNodeWithText(l).assertIsDisplayed()
    }

    @Test fun fourthTickShowsFullFlowerLine() {
        val (app, _) = open("Independent Engineer")
        for (n in listOf("Thought", "Choice", "Behavior")) hold(n)
        assertFalse(app.store.ui.value.toasts.any { it.text == FULL_FLOWER })
        hold("Feeling")
        assertTrue(app.store.ui.value.toasts.any { it.text == FULL_FLOWER })
        assertTrue(Moment.Done in app.feel.played)
    }

    // Review Focus 2: an identity created today: earlier days are "not started" (faint), never slipped; Day 0.
    @Test fun newIdentityMonthIsFaintBeforeStart() {
        open("New One") { s ->
            val area = s.areas.first().id
            createIdentity(s, NewIdentity("New One", "", area, null), java.time.Instant.parse("2026-12-10T09:00:00Z"))
        }
        rule.onNodeWithText("Day 0 · best 0", substring = true).performScrollTo().assertIsDisplayed()
        val cal = rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Last 31 days")))
        val desc = cal.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertTrue(desc, "Wed 9 Dec · not started" in desc)
        assertFalse(desc, "Slipped" in desc.substringBefore("Thu 10 Dec"))
    }

    // Review Focus 4: holding a tile, then scrolling away mid-hold, cancels it: no tick, and the hold sound stops.
    @Test fun scrollCancelsHold() {
        val (app, id) = open("Independent Engineer")
        tile("Thought").performScrollTo().performTouchInput {
            down(center); advanceEventTime(100); moveBy(androidx.compose.ui.geometry.Offset(0f, -150f)); advanceEventTime(700); up()
        }
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        assertEquals(listOf(false, false, false, false), ticksOf(app.s, id, app.today))
        assertEquals(app.feel.holds, app.feel.stops)
    }

    // Final review: an archived area's identities sit in "Other"; its page still offers the other ones as chips.
    @Test fun otherFolderPageShowsItsSiblings() {
        lateinit var second: String
        val app = TestApp(rule, f = { s ->
            val area = s.areas.first { a -> s.identities.count { it.areaId == a.id && !it.archived } >= 2 }
            second = s.identities.filter { it.areaId == area.id }.sortedBy { it.order }[1].name
            s.copy(areas = s.areas.map { if (it.id == area.id) it.copy(archived = true) else it })
        })
        val first = com.yashj.bifrost.domain.identitiesByArea(app.s).single { it.area == null }.identities.first()
        app.open(com.yashj.bifrost.nav.Section(com.yashj.bifrost.nav.SectionId.Identity), com.yashj.bifrost.nav.IdentityPage(first.id))
        rule.onNodeWithText(second.substringBefore(" ")).assertExists() // chips show the first word
    }

    // Yash (N5 feedback 5): the photo buttons show for 4 s when the page opens, then go away.
    @Test fun photoButtonsHideAfter4s() {
        val (_, _) = open("Independent Engineer", { s -> com.yashj.bifrost.domain.setPhoto(s, s.identities.first { it.name == "Independent Engineer" }.id, "p1") })
        rule.onNodeWithContentDescription("Add your photo").assertIsDisplayed()
        rule.onNodeWithContentDescription("Remove photo").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(4600); rule.waitForIdle()
        rule.onNodeWithContentDescription("Add your photo").assertDoesNotExist()
        rule.onNodeWithContentDescription("Remove photo").assertDoesNotExist()
    }

    // TalkBack can still add or remove the photo after the buttons go.
    @Test fun photoActionsStayForTalkBack() {
        val (app, id) = open("Independent Engineer", { s -> com.yashj.bifrost.domain.setPhoto(s, s.identities.first { it.name == "Independent Engineer" }.id, "p1") })
        rule.mainClock.advanceTimeBy(4600); rule.waitForIdle()
        // One node TalkBack can land on (merged, spoken), carrying both actions.
        val ring = rule.onNodeWithContentDescription("Independent Engineer photo")
        val remove = ring.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.CustomActions].first { it.label == "Remove photo" }
        rule.runOnUiThread { remove.action() }
        rule.waitForIdle()
        assertEquals(null, app.s.identities.first { it.id == id }.photoId)
        assertTrue(ring.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.CustomActions].any { it.label == "Add your photo" })
    }

    // N8 item 1: the hint line shows when the page opens, fades after ~3.5 s, and keeps its space.
    @Test fun hintFadesAfter3_5sAndKeepsSpace() {
        open("Independent Engineer")
        val hint = rule.onNode(androidx.compose.ui.test.hasTestTag("identityHint"))
        hint.performScrollTo().assert(SemanticsMatcher.expectValue(HintShown, true))
        val tileTop = tile("Thought").fetchSemanticsNode().boundsInRoot.top
        rule.mainClock.advanceTimeBy(4300); rule.waitForIdle()
        hint.assert(SemanticsMatcher.expectValue(HintShown, false))
        assertEquals(tileTop, tile("Thought").fetchSemanticsNode().boundsInRoot.top)
    }
}
