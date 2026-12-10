package com.yashj.bifrost.app

import com.yashj.bifrost.data.DailyJobs
import com.yashj.bifrost.data.FakeBackupDir
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.data.SaveSink
import com.yashj.bifrost.data.Saver
import com.yashj.bifrost.data.SnapReason
import com.yashj.bifrost.data.Snapshots
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.DumpItem
import com.yashj.bifrost.domain.DumpType
import com.yashj.bifrost.domain.UTC
import com.yashj.bifrost.domain.UndoKey
import com.yashj.bifrost.domain.at
import com.yashj.bifrost.domain.iso
import com.yashj.bifrost.domain.removeWithUndo
import com.yashj.bifrost.domain.seedAt
import com.yashj.bifrost.feel.FakeFeel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Counts what the store asks of its saver. */
class FakeSink : SaveSink {
    var schedules = 0; var importants = 0; var flushes = 0
    override val pending = false
    override fun schedule() { schedules++ }
    override fun important() { importants++ }
    override suspend fun flush() { flushes++ }
}

// Port of src/store/store.test.ts and src/store/lifecycle.test.ts.
@OptIn(ExperimentalCoroutinesApi::class)
class AppStoreTest {
    @get:Rule val tmp = TemporaryFolder()
    private var now: Instant = at(2026, 12, 7, 9)
    private val item = DumpItem("d1", "buy milk", DumpType.Note, iso(at(2026, 12, 7, 9)))

    private fun TestScope.store(sink: SaveSink = FakeSink(), daily: DailyJobs? = null, initial: AppState = seedAt(at(2026, 12, 7, 9))) =
        AppStore(initial, sink, FakeFeel(), { now }, { UTC }, this, daily)

    private fun TestScope.jobs(dir: FakeBackupDir = FakeBackupDir()) = DailyJobs(
        Snapshots(tmp.root.resolve("snapshots")), Photos(tmp.root.resolve("photos")), dir, "0.8.0-next", StandardTestDispatcher(testScheduler),
    )

    @Test fun `act updates data and schedules a save`() = runTest {
        val sink = FakeSink()
        val s = store(sink)
        s.act { it.copy(dump = listOf(item)) }
        assertEquals(listOf(item), s.state.value.dump)
        assertEquals(1, sink.schedules)
        assertEquals(0, sink.importants)
    }

    @Test fun `act with important uses the idle path`() = runTest {
        val sink = FakeSink()
        store(sink).act(important = true) { it.copy(dump = emptyList()) }
        assertEquals(0 to 1, sink.schedules to sink.importants)
    }

    @Test fun `save failure shows the banner after 3`() = runTest {
        lateinit var s: AppStore
        val saver = Saver(backgroundScope, { s.state.value }, { _: AppState -> error("disk full") }, onFail = { s.onSaveFail(it) }, onOk = { s.onSaveOk() })
        s = store(saver)
        s.act { it.copy(dump = emptyList()) }
        advanceTimeBy(251); runCurrent()
        assertEquals(listOf("Couldn't save. Trying again…"), s.ui.value.toasts.map { it.text })
        assertFalse(s.ui.value.saveFailed)
        advanceTimeBy(1000); runCurrent()
        assertFalse(s.ui.value.saveFailed)
        advanceTimeBy(2000); runCurrent()
        assertTrue(s.ui.value.saveFailed)
        assertEquals(1, s.ui.value.toasts.size) // repeats replace each other (the banner says the rest)
        s.onSaveOk() // the next good write
        assertFalse(s.ui.value.saveFailed)
    }

    @Test fun `toastOnce queues a text only if it is not already queued`() = runTest {
        val s = store()
        s.toastOnce("Cut to 100 characters"); s.toastOnce("Cut to 100 characters")
        assertEquals(listOf("Cut to 100 characters"), s.ui.value.toasts.map { it.text })
        s.dismissToast(s.ui.value.toasts[0].id)
        s.toastOnce("Cut to 100 characters")
        assertEquals(1, s.ui.value.toasts.size)
    }

    @Test fun `toasts get their own ids and can be dismissed`() = runTest {
        val s = store()
        s.toast("Saved"); s.toast("Area added")
        val t = s.ui.value.toasts
        assertEquals(listOf("Saved", "Area added"), t.map { it.text })
        assertNotEquals(t[0].id, t[1].id)
        s.dismissToast(t[0].id)
        assertEquals(listOf(t[1].id), s.ui.value.toasts.map { it.id })
    }

    // Final review: 8 quick Bins (or 5 holds) queued 8 toasts, about 40 s. A new toast replaces a queued one with the
    // same text, so only the latest Undo is offered and later toasts don't wait behind stale ones.
    @Test fun `a toast replaces a queued one with the same text`() = runTest {
        val s = store()
        var undone = ""
        s.toast("Binned", ToastAction("Undo") { undone += "a" })
        s.toast("Sorted")
        s.toast("Binned", ToastAction("Undo") { undone += "b" })
        assertEquals(listOf("Sorted", "Binned"), s.ui.value.toasts.map { it.text })
        s.ui.value.toasts.last().action!!.run()
        assertEquals("b", undone)
    }

