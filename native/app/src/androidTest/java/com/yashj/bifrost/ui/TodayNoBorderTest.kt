package com.yashj.bifrost.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.domain.DayLevel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Yash (N3 feedback 12): today's flower has no border around it. Today is a Monday, so its cell is the first one of the
// first row; its left edge is where the ring used to be drawn. The captured image is opaque (window background), so
// each edge pixel is compared with the empty far-right pixel of the same row.
class TodayNoBorderTest {
    @get:Rule val rule = createComposeRule()

    private fun leftEdgeDiff(big: Boolean): Float {
        val today = "2026-12-07" // a Monday
        rule.setContent {
            Box(Modifier.testTag("cal").width(350.dp).background(Color.Black)) { FlowerCalendar(listOf(DayLevel(today, 0, true, false)), Color.Red, today, big = big) }
        }
        val img = rule.onNodeWithTag("cal").captureToImage().toPixelMap()
        val density = rule.density.density
        val head = (14 * density).toInt() // past the weekday letters
        var most = 0f
        for (y in head until img.height) for (x in 0..(1.5f * density).toInt()) {
            val a = img[x, y]; val b = img[img.width - 1, y]
            most = maxOf(most, maxOf(kotlin.math.abs(a.red - b.red), kotlin.math.abs(a.green - b.green), kotlin.math.abs(a.blue - b.blue)))
        }
        return most
    }

    @Test fun todayHasNoBorder() = assertTrue("ring drawn", leftEdgeDiff(big = false) < .2f)
    @Test fun bigTodayHasNoBorder() = assertTrue("ring drawn", leftEdgeDiff(big = true) < .2f)
}
