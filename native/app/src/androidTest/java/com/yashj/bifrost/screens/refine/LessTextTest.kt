package com.yashj.bifrost.screens.refine

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.FolderKind
import com.yashj.bifrost.domain.Section
import com.yashj.bifrost.domain.identitiesByArea
import com.yashj.bifrost.domain.mainLine
import com.yashj.bifrost.domain.topFolders
import com.yashj.bifrost.nav.Folder
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

// Yash's N3 feedback 1–3, 11: fewer words on screen, and no Play cards.
class LessTextTest {
    @get:Rule val rule = createComposeRule()

    private fun section(id: SectionId) = com.yashj.bifrost.nav.Section(id)
    private fun none(text: String) = assertEquals("\"$text\" is on screen", 0, rule.onAllNodesWithText(text).fetchSemanticsNodes().size)

    @Test fun sectionsShowNoIntro() {
        TestApp(rule).open(section(SectionId.Identity)); none("One folder per area. Some areas have two identities.")
    }

    @Test fun overviewAndPlaybookShowNoIntro() {
        val app = TestApp(rule).open(section(SectionId.Overview))
        none("What matters most, and the notes you want to keep.")
        app.nav.pop(); rule.waitForIdle(); rule.mainClock.advanceTimeBy(1_000)
        app.open(section(SectionId.Playbook))
        none("Your rules and what you've learned. A few cards come back each day.")
    }

    @Test fun todoShowsNoIntro() {
        TestApp(rule).open(section(SectionId.Todo))
        none("Sorted by your priorities. Each area shows only its next step.")
        rule.onNodeWithText("Brain dump", substring = true).performClick()
        rule.waitForIdle()
        none("Anything that pops into your head. Get it out, sort it later.")
    }

    @Test fun folderTilesShowNoLine() {
        val app = TestApp(rule).open(section(SectionId.Identity))
        val g = identitiesByArea(app.s).first { it.identities.size > 1 }
        none(g.identities.joinToString(" · ") { it.name })
    }

    @Test fun notesTileShowsNoFirstNote() {
        val app = TestApp(rule).open(section(SectionId.Overview))
        val notes = app.s.folders.first { it.kind == FolderKind.Notes }
        val first = app.s.cards.filter { it.folderId == notes.id }.minByOrNull { it.order } ?: return
        none(mainLine(first.text))
    }

    @Test fun noPlayAnywhere() {
        val app = TestApp(rule)
        val env = topFolders(app.s, Section.Playbook)[0]
        app.open(section(SectionId.Playbook))
        rule.onNodeWithText(env.name).performScrollTo().performTouchInput { longClick() }
        rule.waitForIdle()
        none("Play cards")
        rule.runOnIdle { app.store.closeSheet() }
        app.open(Folder(env.id))
        rule.onNodeWithContentDescription("Play cards").assertDoesNotExist()
    }
}
