package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppJson
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.addDays
import com.yashj.bifrost.domain.at
import com.yashj.bifrost.domain.seedAt
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// Port of src/store/snapshots.test.ts.
class SnapshotsTest {
    @get:Rule val tmp = TemporaryFolder()
    private val now = at(2026, 12, 7, 9)
    private fun snaps() = Snapshots(tmp.root.resolve("snapshots"))
    private fun json(s: AppState) = AppJson.encodeToString(AppState.serializer(), s)
    private val state by lazy { json(seedAt(now)) }

    @Test fun `daily snapshot once per day keeps 7`() {
        val sn = snaps()
        val days = List(9) { addDays("2026-12-01", it) }
        for (d in days) assertTrue(sn.dailyIfNeeded(state, emptyList(), d, now))
        var daily = sn.list().filter { it.reason == SnapReason.Daily }
        assertEquals(days.drop(2).reversed(), daily.map { it.day })
        val next = addDays(days[8], 1)
        assertTrue(sn.dailyIfNeeded(state, emptyList(), next, now))
        assertEquals(false, sn.dailyIfNeeded(state, emptyList(), next, now))
        daily = sn.list().filter { it.reason == SnapReason.Daily }
        assertEquals(7, daily.size)
        assertEquals(1, daily.count { it.day == next })
    }

    @Test fun `a repeat daily check reads no stored copies`() {
        val sn = snaps()
        assertTrue(sn.dailyIfNeeded(state, emptyList(), "2026-12-07", now))
        val before = sn.reads
        assertEquals(false, sn.dailyIfNeeded(state, emptyList(), "2026-12-07", now))
        assertEquals(before, sn.reads)
    }

    @Test fun `pre-migration and pre-import keep the newest 5 together`() {
        val sn = snaps()
        for (i in 0 until 4) sn.take("""{"n":$i}""", SnapReason.PreMigration, now, emptyList())
        for (i in 4 until 8) sn.take("""{"n":$i}""", SnapReason.PreImport, now, emptyList())
        val kept = sn.list()
        assertEquals(listOf(7, 6, 5, 4, 3).map { """{"n":$it}""" }, kept.map { sn.read(it.id) })
    }

    @Test fun `a new snapshot survives when stored ones carry a later clock time`() {
        val sn = snaps()
        for (i in 0 until 5) sn.take("""{"n":"old$i"}""", SnapReason.PreImport, at(2030, 1, i + 1, 0), emptyList())
        sn.take("""{"n":"fresh1"}""", SnapReason.PreImport, now, emptyList())
        sn.take("""{"n":"fresh2"}""", SnapReason.PreMigration, now, emptyList())
        val states = sn.list().map { sn.read(it.id) }
        assertEquals(5, states.size)
        assertTrue("""{"n":"fresh1"}""" in states && """{"n":"fresh2"}""" in states)
    }

    @Test fun `a new daily snapshot survives after the clock moves back`() {
        val sn = snaps()
        for (i in 0 until 7) sn.dailyIfNeeded(state, emptyList(), addDays("2030-01-01", i), at(2030, 1, i + 1, 0))
        assertTrue(sn.dailyIfNeeded(state, emptyList(), "2026-12-07", now))
        val daily = sn.list().filter { it.reason == SnapReason.Daily }
        assertEquals(7, daily.size)
        assertEquals(1, daily.count { it.day == "2026-12-07" })
    }

    @Test fun `two daily calls at once for the same day write one snapshot`() {
        val sn = snaps()
        val pool = Executors.newFixedThreadPool(2)
        val results = List(2) { pool.submit<Boolean> { sn.dailyIfNeeded(state, emptyList(), "2026-12-07", now) } }.map { it.get(5, TimeUnit.SECONDS) }
        pool.shutdown()
        assertEquals(1, results.count { it })
        assertEquals(1, sn.list().count { it.day == "2026-12-07" })
    }

    @Test fun `pinned snapshots are never evicted`() {
        val sn = snaps()
        repeat(10) { sn.take("raw $it", SnapReason.RawFailure, now, emptyList()) }
        repeat(12) { sn.take("{}", SnapReason.PreImport, now, emptyList()) }
        repeat(12) { sn.take("{}", SnapReason.PreMigration, now, emptyList()) }
        repeat(12) { sn.dailyIfNeeded(state, emptyList(), addDays("2026-12-01", it), now) }
        val raw = sn.list().filter { it.reason == SnapReason.RawFailure }
        assertEquals(10, raw.size)
        assertTrue(raw.all { it.pinned })
    }

    @Test fun `lists newest first, times never tie`() {
        val sn = snaps()
        sn.take("""{"a":1}""", SnapReason.PreImport, now, emptyList())
        sn.take("x", SnapReason.RawFailure, now, emptyList())
        val list = sn.list()
        assertEquals(listOf(SnapReason.RawFailure, SnapReason.PreImport), list.map { it.reason })
        assertEquals(listOf(true, false), list.map { it.pinned })
        assertTrue(list[0].at > list[1].at)
    }

    @Test fun `restore returns the state without writing the doc`() {
        val sn = snaps()
        val s = seedAt(now)
        val store = FileDocStore(tmp.root)
        sn.take(json(s), SnapReason.PreImport, now, emptyList())
        assertEquals(s, restoreSnapshot(sn, sn.list()[0].id, now))
        assertEquals(null, store.read())
        assertFailsWith<IllegalStateException> { restoreSnapshot(sn, "missing", now) }
    }

    @Test fun `photo gc keeps files referenced by a snapshot`() {
        val sn = snaps()
        val photos = Photos(tmp.root.resolve("photos"))
        val live = seedAt(now).let { s -> s.copy(identities = s.identities.mapIndexed { i, x -> if (i == 0) x.copy(photoId = "p0") else x }) }
        for (id in listOf("p0", "p1", "p2")) photos.put(id, byteArrayOf(1, 2, 3))
        sn.take("{}", SnapReason.PreImport, now, listOf("p1"))
        assertEquals(1, photos.gc({ live }, sn, since = Long.MAX_VALUE))
        assertEquals(listOf("p0", "p1"), photos.ids().sorted())
    }

    @Test fun `a photo saved while gc runs is kept`() {
        // Final review: gc read a copy of the state taken before the jobs started; a photo set in between was deleted.
        val photos = Photos(tmp.root.resolve("photos").apply { mkdirs() })
        val sn = Snapshots(tmp.root.resolve("snaps").apply { mkdirs() })
        photos.put("old", byteArrayOf(1))
        java.io.File(tmp.root.resolve("photos"), "old.jpg").setLastModified(1_000L)
        val started = System.currentTimeMillis() - 1
        val stale = seedAt(now) // no photos
        // The user picks a photo just as gc reads the state; the state it reads does not have it yet.
        assertEquals(1, photos.gc({ photos.put("new", byteArrayOf(2)); stale }, sn, since = started))
        assertEquals(listOf("new"), photos.ids())
    }
}
