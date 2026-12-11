package com.yashj.bifrost

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onRoot
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Root
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.data.SaveSink
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.createSeed
import com.yashj.bifrost.domain.dayKey
import com.yashj.bifrost.feel.FakeFeel
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.Route
import com.yashj.bifrost.nav.navKey
import com.yashj.bifrost.ui.Bursts
import kotlinx.coroutines.MainScope
import java.time.Instant
import java.time.ZoneId

/** The whole app (zoom stack, sheets, toasts) on a seeded store, for screen tests. */
class TestApp(
    val rule: ComposeContentTestRule,
    f: (AppState) -> AppState = { it },
    val photos: Photos? = null,
    daily: com.yashj.bifrost.data.DailyJobs? = null,
    /** The phone's text size, as Settings > Font size sets it (null = the test device's own). */
    fontScale: Float? = null,
    /** Play the app-open intro on the first Home (off by default, so taps in other tests reach Home at once). */
    intro: Boolean = false,
) {
    private class NoSave : SaveSink {
        override val pending = false
        override fun schedule() {}
        override fun important() {}
        override suspend fun flush() {}
    }

    /** The fake clock: move it, then call store.onDayCheck(). */
    var now: Instant = Instant.parse("2026-12-10T09:00:00Z")
    val zone: ZoneId = ZoneId.of("UTC")
    val today = dayKey(now, zone, 4)
    val feel = FakeFeel()
    val store = AppStore(f(createSeed(now, zone)), NoSave(), feel, { now }, { zone }, MainScope(), daily)

    /** What the Restore button's file picker hands back (null = cancelled). */
    var picked: com.yashj.bifrost.screens.settings.Picked? = null
    val nav = Nav()
    val s get() = store.state.value

    init {
        store.introPlayed = !intro
        rule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                com.yashj.bifrost.screens.settings.LocalFilePicker provides { done -> done(picked) },
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, fontScale ?: d.fontScale),
            ) {
                Root(store, nav, photos, Bursts())
            }
        }
    }

    /** Opens `routes` one after another, each from its own card key, and waits for the zooms to end. */
    fun open(vararg routes: Route): TestApp {
        for (r in routes) {
            rule.runOnIdle { nav.push(r, navKey(r)) }
            rule.waitForIdle()
        }
        return this
    }

    /**
     * Brings a node into view by scrolling the page itself. performScrollTo only moves the nearest scrollable parent,
     * which inside a swipe pager (To-do, Streaks) is the sideways pager, not the page (N8).
     */
    fun scrollPageTo(node: androidx.compose.ui.test.SemanticsNodeInteraction) {
        val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot
        repeat(12) {
            val b = node.fetchSemanticsNode().let { n -> androidx.compose.ui.geometry.Rect(n.positionInRoot, n.size.toSize()) }
            if (b.top >= screen.top + 100 && b.bottom <= screen.bottom - 50) return
            val up = b.bottom > screen.bottom - 50
            rule.onRoot().performTouchInput { if (up) swipeUp(startY = centerY + 400f, endY = centerY - 400f) else swipeDown(startY = centerY - 400f, endY = centerY + 400f) }
            rule.waitForIdle()
        }
    }
}
