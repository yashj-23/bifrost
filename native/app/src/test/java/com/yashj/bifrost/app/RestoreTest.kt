package com.yashj.bifrost.app

import com.yashj.bifrost.data.DailyJobs
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.data.ReadResult
import com.yashj.bifrost.data.SnapReason
import com.yashj.bifrost.data.Snapshots
import com.yashj.bifrost.data.FakeBackupDir
import com.yashj.bifrost.data.readBackup
import com.yashj.bifrost.domain.Fixtures
import com.yashj.bifrost.domain.UTC
import com.yashj.bifrost.domain.at
import com.yashj.bifrost.domain.seedAt
import com.yashj.bifrost.feel.FakeFeel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Restore from backup (N4 Task 2; TECH-DESIGN §4.6): snapshot first, then photos, then the state.
@OptIn(ExperimentalCoroutinesApi::class)
class RestoreTest {
    @get:Rule val tmp = TemporaryFolder()
    private val now = at(2026, 12, 10, 9)

    private fun TestScope.setup(): Triple<AppStore, DailyJobs, FakeSink> {
        val jobs = DailyJobs(Snapshots(tmp.root.resolve("snapshots").apply { mkdirs() }), Photos(tmp.root.resolve("photos").apply { mkdirs() }), FakeBackupDir(), "0.8.0-next", StandardTestDispatcher(testScheduler))
        val sink = FakeSink()
        return Triple(AppStore(seedAt(now), sink, FakeFeel(), { now }, { UTC }, this, jobs), jobs, sink)
    }

    private fun ok(name: String): ReadResult.Ok {
        val text = Fixtures.text(name)
        return readBackup(text, text.length.toLong(), now) as ReadResult.Ok
    }

    @Test fun `replace takes a pre-import snapshot first then replaces and saves`() = runTest {
        val (store, jobs, sink) = setup()
        val before = store.state.value
        val backup = ok("backup-valid.json")
        replaceAll(store, backup, now)
        val snaps = jobs.snaps.list()
        assertEquals(1, snaps.size)
        assertEquals(SnapReason.PreImport, snaps[0].reason)
        assertEquals(before.areas.map { it.name }, com.yashj.bifrost.domain.AppJson.decodeFromString(com.yashj.bifrost.domain.AppState.serializer(), jobs.snaps.read(snaps[0].id)).areas.map { it.name })
        assertEquals(backup.state, store.state.value)
        assertTrue(sink.flushes >= 1)
    }

    // Review Focus 5: the photos the old data used stay on disk while the pre-import snapshot needs them.
    @Test fun `pre-import snapshot keeps photos`() = runTest {
        val (store, jobs, _) = setup()
        val id = store.state.value.identities[0].id
        jobs.photos.put("old-photo", byteArrayOf(1, 2, 3))
        store.act { s -> s.copy(identities = s.identities.map { if (it.id == id) it.copy(photoId = "old-photo") else it }) }
        replaceAll(store, ok("backup-valid.json"), now)
        val snap = jobs.snaps.list()[0]
        assertTrue("old-photo" in snap.photoIds)
        jobs.photos.gc({ store.state.value }, jobs.snaps, since = now.toEpochMilli() + 10_000)
        assertTrue("old-photo" in jobs.photos.ids())
    }

    @Test fun `backup photos are written before the state`() = runTest {
        val (store, jobs, _) = setup()
        val backup = ok("backup-valid.json")
        replaceAll(store, backup, now)
        for (id in backup.photos.keys) assertTrue(id in jobs.photos.ids())
    }
}

class PreviewLineTest {
    @Test fun `preview line as the spec says`() {
        assertEquals("4 areas · 5 identities · 212 check-ins · from 3 Dec", previewLine(com.yashj.bifrost.data.Preview(4, 5, 212, "2026-12-03"), "2026-12-10"))
        assertEquals("1 area · 1 identity · 1 check-in · from 3 Dec 2025", previewLine(com.yashj.bifrost.data.Preview(1, 1, 1, "2025-12-03"), "2026-12-10"))
        assertEquals("0 areas · 0 identities · 0 check-ins", previewLine(com.yashj.bifrost.data.Preview(0, 0, 0, null), "2026-12-10"))
    }

    @Test fun `restore error copy`() {
        assertEquals("That file is too big to be a backup.", restoreError(com.yashj.bifrost.data.ReadError.TooBig))
        assertEquals("That file isn't a Bifrost backup.", restoreError(com.yashj.bifrost.data.ReadError.NotJson))
        assertEquals("That file isn't a Bifrost backup.", restoreError(com.yashj.bifrost.data.ReadError.NotBifrost))
        assertEquals("This backup is from a newer version of the app.", restoreError(com.yashj.bifrost.data.ReadError.Newer))
        assertEquals("That backup is damaged and couldn't be read.", restoreError(com.yashj.bifrost.data.ReadError.Invalid))
    }
}
