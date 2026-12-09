package com.yashj.bifrost.screens.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.HomeRoot
import com.yashj.bifrost.data.SaveSink
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.createSeed
import com.yashj.bifrost.domain.dayKey
import com.yashj.bifrost.domain.homeDayN
import com.yashj.bifrost.domain.toggleTick
import com.yashj.bifrost.feel.FakeFeel
import com.yashj.bifrost.nav.Nav
import kotlinx.coroutines.MainScope
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

// Home with a seeded store (web Home.test.tsx, Home.todo.test.tsx, Home.identity.test.tsx).
class HomeTest {
    @get:Rule val rule = createComposeRule()

    private class NoSave : SaveSink {
        override val pending = false
        override fun schedule() {}
        override fun important() {}
        override suspend fun flush() {}
    }

    private val now = Instant.parse("2026-12-10T09:00:00Z")
    private val zone = ZoneId.of("UTC")
    private val today = dayKey(now, zone, 4)

    private fun start(f: (AppState) -> AppState = { it }): AppStore {
        val store = AppStore(f(createSeed(now, zone)), NoSave(), FakeFeel(), { now }, { zone }, MainScope())
        rule.setContent { HomeRoot(store, Nav(), photos = null) }
        return store
    }

    @Test fun seedShows5CardsWithSeedNames() {
        start()
        rule.onNodeWithText("Bifrost").assertIsDisplayed() // the title, before scrolling down
        rule.onNodeWithText("Compass").assertIsDisplayed()
        for (k in listOf("overview", "identity", "todo", "streaks", "playbook")) rule.onNodeWithTag("card-$k").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Study").performScrollTo().assertIsDisplayed()
    }

    @Test fun todoCardShowsPriority1NextStep() {
        start()
        rule.onNodeWithText("Make 5 flash cards").performScrollTo().assertIsDisplayed()
    }

    @Test fun tickingAnIdentityUpdatesDayN() {
        val store = start()
        val id = store.state.value.identities.first { it.onHome }.id
        val before = homeDayN(store.state.value, today, zone)
        rule.runOnIdle { store.act { s -> (0..3).fold(s) { acc, k -> toggleTick(acc, id, k, today) } } }
        val after = homeDayN(store.state.value, today, zone)
        assertTrue(after > before)
        rule.onNodeWithText("$after").performScrollTo().assertIsDisplayed()
    }

    @Test fun noPlaybookCardsShowsAddYourFirstCard() {
        start { it.copy(cards = emptyList()) }
        rule.onNodeWithText("Add your first card").performScrollTo().assertIsDisplayed()
    }
}
