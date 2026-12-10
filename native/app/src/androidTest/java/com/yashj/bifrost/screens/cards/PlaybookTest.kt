package com.yashj.bifrost.screens.cards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.PlanDay
import com.yashj.bifrost.domain.Section
import com.yashj.bifrost.domain.folderCount
import com.yashj.bifrost.domain.mainLine
import com.yashj.bifrost.domain.playbookCards
import com.yashj.bifrost.domain.removeCardWithUndo
import com.yashj.bifrost.domain.topFolders
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Playbook, level 2, and today's card on Home (web PlaybookSection.tsx, Home.tsx).
class PlaybookTest {
    @get:Rule val rule = createComposeRule()

    @Test fun seedPlaybookFoldersShown() {
        val app = TestApp(rule).open(com.yashj.bifrost.nav.Section(SectionId.Playbook))
        rule.onNodeWithText("Your rules and what you've learned. A few cards come back each day.").assertIsDisplayed()
        val list = topFolders(app.s, Section.Playbook)
        assertEquals(4, list.size)
        for (f in list) {
            rule.onNodeWithText(f.name).performScrollTo().assertIsDisplayed()
            rule.onAllNodesWithText(folderCount(app.s, f.id)).fetchSemanticsNodes().isNotEmpty().let(::assertTrue)
        }
        rule.onNodeWithText("New folder").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(FolderNew(Section.Playbook, null), app.store.ui.value.sheet)
    }

    @Test fun homeShowsTodaysPlannedCard() {
        lateinit var pick: String
        val app = TestApp(rule, { s ->
            val c = playbookCards(s)[2]
            pick = mainLine(c.text)
            s.copy(dailyPlan = listOf(PlanDay("2026-12-10", listOf(c.id))))
        })
        assertEquals("2026-12-10", app.today)
        rule.onNodeWithText(pick).assertExists()
    }

    // Review Focus: a planned card deleted later drops out of Home; the next one shows.
    @Test fun deletedPlannedCardDropped() {
        lateinit var ids: List<String>
        val app = TestApp(rule, { s ->
            ids = playbookCards(s).take(2).map { it.id }
            s.copy(dailyPlan = listOf(PlanDay("2026-12-10", ids)))
        })
        val (first, second) = ids.map { id -> mainLine(app.s.cards.first { it.id == id }.text) }
        rule.onNodeWithText(first).assertExists()
        rule.runOnIdle { app.store.act { removeCardWithUndo(it, ids[0]).first } }
        rule.waitForIdle()
        rule.onNodeWithText(first).assertDoesNotExist()
        rule.onNodeWithText(second).assertExists()
    }
}
