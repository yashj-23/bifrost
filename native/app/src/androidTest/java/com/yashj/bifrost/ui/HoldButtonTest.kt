package com.yashj.bifrost.ui

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

// Port of src/ui/useHold.test.tsx: hold 650 ms to confirm; letting go early cancels.
class HoldButtonTest {
    @get:Rule val rule = createComposeRule()

    private var starts = 0
    private var stops = 0
    private var done = 0

    private fun start() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            HoldButton(
                label = "Hold to delete",
                onStart = { starts++; { stops++ } },
                onDone = { done++ },
                modifier = Modifier.testTag("hold").size(200.dp, 56.dp),
            )
        }
    }

    @Test fun holdUnder650msDoesNotFire() {
        start()
        rule.onNodeWithTag("hold").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithTag("hold").performTouchInput { up() }
        rule.mainClock.advanceTimeBy(1000)
        assertEquals(0, done)
        assertEquals(1 to 1, starts to stops)
    }

    @Test fun hold650msFiresOnce() {
        start()
        rule.onNodeWithTag("hold").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(2000)
        rule.onNodeWithTag("hold").performTouchInput { up() }
        rule.mainClock.advanceTimeBy(100)
        assertEquals(1, done)
        assertEquals(1 to 1, starts to stops)
    }
}
