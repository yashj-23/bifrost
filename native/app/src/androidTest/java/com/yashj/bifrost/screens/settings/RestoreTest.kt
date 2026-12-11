package com.yashj.bifrost.screens.settings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.app.previewLine
import com.yashj.bifrost.data.BackupDir
import com.yashj.bifrost.data.DailyJobs
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.data.ReadResult
import com.yashj.bifrost.data.SnapReason
import com.yashj.bifrost.data.Snapshots
import com.yashj.bifrost.data.readBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.Instant

// Restore from backup in the Settings sheet (N4 Task 2), with a fake file picker.
class RestoreTest {
    @get:Rule val rule = createComposeRule()

    private object NoDir : BackupDir {
        override fun write(name: String, bytes: ByteArray) {}
        override fun list(): List<String> = emptyList()
        override fun delete(name: String) {}
    }

    private val root = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "restore-test").apply { deleteRecursively(); mkdirs() }
    private val jobs = DailyJobs(Snapshots(File(root, "snaps").apply { mkdirs() }), Photos(File(root, "photos").apply { mkdirs() }), NoDir, "0.8.0-next")

    private fun asset(name: String): String =
        InstrumentationRegistry.getInstrumentation().context.assets.open(name).bufferedReader().readText()

    private fun file(text: String) = Picked(text.length.toLong()) { text }

    private fun open(): TestApp {
        val app = TestApp(rule, daily = jobs)
        rule.onNodeWithContentDescription("Quick capture. Hold for settings").performTouchInput { down(center); advanceEventTime(800); up() }
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        return app
    }

    private fun restore(app: TestApp, p: Picked?) {
        app.picked = p
        rule.onNodeWithText("Restore from backup").performScrollTo().performClick()
        rule.waitUntil(3000) { app.store.ui.value.toasts.isNotEmpty() || runCatching { rule.onNodeWithText("Replace everything?").assertExists() }.isSuccess || runCatching { rule.onNodeWithText("Restore from backup").assertExists() }.isSuccess }
        rule.waitForIdle()
    }

    @Test fun validBackupPreviewCounts() {
        val app = open()
        val text = asset("backup-valid.json")
        val ok = readBackup(text, text.length.toLong(), Instant.now()) as ReadResult.Ok
        restore(app, file(text))
        rule.waitUntil(3000) { runCatching { rule.onNodeWithText("Replace everything?").assertExists() }.isSuccess }
        rule.onNodeWithText(previewLine(ok.preview, app.today)).assertExists()
        rule.onNodeWithText("Replace").performScrollTo().performClick()
        rule.waitUntil(3000) { app.store.ui.value.toasts.any { it.text == "Restored" } }
        assertEquals(ok.state, app.s)
        assertEquals(SnapReason.PreImport, jobs.snaps.list().single().reason)
    }

    // Final review: there is no "go back" screen for a restore, so the preview must not promise one.
    @Test fun previewPromisesNoWayBack() {
        val app = open()
        restore(app, file(asset("backup-valid.json")))
        rule.waitUntil(3000) { runCatching { rule.onNodeWithText("Replace everything?").assertExists() }.isSuccess }
        rule.onNodeWithText("go back", substring = true).assertDoesNotExist()
        rule.onNodeWithText("A copy of your current data is kept on this phone.", substring = true).assertExists()
    }

    @Test fun cancelKeepsEverything() {
        val app = open()
        val before = app.s
        restore(app, file(asset("backup-valid.json")))
        rule.waitUntil(3000) { runCatching { rule.onNodeWithText("Replace everything?").assertExists() }.isSuccess }
        rule.onNodeWithText("Cancel").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals(before, app.s)
        assertTrue(jobs.snaps.list().isEmpty())
    }

    @Test fun newerBackupError() {
        val app = open()
        restore(app, file(asset("backup-newer.json")))
        rule.waitUntil(3000) { runCatching { rule.onNodeWithText("This backup is from a newer version of the app.").assertExists() }.isSuccess }
    }

    // Review Focus 2: cancelling the picker, an empty file and a non-JSON file change nothing.
    @Test fun cancelAndJunkFiles() {
        val app = open()
        val before = app.s
        restore(app, null)
        rule.onNodeWithText("That file isn't a Bifrost backup.").assertDoesNotExist()
        restore(app, file(""))
        rule.waitUntil(3000) { runCatching { rule.onNodeWithText("That file isn't a Bifrost backup.").assertExists() }.isSuccess }
        restore(app, file("hello, not json {"))
        rule.waitUntil(3000) { runCatching { rule.onNodeWithText("That file isn't a Bifrost backup.").assertExists() }.isSuccess }
        restore(app, Picked(40L * 1024 * 1024) { error("a too-big file is never read") })
        rule.waitUntil(3000) { runCatching { rule.onNodeWithText("That file is too big to be a backup.").assertExists() }.isSuccess }
        assertEquals(before, app.s)
    }

    @Test fun badPhotoDroppedWithCount() {
        val app = open()
        restore(app, file(asset("backup-bad-photo.json")))
        rule.waitUntil(3000) { runCatching { rule.onNodeWithText("Replace everything?").assertExists() }.isSuccess }
        rule.onNodeWithText("Fixed while reading").performScrollTo()
        rule.onNodeWithText("Dropped 1 broken photo", substring = true).performScrollTo()
    }

    // Review Focus 1: the 3-year file is read off the main thread while the sheet says so. (The 2 s preview target is
    // timed in Task 6 on a speed-compiled build; this debug test APK runs interpreted.)
    @Test fun threeYearRestoreOffMainThread() {
        val app = open()
        val text = asset("backup-3year.json")
        var readOn: Thread? = null
        val gate = java.util.concurrent.CountDownLatch(1)
        app.picked = Picked(text.length.toLong()) { readOn = Thread.currentThread(); gate.await(); text }
        rule.onNodeWithText("Restore from backup").performScrollTo().performClick()
        rule.waitUntil(3000) { runCatching { rule.onNodeWithText("Reading the backup…").assertExists() }.isSuccess }
        gate.countDown()
        rule.waitUntil(30000) { runCatching { rule.onNodeWithText("Replace everything?").assertExists() }.isSuccess }
        assertTrue(readOn != null && readOn != android.os.Looper.getMainLooper().thread)
    }
}
