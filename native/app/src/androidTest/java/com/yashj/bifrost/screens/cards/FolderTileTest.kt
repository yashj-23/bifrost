package com.yashj.bifrost.screens.cards

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.Section
import com.yashj.bifrost.domain.addFolder
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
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

    // Yash (N6): the same folder, just smaller: inset in its tile, about square.
    @Test fun folderSmallerThanTile() {
        val (_, r) = open()
        val tile = rule.onNodeWithText("Goals").fetchSemanticsNode().boundsInRoot
        val dp = rule.density.density
        val inset = (tile.width - r.width) / 2 / dp
        assertTrue("inset=$inset dp", inset in 10f..14f)
        assertTrue("h=${r.height} w=${r.width}", r.height / r.width in .9f..1.1f)
    }

    // Yash (N6): the close ring sits 10 dp outside the folder, still inside the tile.
    @Test fun landRingHasGap() {
        val (app, r) = open()
        val key = app.nav.cards.entries.first { it.value == r }.key
        val gap = app.nav.ringGaps[key] ?: 0f
        assertEquals(10f, gap, .01f)
        val tile = rule.onNodeWithText("Goals").fetchSemanticsNode().boundsInRoot
        val px = gap * rule.density.density
        assertTrue(r.left - px >= tile.left - 1f && r.right + px <= tile.right + 1f)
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