    @Test fun `actUndoable shows Undo and Undo puts the item back`() = runTest {
        val s = store()
        val step = s.state.value.steps[1]
        s.actUndoable("Step deleted") { removeWithUndo(it, UndoKey.Steps, step.id) }
        assertFalse(s.state.value.steps.any { it.id == step.id })
        val toast = s.ui.value.toasts.single()
        assertEquals("Step deleted" to "Undo", toast.text to toast.action?.label)
        toast.action!!.run()
        assertEquals(step, s.state.value.steps[1])
        assertEquals(emptyList(), s.ui.value.toasts)
    }

    // ---- the day clock (lifecycle.test.ts) ----

    @Test fun `stop flushes`() = runTest {
        val sink = FakeSink()
        val clock = DayClock(store(sink), sink, backgroundScope)
        clock.start(); clock.stop(); runCurrent()
        assertEquals(1, sink.flushes)
    }

    @Test fun `start checks the day`() = runTest {
        now = at(2026, 12, 7, 23)
        val s = store()
        val clock = DayClock(s, FakeSink(), backgroundScope)
        clock.start(); runCurrent()
        assertEquals("2026-12-07", s.today.value)
        clock.stop()
        now = at(2026, 12, 8, 5)
        clock.start(); runCurrent()
        assertEquals("2026-12-08", s.today.value)
    }

    @Test fun `no checks after stop`() = runTest {
        val sink = FakeSink()
        val s = store(sink)
        val clock = DayClock(s, sink, backgroundScope)
        clock.start(); runCurrent(); clock.stop(); runCurrent()
        now = at(2026, 12, 9, 9)
        advanceTimeBy(120_000); runCurrent()
        assertEquals("2026-12-07", s.today.value)
    }

    @Test fun `day change while open runs the daily jobs once per day`() = runTest {
        val dir = FakeBackupDir()
        val jobs = jobs(dir)
        now = at(2026, 12, 8, 3, 59)
        val s = store(daily = jobs)
        val clock = DayClock(s, FakeSink(), backgroundScope)
        clock.start(); advanceUntilIdle()
        assertEquals("2026-12-07", s.today.value)
        assertEquals(listOf("bifrost-2026-12-07.json"), dir.files.keys.toList())
        assertEquals(iso(now), s.state.value.settings.lastBackupAt)

        now = at(2026, 12, 8, 4, 1)
        advanceTimeBy(60_001); runCurrent(); advanceUntilIdle()
        assertEquals("2026-12-08", s.today.value)
        assertEquals(listOf("bifrost-2026-12-07.json", "bifrost-2026-12-08.json"), dir.files.keys.toList())
        assertEquals(listOf("2026-12-08", "2026-12-07"), jobs.snaps.list().filter { it.reason == SnapReason.Daily }.map { it.day })

        now = at(2026, 12, 8, 4, 2)
        advanceTimeBy(60_001); runCurrent()
        clock.stop(); clock.start(); advanceUntilIdle()
        assertEquals(2, dir.writes.size)
        assertEquals(2, jobs.snaps.list().size)
        clock.stop()
    }

    @Test fun `plans the Playbook on start and again on a new day`() = runTest {
        now = at(2026, 12, 8, 9)
        val s = store(daily = jobs())
        val clock = DayClock(s, FakeSink(), backgroundScope)
        clock.start(); advanceUntilIdle()
        assertEquals("2026-12-08", s.state.value.dailyPlan.first().day)
        assertEquals(7, s.state.value.dailyPlan.size)
        clock.stop()
        now = at(2026, 12, 9, 9)
        clock.start(); advanceUntilIdle()
        assertEquals("2026-12-09", s.state.value.dailyPlan.first().day)
        assertEquals(7, s.state.value.dailyPlan.size)
        clock.stop()
    }

    @Test fun `a failed daily backup shows the toast`() = runTest {
        val s = store(daily = jobs(FakeBackupDir().apply { failWrite = true }))
        s.onDayCheck(); advanceUntilIdle()
        assertEquals(listOf("Daily backup couldn't be saved"), s.ui.value.toasts.map { it.text })
        assertEquals(null, s.state.value.settings.lastBackupAt)
    }

    @Test fun `a photo set after the jobs started is kept`() = runTest {
        // Final review: gc used the state captured before the jobs ran, so a photo set in between was deleted.
        val jobs = jobs()
        val s = store(daily = jobs)
        val id = s.state.value.identities[0].id
        s.onDayCheck() // the jobs are queued with the state as it is now
        jobs.photos.put("picked", byteArrayOf(1, 2, 3))
        jobs.photos.file("picked").setLastModified(1_000L) // even with an old file time, the live state keeps it
        s.act { st -> st.copy(identities = st.identities.map { if (it.id == id) it.copy(photoId = "picked") else it }) }
        advanceUntilIdle()
        assertEquals(listOf("picked"), jobs.photos.ids())
    }

    @Test fun `deletes photos that nothing uses before the daily backup reads them`() = runTest {
        val jobs = jobs()
        jobs.photos.put("replaced", byteArrayOf(1, 2, 3))
        jobs.photos.file("replaced").setLastModified(1_000L) // an old photo, not one picked during the jobs
        store(daily = jobs).onDayCheck(); advanceUntilIdle()
        assertEquals(emptyList(), jobs.photos.ids())
    }
}
