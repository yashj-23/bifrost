package com.yashj.bifrost.screens.identity

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.identitiesByArea
import com.yashj.bifrost.domain.orderedAreas
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Identity, level 2 (web IdentitySection.test.tsx).
class IdentitySectionTest {
    @get:Rule val rule = createComposeRule()

    private fun start() = TestApp(rule).open(Section(SectionId.Identity))

    @Test fun seedShowsOneFolderPerArea() {
        val app = start()
        val groups = identitiesByArea(app.s)
        assertTrue(groups.size >= 2)
        for (g in groups) rule.onNodeWithText(g.area!!.name).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("New identity").performScrollTo().assertIsDisplayed()
    }

    @Test fun newIdentityInNewFolderCreatesArea() {
        val app = start()
        rule.onNodeWithText("New identity").performScrollTo().performClick()
        rule.onNodeWithContentDescription("e.g. Strong Body").performTextInput("Swim Coach")
        rule.onNodeWithText("+ New folder").performScrollTo().performClick()
        rule.onNodeWithContentDescription("e.g. Swimming").performTextInput("Swimming")
        rule.onNodeWithText("It also shows in To-do.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Create").performScrollTo().performClick()
        rule.waitForIdle()
        val area = orderedAreas(app.s).single { it.name == "Swimming" }
        assertEquals(area.id, app.s.identities.single { it.name == "Swim Coach" }.areaId)
        rule.onNodeWithText("Identity added").assertIsDisplayed()
        rule.onNodeWithText("Swimming").performScrollTo().assertIsDisplayed() // its folder
    }

    @Test fun nameOver32IsCut() {
        val app = start()
        rule.onNodeWithText("New identity").performScrollTo().performClick()
        rule.onNodeWithContentDescription("e.g. Strong Body").performTextInput("A".repeat(40))
        rule.onNodeWithText("Create").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("A".repeat(32), app.s.identities.last().name)
    }
}
