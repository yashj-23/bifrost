package com.yashj.bifrost.screens.cards

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.click
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.Section
import com.yashj.bifrost.domain.addCard
import com.yashj.bifrost.domain.addFolder
import com.yashj.bifrost.nav.Folder
import com.yashj.bifrost.nav.Route
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

// Folders inside folders (web Nested.test.tsx).
class NestedFoldersTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val at = Instant.parse("2026-12-10T08:00:00Z")

    /** Overview › Goals › Health › Sleep; Health holds a card, Sleep two. */
    private val tree: (AppState) -> AppState = { s0 ->
        var s = addFolder(s0, Section.Overview, "Goals", "#22C55E")
        val goals = s.folders.last().id
        s = addFolder(s, Section.Overview, "Health", "#3B82F6", goals)
        val health = s.folders.last().id
        s = addFolder(s, Section.Overview, "Sleep", "#A78BFA", health)
        val sleep = s.folders.last().id
        s = addCard(s, health, "Walk after lunch", at)
        s = addCard(s, sleep, "Bed by 11", at)
        addCard(s, sleep, "No phone in bed", at)
    }

    private fun id(app: TestApp, n: String) = app.s.folders.first { it.name == n }.id
    private val overview = com.yashj.bifrost.nav.Section(SectionId.Overview)

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test fun threeDeepAndBackClimbsOut() {
        val app = TestApp(rule, tree).open(overview)
        rule.onNodeWithText("Goals").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Health").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Sleep").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals(listOf<Route>(overview, Folder(id(app, "Goals")), Folder(id(app, "Health")), Folder(id(app, "Sleep"))), app.nav.stack)
        rule.onNodeWithText("Bed by 11").assertIsDisplayed()
        rule.onNodeWithText("Compass · Health").assertIsDisplayed()
        back()
        assertEquals(3, app.nav.stack.size)
        back(); back()
        assertEquals(listOf<Route>(overview), app.nav.stack)
    }

    // Yash (N4a picks): a folder page is two sides, Folders | Cards, behind a small centred switch. A folder holding
    // folders opens on Folders; its card box is on the other side.
    @Test fun onlyFoldersOpensOnFolders() {
        val app = TestApp(rule, tree)
        app.open(overview, Folder(id(app, "Goals")))
        rule.onNodeWithContentDescription("New card").assertDoesNotExist()
        rule.onNodeWithText("Health").assertIsDisplayed()
        rule.onNodeWithContentDescription("Cards, 0").performClick()
        rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        rule.onNodeWithContentDescription("New card").assertIsDisplayed()
    }

    @Test fun swipeLeftShowsCards() {
        val app = TestApp(rule, tree)
        app.open(overview, Folder(id(app, "Health")))
        rule.onNodeWithText("Sleep").assertIsDisplayed()
        rule.onNodeWithTag("folderSides").performTouchInput { swipeLeft() }
        rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        rule.onNodeWithText("Walk after lunch").assertIsDisplayed()
        rule.onNodeWithContentDescription("Cards, 1").assertIsSelected()
        rule.onNodeWithTag("folderSides").performTouchInput { swipeRight() }
        rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        rule.onNodeWithText("Sleep").assertIsDisplayed()
    }

    // Yash (N3 feedback 10): the bottom hint shows for about 4.5 s after the page opens, then fades away.
    @Test fun hintFadesAfterOpen() {
        val app = TestApp(rule, tree)
        app.open(overview, Folder(id(app, "Health")), Folder(id(app, "Sleep")))
        rule.onNodeWithText("Tap a card to edit or delete it.").assertExists()
        rule.mainClock.advanceTimeBy(6000); rule.waitForIdle()
        rule.onNodeWithText("Tap a card to edit or delete it.").assertDoesNotExist()
    }

    @Test fun newFolderInsideFromTheDashedFolder() {
        val app = TestApp(rule, tree)
        app.open(overview, Folder(id(app, "Goals")))
        rule.onNodeWithText("New folder").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(FolderNew(Section.Overview, id(app, "Goals")), app.store.ui.value.sheet)
    }

    // Review Focus 1: deleting a folder with pages open for its tree pops them; Undo brings the whole tree back.
    @Test fun deleteDeepFolderPopsAndUndoRestoresTree() {
        val app = TestApp(rule, tree)
        val (goals, health, sleep) = Triple(id(app, "Goals"), id(app, "Health"), id(app, "Sleep"))
        app.open(overview, Folder(goals), Folder(health), Folder(sleep))
        val before = app.s.folders to app.s.cards
        // Delete Health (Sleep's parent) from its own sheet while Sleep's page is open on top of it.
        rule.runOnIdle { app.store.openSheet(FolderEdit(health)) }
        rule.waitForIdle()
        rule.onNodeWithText("Delete folder").performScrollTo().performClick()
        rule.onNodeWithText("Delete Health and everything in it?").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf<Route>(overview, Folder(goals)), app.nav.stack)
        assertTrue(app.s.folders.none { it.id == health || it.id == sleep })
        assertTrue(app.s.cards.none { it.text == "Bed by 11" })
        val t = app.store.ui.value.toasts.single { it.text == "Folder deleted" }
        rule.runOnIdle { t.action!!.run() }
        assertEquals(before.first.map { it.id }.toSet(), app.s.folders.map { it.id }.toSet())
        assertEquals(before.second.sortedBy { it.order }.map { it.id }, app.s.cards.sortedBy { it.order }.map { it.id })
        rule.onNodeWithText("Health").performScrollTo().assertIsDisplayed()
    }

    // Yash (N7): while a folder is closing, a tap on another folder opens it at once (as with sections on Home).
    @Test fun tapAnotherFolderDuringCloseOpensIt() {
        val app = TestApp(rule, { s -> addFolder(addFolder(s, Section.Overview, "Goals", "#22C55E"), Section.Overview, "Health", "#3B82F6") }).open(overview)
        rule.onNodeWithText("Goals").performScrollTo().performClick(); rule.waitForIdle()
        val health = app.nav.cards.getValue("folder:${id(app, "Health")}")
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { app.nav.pop() }
        rule.mainClock.advanceTimeBy(80)
        rule.onRoot().performTouchInput { click(health.center) }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(listOf<Route>(overview, Folder(id(app, "Health"))), app.nav.stack)
    }

    /** In a folder, closing one subfolder and tapping its sibling opens the sibling, not a card on the screen below. */
    @Test fun tapSiblingSubfolderDuringCloseOpensIt() {
        val app = TestApp(rule, { s0 ->
            var s = addFolder(s0, Section.Overview, "Goals", "#22C55E")
            val goals = s.folders.last().id
            s = addFolder(s, Section.Overview, "Body", "#3B82F6", goals)
            addFolder(s, Section.Overview, "Mind", "#A78BFA", goals)
        }).open(overview)
        rule.onNodeWithText("Goals").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Body").performScrollTo().performClick(); rule.waitForIdle()
        val mind = app.nav.cards.getValue("folder:${id(app, "Mind")}")
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { app.nav.pop() }
        rule.mainClock.advanceTimeBy(80)
        rule.onRoot().performTouchInput { click(mind.center) }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(listOf<Route>(overview, Folder(id(app, "Goals")), Folder(id(app, "Mind"))), app.nav.stack)
    }

    /** A deleted folder's old place is not a target: tapping the sibling that slid into it opens the sibling. */
    @Test fun tapAfterDeletingASiblingOpensTheOneThere() {
        val app = TestApp(rule, { s0 ->
            var s = addFolder(s0, Section.Overview, "Goals", "#22C55E")
            val goals = s.folders.last().id
            s = addFolder(s, Section.Overview, "Body", "#3B82F6", goals)
            addFolder(s, Section.Overview, "Mind", "#A78BFA", goals)
        }).open(overview)
        rule.onNodeWithText("Goals").performScrollTo().performClick(); rule.waitForIdle()
        val body = id(app, "Body")
        rule.runOnIdle { app.store.act { com.yashj.bifrost.domain.removeFolderWithUndo(it, body).first } }
        rule.waitForIdle()
        rule.onNodeWithText("Mind").performScrollTo().performClick(); rule.waitForIdle()
        val mind = app.nav.cards.getValue("folder:${id(app, "Mind")}")
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { app.nav.pop() }
        rule.mainClock.advanceTimeBy(80)
        rule.onRoot().performTouchInput { click(mind.center) }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(listOf<Route>(overview, Folder(id(app, "Goals")), Folder(id(app, "Mind"))), app.nav.stack)
    }
}
