package com.yashj.bifrost.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import com.yashj.bifrost.TestApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

// N4 Task 5: big phone text (the OnePlus case, font size 1.3) is capped at 1.15 and Home still fits.
class FontScaleTest {
    @get:Rule val rule = createComposeRule()

    @Test fun bigTextIsCappedAt115() {
        var seen = 0f
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                ProvideFontCap { seen = LocalDensity.current.fontScale }
            }
        }
        rule.waitForIdle()
        assertEquals(1.15f, seen, 0.001f)
    }

    @Test fun homeCardsDontOverlapWithBigText() {
        TestApp(rule, fontScale = 1.3f)
        rule.waitForIdle()
        val cards = rule.onAllNodes(SemanticsMatcher("home card") { n ->
            n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)?.startsWith("card-") == true
        }, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(com.yashj.bifrost.screens.home.SECTION_LOOKS.size, cards.size)
        val boxes = cards.map { it.boundsInRoot }
        for (i in boxes.indices) for (j in i + 1 until boxes.size) assertFalse("cards $i and $j overlap: ${boxes[i]} / ${boxes[j]}", boxes[i].overlaps(boxes[j]))
    }
}
