package com.yashj.bifrost.screens.cards

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.Section
import com.yashj.bifrost.domain.addCard
import com.yashj.bifrost.domain.addFolder
import com.yashj.bifrost.domain.topFolders
import com.yashj.bifrost.domain.treeCards
import com.yashj.bifrost.nav.Folder
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

// The folder menu and Play cards (web FolderMenu.tsx, Player.tsx, Nested.test.tsx).
class PlayerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val at = Instant.parse("2026-12-10T08:00:00Z")
    private val playbook = com.yashj.bifrost.nav.Section(SectionId.Playbook)

    /** Environment (first Playbook folder) gets a sub-folder "Desk" with one card. */
    private val nested: (AppState) -> AppState = { s0 ->
        val env = topFolders(s0, Section.Playbook)[0].id
        val s = addFolder(s0, Section.Playbook, "Desk", "#3B82F6", env)
        addCard(s, s.folders.last().id, "Lamp on, phone off", at)
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    /** Text inside the player only (the page under it shows the same cards). */
    private fun shown(t: String) = rule.onNode(hasText(t) and hasAnyAncestor(hasTestTag("player")))

    private fun startPlay(app: TestApp, id: String) {
        app.open(playbook, Folder(id))
        rule.onNodeWithContentDescription("Play cards").performClick()
        rule.waitForIdle()
    }

    @Test fun playOrderIsDepthFirst() {
        val app = TestApp(rule, nested)
        val env = topFolders(app.s, Section.Playbook)[0]
        val texts = treeCards(app.s, env.id).map { it.text }
        assertTrue("Lamp on, phone off" in texts && texts.last() == "Lamp on, phone off")
        startPlay(app, env.id)
        assertEquals(texts.size, app.store.ui.value.player!!.cardIds.size)
        for ((n, t) in texts.withIndex()) {
            rule.onNodeWithText("${n + 1} of ${texts.size}").assertIsDisplayed()
            shown(t).assertIsDisplayed()
            rule.onNodeWithText(if (n == texts.lastIndex) "Done" else "Next").performClick()
            rule.waitForIdle()
        }
        assertNull(app.store.ui.value.player)
    }

    @Test fun swipeLeftNextRightBack() {
        val app = TestApp(rule)
        val env = topFolders(app.s, Section.Playbook)[0]
        val texts = treeCards(app.s, env.id).map { it.text }
        startPlay(app, env.id)
        rule.onNodeWithTag("player").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        shown(texts[1]).assertIsDisplayed()
        rule.onNodeWithTag("player").performTouchInput { swipeRight() }
        rule.waitForIdle()
        shown(texts[0]).assertIsDisplayed()
        rule.onNodeWithText("1 of ${texts.size}").assertIsDisplayed()
    }

    @Test fun backClosesPlayer() {
        val app = TestApp(rule)
        val env = topFolders(app.s, Section.Playbook)[0]
        startPlay(app, env.id)
        back()
        assertNull(app.store.ui.value.player)
        assertEquals(2, app.nav.stack.size)
    }

    @Test fun menuPlaysAndMakesFolderInside() {
        val app = TestApp(rule).open(com.yashj.bifrost.nav.Section(SectionId.Overview))
        // Notes holds cards in the seed: its menu has Play.
        rule.onNodeWithText("Notes").performScrollTo().performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithText("Play cards").assertIsDisplayed()
        rule.onNodeWithText("Edit folder").assertDoesNotExist()
        rule.onNodeWithText("New folder inside").performClick()
        rule.waitForIdle()
        rule.waitUntil(3_000) { app.store.ui.value.sheet is FolderNew }
        rule.onNodeWithContentDescription("Folder name").performTextInput("Recipes")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Folder name").performImeAction()
        rule.waitUntil(3_000) { app.s.folders.any { it.name == "Recipes" } }
        val notes = app.s.folders.first { it.kind == com.yashj.bifrost.domain.FolderKind.Notes }
        assertEquals(notes.id, app.s.folders.first { it.name == "Recipes" }.parentId)
        rule.onNodeWithText("1 folder · ", substring = true).assertExists()
    }

    // Final review: a long card scrolls in the player instead of being cut off.
    @Test fun longCardScrolls() {
        val long = (1..9).joinToString("\n") { "Line $it of a checklist note" }
        val app = TestApp(rule, { s -> addCard(s, topFolders(s, Section.Playbook)[0].id, long, at) })
        startPlay(app, topFolders(app.s, Section.Playbook)[0].id)
        rule.onNode(hasText(long) and hasAnyAncestor(hasTestTag("player")) and hasAnyAncestor(androidx.compose.ui.test.hasScrollAction())).assertExists()
    }

    // Review Focus 2: no cards anywhere inside, no Play.
    @Test fun noCardsNoPlay() {
        val app = TestApp(rule, { addFolder(it, Section.Overview, "Empty one", "#22C55E") })
        app.open(com.yashj.bifrost.nav.Section(SectionId.Overview))
        rule.onNodeWithText("Empty one").performScrollTo().performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithText("New folder inside").assertIsDisplayed()
        rule.onNodeWithText("Edit folder").assertIsDisplayed()
        rule.onNodeWithText("Play cards").assertDoesNotExist()
        rule.runOnIdle { app.store.closeSheet() }
        rule.waitForIdle()
        app.open(Folder(app.s.folders.first { it.name == "Empty one" }.id))
        rule.onNodeWithContentDescription("Play cards").assertDoesNotExist()
    }
}
