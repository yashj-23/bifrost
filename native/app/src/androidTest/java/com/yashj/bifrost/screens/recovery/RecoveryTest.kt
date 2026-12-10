package com.yashj.bifrost.screens.recovery

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.app.Boot
import com.yashj.bifrost.app.boot
import com.yashj.bifrost.data.SnapReason
import com.yashj.bifrost.data.SnapshotMeta
import com.yashj.bifrost.data.encodeState
import com.yashj.bifrost.domain.createSeed
import com.yashj.bifrost.feel.FakeFeel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.ZoneId

// Port of src/screens/recovery/Recovery.test.tsx, plus the boot paths that lead to each screen (N4 Task 3).
class RecoveryTest {
    @get:Rule val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun dir(name: String) = File(context.cacheDir, "recovery-test/$name").apply { deleteRecursively(); mkdirs() }
    private fun bootIn(files: File) = runBlocking { boot(context, MainScope(), FakeFeel(), files) }

    private val snaps = listOf(
        SnapshotMeta("s2", "2026-12-09T20:05:00.000Z", SnapReason.RawFailure, pinned = true, seq = 2, photoIds = emptyList()),
        SnapshotMeta("s1", "2026-12-08T03:00:00.000Z", SnapReason.Daily, pinned = false, day = "2026-12-08", seq = 1, photoIds = emptyList()),
    )

    @Test fun brokenDocShowsRecoveryWithDates() {
        rule.setContent { RecoveryScreen(snaps, ZoneId.of("UTC"), onAdopt = {}, onFresh = {}, onExportRaw = {}) }
        rule.onNodeWithText("Your data couldn't be read.").assertIsDisplayed()
        rule.onNodeWithText("The copy that couldn't be read").assertIsDisplayed()
        rule.onNodeWithText("9 Dec 2026, 20:05").assertIsDisplayed()
        rule.onNodeWithText("Daily copy").assertIsDisplayed()
        rule.onNodeWithText("Export raw data").performScrollTo()
    }

    @Test fun adoptAsksThenLoads() {
        var adopted: String? = null
        rule.setContent { RecoveryScreen(snaps, ZoneId.of("UTC"), onAdopt = { adopted = it }, onFresh = {}, onExportRaw = {}) }
        rule.onAllUse()[1].performClick(); rule.waitForIdle()
        rule.onNodeWithText("Replace with this copy?").assertIsDisplayed()
        assertEquals(null, adopted)
        rule.onNodeWithText("Yes, use it").performClick(); rule.waitForIdle()
        assertEquals("s1", adopted)
    }

    @Test fun adoptUnreadableCopyShowsError() {
        rule.setContent { RecoveryScreen(snaps, ZoneId.of("UTC"), onAdopt = { error("unreadable") }, onFresh = {}, onExportRaw = {}) }
        rule.onAllUse()[0].performClick(); rule.waitForIdle()
        rule.onNodeWithText("Yes, use it").performClick(); rule.waitForIdle()
        rule.onNodeWithText("This copy couldn't be read either. Try another one.").assertIsDisplayed()
    }

    @Test fun startFreshAsksFirst() {
        var fresh = 0
        rule.setContent { RecoveryScreen(emptyList(), ZoneId.of("UTC"), onAdopt = {}, onFresh = { fresh++ }, onExportRaw = {}) }
        rule.onNodeWithText("There are no saved copies.").assertIsDisplayed()
        rule.onNodeWithText("Start fresh").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Start with the example data? The unreadable copy stays saved.").assertIsDisplayed()
        rule.onNodeWithText("Yes, start fresh").performClick(); rule.waitForIdle()
        assertEquals(1, fresh)
    }

    // Boot: a damaged but repairable document opens Home with the "We fixed…" sheet.
    @Test fun repairedShowsFixedSheet() {
        val files = dir("repaired")
        val doc = encodeState(createSeed(Instant.parse("2026-12-10T09:00:00Z"), ZoneId.of("UTC"))).replaceFirst("\"areas\":[", "\"areas\":[{\"broken\":true},")
        File(files, "state.json").writeText(doc)
        val b = bootIn(files) as Boot.Ready
        val sheet = b.store.ui.value.sheet as Fixed
        assertTrue(sheet.fixes.any { it.startsWith("Removed 1 broken area") })
        val app = TestApp(rule)
        rule.runOnIdle { app.store.openSheet(sheet) }
        rule.waitForIdle()
        rule.onNodeWithText("We fixed ${sheet.fixes.size} small ${if (sheet.fixes.size == 1) "problem" else "problems"} in your data").assertIsDisplayed()
        rule.onNodeWithText(sheet.fixes[0], substring = true).performScrollTo()
    }

    // Boot: an unreadable document goes to recovery; adopting a copy starts the app with it.
    @Test fun brokenBootAdoptsSnapshot() {
        val files = dir("broken")
        File(files, "state.json").writeText("{ not json")
        val b = bootIn(files) as Boot.Broken
        assertTrue(b.snaps.any { it.reason == SnapReason.RawFailure })
        val ready = runBlocking { b.fresh() }
        assertTrue(ready.store.state.value.areas.isNotEmpty())
        assertTrue(File(files, "state.json").readText().startsWith("{\""))
    }

    // Review Focus 3: the newer screen never writes, even with the clock running for 10 minutes.
    @Test fun newerNeverWrites() {
        val files = dir("newer")
        val doc = encodeState(createSeed(Instant.parse("2026-12-10T09:00:00Z"), ZoneId.of("UTC"))).replaceFirst("\"schemaVersion\":2", "\"schemaVersion\":9")
        val f = File(files, "state.json").apply { writeText(doc) }
        val bytes = f.readBytes(); val mtime = f.lastModified()
        val b = bootIn(files) as Boot.Newer
        assertEquals(9, b.version)
        rule.setContent { NewerScreen(b.version, onExport = {}) }
        rule.onNodeWithText("This data is from a newer version. Install the latest app.").assertIsDisplayed()
        rule.onNodeWithText("Export backup").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(10 * 60_000L); rule.waitForIdle()
        assertArrayEquals(bytes, f.readBytes())
        assertEquals(mtime, f.lastModified())
        assertEquals(listOf("state.json"), files.list()!!.filter { it.endsWith(".json") })
    }

    @Test fun bannerAfter3FailuresHidesAfterSuccess() {
        val app = TestApp(rule)
        rule.runOnIdle { app.store.onSaveFail(2) }
        rule.waitForIdle()
        rule.onNodeWithText("Your changes couldn't be saved.").assertDoesNotExist()
        rule.runOnIdle { app.store.onSaveFail(3) }
        rule.waitForIdle()
        rule.onNodeWithText("Your changes couldn't be saved.").assertIsDisplayed()
        rule.onNodeWithText("Export backup").assertIsDisplayed()
        rule.runOnIdle { app.store.onSaveOk() }
        rule.waitForIdle()
        rule.onNodeWithText("Your changes couldn't be saved.").assertDoesNotExist()
    }
}

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllUse() =
    onAllNodes(androidx.compose.ui.test.hasText("Use this copy")).fetchSemanticsNodes().indices.map { onAllNodes(androidx.compose.ui.test.hasText("Use this copy"))[it] }
