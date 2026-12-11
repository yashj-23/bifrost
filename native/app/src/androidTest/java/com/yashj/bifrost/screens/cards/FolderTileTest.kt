package com.yashj.bifrost.screens.cards

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.Section
import com.yashj.bifrost.domain.addFolder
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Yash (N5 feedback 6, 7): folders a bit square, and the close ring sitting evenly on the folder.
class FolderTileTest {
    @get:Rule val rule = createComposeRule()

    private fun open(): Pair<TestApp, androidx.compose.ui.geometry.Rect> {
        val app = TestApp(rule, { addFolder(it, Section.Overview, "Goals", "#22C55E") }).open(com.yashj.bifrost.nav.Section(SectionId.Overview))
        val id = app.s.folders.first { it.name == "Goals" }.id
        rule.waitForIdle()
        return app to app.nav.cards.getValue("folder:$id")
    }

    @Test fun folderTileNearlySquare() {
        val (_, r) = open()
        // Papers and front together are at least as tall as the tile is wide.
        assertTrue("h=${r.height} w=${r.width}", r.height >= r.width)
    }

    @Test fun landRingMatchesFolder() {
        val (_, r) = open()
        // The rect the close ring is drawn on ends at the folder's front, just above its name: not in the glow below.
        val name = rule.onNodeWithText("Goals", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val dp = rule.density.density
        val gap = (name.top - r.bottom) / dp
        assertTrue("gap=$gap dp", gap in 4f..16f)
    }
}
