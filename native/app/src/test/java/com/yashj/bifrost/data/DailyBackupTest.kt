package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppJson
import com.yashj.bifrost.domain.UTC
import com.yashj.bifrost.domain.addDays
import com.yashj.bifrost.domain.at
import com.yashj.bifrost.domain.iso
import com.yashj.bifrost.domain.seedAt
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of src/store/autoBackup.test.ts.
class DailyBackupTest {
    private val now = at(2026, 12, 7, 9)
    private val today = "2026-12-07"
    private val version = "0.1.1"
    private fun name(day: String) = "bifrost-$day.json"

    private class FakeDir : BackupDir {
        val files = sortedMapOf<String, ByteArray>()
        val writes = mutableListOf<String>()
        val deletes = mutableListOf<String>()
        var failWrite = false; var failList = false; var failDelete = false
        override fun write(name: String, bytes: ByteArray) { if (failWrite) error("disk full"); writes += name; files[name] = bytes }
        override fun list(): List<String> { if (failList) error("no permission"); return files.keys.toList() }
        override fun delete(name: String) { if (failDelete) error("locked"); deletes += name; files.remove(name) }
    }

    private fun run(dir: BackupDir, state: com.yashj.bifrost.domain.AppState = seedAt(now), photos: Map<String, ByteArray> = emptyMap()) =
        runDailyBackup(dir, state, photos, today, now, UTC, version)

    @Test fun `writes today's file`() {
        val dir = FakeDir()
        val state = seedAt(now)
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
        assertEquals(BackupRun.Written, run(dir, state, mapOf("p1" to png)))
        val file = AppJson.parseToJsonElement(dir.files[name(today)]!!.decodeToString()).jsonObject
        assertEquals("bifrost", file["app"]!!.jsonPrimitive.content)
        assertEquals(version, file["appVersion"]!!.jsonPrimitive.content)
        assertEquals(iso(now), file["exportedAt"]!!.jsonPrimitive.content)
        assertEquals(state, AppJson.decodeFromJsonElement(com.yashj.bifrost.domain.AppState.serializer(), file["state"]!!))
        assertEquals("data:image/png;base64,iVBORw0KGgo=", file["photos"]!!.jsonObject["p1"]!!.jsonPrimitive.content)
    }

    @Test fun `same day twice is skipped`() {
        val dir = FakeDir()
        val state = seedAt(now)
        assertEquals(BackupRun.Written, run(dir, state))
        // The store records lastBackupAt after a good write; the second run sees it.
        val after = state.copy(settings = state.settings.copy(lastBackupAt = iso(now)))
        assertEquals(BackupRun.Skipped, run(dir, after))
        assertEquals(1, dir.writes.size)
    }

    @Test fun `a file cut short earlier today is written again`() {
        val dir = FakeDir()
        dir.files[name(today)] = """{"app":"bifr""".toByteArray()
        assertEquals(BackupRun.Written, run(dir))
        assertTrue(dir.files[name(today)]!!.decodeToString().startsWith("""{"app":"bifrost""""))
    }

    @Test fun `a backup recorded yesterday does not skip today`() {
        val s = seedAt(now)
        assertEquals(BackupRun.Written, run(FakeDir(), s.copy(settings = s.settings.copy(lastBackupAt = iso(at(2026, 12, 6, 9))))))
    }

    @Test fun `keeps 7 newest`() {
        val dir = FakeDir()
        val old = List(9) { addDays(today, it - 9) }
        for (d in old) dir.files[name(d)] = "{}".toByteArray()
        assertEquals(BackupRun.Written, run(dir))
        assertEquals((old.drop(3) + today).map(::name), dir.list())
    }

    @Test fun `never deletes unrelated files`() {
        val dir = FakeDir()
        for (i in 1..9) dir.files[name(addDays(today, -i))] = "{}".toByteArray()
        for (n in listOf("notes.txt", "bifrost-2020-01-01.json.bak", "bifrost-2020-01-01 (1).json")) dir.files[n] = "x".toByteArray()
        assertEquals(BackupRun.Written, run(dir))
        assertTrue(listOf("notes.txt", "bifrost-2020-01-01.json.bak", "bifrost-2020-01-01 (1).json").all { it in dir.files })
        assertEquals(3, dir.deletes.size)
        assertTrue(dir.deletes.all { Regex("""^bifrost-\d{4}-\d{2}-\d{2}\.json$""").matches(it) })
    }

    @Test fun `never deletes today's file even when newer-dated files exist`() {
        val dir = FakeDir()
        for (i in 1..8) dir.files[name(addDays(today, i))] = "{}".toByteArray()
        assertEquals(BackupRun.Written, run(dir))
        assertTrue(name(today) in dir.files)
        assertEquals(7, dir.files.size)
    }

    @Test fun `off when autoBackup false is skipped`() {
        val dir = FakeDir()
        val s = seedAt(now)
        assertEquals(BackupRun.Skipped, run(dir, s.copy(settings = s.settings.copy(autoBackup = false))))
        assertEquals(emptyList(), dir.writes)
        assertEquals(BackupRun.Written, run(dir, s))
    }

    @Test fun `write throws gives Failed and deletes nothing`() {
        val dir = FakeDir().apply { failWrite = true }
        for (i in 1..9) dir.files[name(addDays(today, -i))] = "{}".toByteArray()
        assertEquals(BackupRun.Failed, run(dir))
        assertEquals(emptyList(), dir.deletes)
    }

    @Test fun `list throws - today's file is still written`() {
        val dir = FakeDir().apply { failList = true }
        assertEquals(BackupRun.Written, run(dir))
        assertTrue(name(today) in dir.files)
    }

    @Test fun `a failed clean-up still counts as written`() {
        val dir = FakeDir().apply { failDelete = true }
        for (i in 1..9) dir.files[name(addDays(today, -i))] = "{}".toByteArray()
        assertEquals(BackupRun.Written, run(dir))
        assertTrue(name(today) in dir.files)
    }

    @Test fun `photos of the live state are read as bytes for the backup`() {
        val photos = Photos(kotlin.io.path.createTempDirectory().toFile())
        photos.put("p1", byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte(), 0xe0.toByte(), 0, 0x10))
        val s = seedAt(now).let { it.copy(identities = it.identities.mapIndexed { i, x -> if (i == 0) x.copy(photoId = "p1") else x }) }
        assertEquals(listOf("p1"), photos.bytesFor(s).keys.toList())
        assertEquals("data:image/jpeg;base64,/9j/4AAQ", dataUrl(photos.bytesFor(s)["p1"]!!))
    }
}
