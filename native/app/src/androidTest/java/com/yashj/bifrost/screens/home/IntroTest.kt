package com.yashj.bifrost.screens.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// N4 Task 4: the app-open intro (Yash's pick I1 Bridge, refined).
class IntroTest {
    @get:Rule val rule = createComposeRule()

    @Test fun introPlaysOncePerStart() {
        rule.mainClock.autoAdvance = false // setContent would otherwise wait the whole intro out
        val app = TestApp(rule, intro = true)
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithTag("intro").assertExists()
        rule.mainClock.advanceTimeBy(INTRO_MS.toLong() + 200)
        rule.waitForIdle()
        rule.onNodeWithTag("intro").assertDoesNotExist()
        assertTrue(app.store.introPlayed)
        rule.mainClock.autoAdvance = true
        // Out to a section and back: Home does not play it again.
        app.open(Section(SectionId.Todo))
        rule.runOnIdle { app.nav.pop() }
        rule.waitForIdle()
        rule.onNodeWithTag("intro").assertDoesNotExist()
        rule.onNodeWithTag("card-overview").assertIsDisplayed()
    }

    @Test fun tapSkipsToEndState() {
        rule.mainClock.autoAdvance = false // setContent would otherwise wait the whole intro out
        val app = TestApp(rule, intro = true)
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithTag("intro").performClick()
        rule.mainClock.advanceTimeBy(100)
        rule.waitForIdle()
        rule.onNodeWithTag("intro").assertDoesNotExist()
        assertTrue(app.store.introPlayed)
        rule.onNodeWithTag("card-overview").assertIsDisplayed()
    }

    @Test fun noIntroWhenAlreadyPlayed() {
        TestApp(rule)
        rule.onNodeWithTag("intro").assertDoesNotExist()
    }
}
