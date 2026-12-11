package com.yashj.bifrost.screens.identity

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.nav.IdentityPage
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Edit identity (web EditIdentitySheet.test.tsx).
class EditIdentityTest {
    @get:Rule val rule = createComposeRule()

    private fun edit(f: (AppState) -> AppState = { it }, pick: (AppState) -> String = { it.identities[0].id }): Pair<TestApp, String> {
        val app = TestApp(rule, f)
        val id = pick(app.s)
        app.open(Section(SectionId.Identity), IdentityPage(id))
        rule.runOnIdle { app.store.openSheet(IdentityEdit(id)) }
        rule.waitForIdle()
        return app to id
    }

    @Test fun editNameAndListLineSaves() {
        val (app, id) = edit()
        rule.onNodeWithContentDescription("Identity name").performTextClearance()
        rule.onNodeWithContentDescription("Identity name").performTextInput("Builder")
        rule.onNodeWithContentDescription("Behaviors 1").performScrollTo().performTextClearance()
        rule.onNodeWithContentDescription("Behaviors 1").performTextInput("Ship one thing")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.waitForIdle()
        val i = app.s.identities.first { it.id == id }
        assertEquals("Builder", i.name)
        assertEquals("Ship one thing", i.lists.behavior[0])
        assertNull(app.store.ui.value.sheet)
    }

    // Yash (N5 feedback 4): the edit sheet has no "Old emotions to drop"; the lines already there are kept.
    @Test fun editHasNoOldEmotions() {
        val (app, id) = edit({ s -> s.copy(identities = s.identities.mapIndexed { n, i -> if (n == 0) i.copy(lists = i.lists.copy(drop = listOf("Old fear"))) else i }) })
        rule.onNodeWithText("Old emotions to drop").assertDoesNotExist()
        rule.onNodeWithContentDescription("Identity name").performTextInput("!")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf("Old fear"), app.s.identities.first { it.id == id }.lists.drop)
    }

    @Test fun addAndRemoveLinesEmptyDropped() {
        val (app, id) = edit()
        val before = app.s.identities.first { it.id == id }.lists
        rule.onNodeWithContentDescription("Remove Thought cues 1").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Add a line to Choices").performScrollTo().performClick() // left empty
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.waitForIdle()
        val after = app.s.identities.first { it.id == id }.lists
        assertEquals(before.thought.drop(1), after.thought)
        assertEquals(before.choice, after.choice)
    }

    @Test fun cancelDiscards() {
        val (app, id) = edit()
        val name = app.s.identities.first { it.id == id }.name
        rule.onNodeWithContentDescription("Identity name").performTextInput("zzz")
        rule.onNodeWithText("Cancel").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(name, app.s.identities.first { it.id == id }.name)
    }

    @Test fun fifthShowOnHomeRefusedWithToast() {
        // Exactly 4 on Home; edit one that is off.
        val four: (AppState) -> AppState = { s ->
            val on = s.identities.take(4).map { it.id }.toSet()
            s.copy(identities = s.identities.map { it.copy(onHome = it.id in on) })
        }
        val (app, id) = edit(four) { it.identities[4].id }
        rule.onNodeWithContentDescription("Show on Home").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(app.store.ui.value.toasts.any { it.text == HOME_FULL })
        rule.onNodeWithContentDescription("Show on Home").assertIsOff()
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.waitForIdle()
        assertFalse(app.s.identities.first { it.id == id }.onHome)
    }

    @Test fun turningOneOffIsSaved() {
        val (app, id) = edit { s -> s.identities.first { it.onHome }.id }
        rule.onNodeWithContentDescription("Show on Home").performScrollTo().performClick()
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.waitForIdle()
        assertFalse(app.s.identities.first { it.id == id }.onHome)
    }

    // Review Focus: archive from the edit sheet asks first, hides the identity and goes back to the section.
    @Test fun archiveFromEditPopsAndHides() {
        val (app, id) = edit()
        val name = app.s.identities.first { it.id == id }.name
        rule.onNodeWithText("Archive identity").performScrollTo().performClick()
        assertFalse(app.s.identities.first { it.id == id }.archived) // asks first
        rule.onNodeWithText("Archive $name? Its streak is kept.").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(app.s.identities.first { it.id == id }.archived)
        assertEquals(listOf(Section(SectionId.Identity)), app.nav.stack)
        assertNull(app.store.ui.value.sheet)
    }
}
