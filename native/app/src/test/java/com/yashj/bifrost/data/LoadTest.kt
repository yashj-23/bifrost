package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppJson
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.Fixtures
import com.yashj.bifrost.domain.MIGRATIONS
import com.yashj.bifrost.domain.UTC
import com.yashj.bifrost.domain.at
import com.yashj.bifrost.domain.seedAt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

// Port of src/store/load.test.ts (TECH-DESIGN §4.2): nothing is ever wiped.
class LoadTest {
    @get:Rule val tmp = TemporaryFolder()
    private val now = at(2026, 12, 7, 9)
    private val store by lazy { FileDocStore(tmp.root) }
    private val snaps by lazy { Snapshots(tmp.root.resolve("snapshots")) }
    private fun json(s: AppState) = AppJson.encodeToString(AppState.serializer(), s)
    private fun obj(s: AppState) = AppJson.encodeToJsonElement(AppState.serializer(), s).jsonObject
    private fun run(migrations: Map<Int, (JsonElement) -> JsonElement> = MIGRATIONS) = load(store, snaps, now, UTC, migrations)

    @Test fun `empty store seeds and saves`() {
        val r = assertIs<LoadResult.Seeded>(run())
        assertEquals(4, r.state.areas.size)
        assertEquals(json(r.state), store.read())
    }

    @Test fun `older doc migrates with a pre-migration snapshot`() {
        val v0 = JsonObject(obj(seedAt(now)) - "dump" + ("schemaVersion" to JsonPrimitive(1)))
        store.write(v0.toString())
        // A fake chain: this v1 had no brain dump.
        val r = assertIs<LoadResult.Loaded>(load(store, snaps, now, UTC, mapOf(1 to { d: JsonElement ->
            JsonObject(d.jsonObject + ("schemaVersion" to JsonPrimitive(2)) + ("dump" to JsonArray(emptyList())))
        })))
        assertEquals(emptyList(), r.state.dump)
        assertEquals(json(r.state), store.read())
        assertEquals(listOf(SnapReason.PreMigration), snaps.list().map { it.reason })
        assertEquals(v0.toString(), snaps.read(snaps.list()[0].id))
    }

    @Test fun `migrated-then-broken doc pins the original document, not the migrated one`() {
        val v0 = """{"schemaVersion":1,"areas":"broken"}"""
        store.write(v0)
        load(store, snaps, now, UTC, mapOf(1 to { d: JsonElement -> JsonObject(d.jsonObject + ("schemaVersion" to JsonPrimitive(2))) }))
        val pinned = snaps.list().first { it.reason == SnapReason.RawFailure }
        assertEquals(v0, snaps.read(pinned.id))
    }

    @Test fun `newer doc is untouched`() {
        store.write("""{"schemaVersion":99}""")
        assertEquals(LoadResult.Newer(99), run())
        assertEquals("""{"schemaVersion":99}""", store.read())
        assertEquals(emptyList(), snaps.list())
    }

    @Test fun `broken doc repaired and raw copy pinned`() {
        val s = obj(seedAt(now))
        val raw = JsonObject(s + ("steps" to JsonArray(s["steps"]!!.jsonArray + JsonObject(mapOf("id" to JsonPrimitive("bad"), "text" to JsonPrimitive(42)))))).toString()
        store.write(raw)
        val r = assertIs<LoadResult.Repaired>(run())
        assertEquals(listOf("Removed 1 broken step"), r.fixes)
        assertEquals(seedAt(now).steps.size, r.state.steps.size)
        val list = snaps.list()
        assertEquals(1, list.size)
        assertEquals(SnapReason.RawFailure to true, list[0].reason to list[0].pinned)
        assertEquals(raw, snaps.read(list[0].id))
        // The repaired document is saved, so the next open loads cleanly.
        assertEquals(json(r.state), store.read())
        assertIs<LoadResult.Loaded>(run())
        assertEquals(1, snaps.list().size)
    }

    @Test fun `unreadable doc`() {
        store.write("garbage")
        assertEquals(LoadResult.Broken("garbage"), run())
        val list = snaps.list()
        assertEquals(1, list.size)
        assertEquals(true, list[0].pinned)
        assertEquals("garbage", snaps.read(list[0].id))
        assertEquals("garbage", store.read())
        // Opening again does not pile up identical pinned copies.
        assertIs<LoadResult.Broken>(run())
        assertEquals(1, snaps.list().size)
    }

    @Test fun `raw-failure snapshot records the photo ids of the broken document`() {
        val s = obj(seedAt(now))
        val ids = s["identities"]!!.jsonArray.mapIndexed { i, e -> if (i == 0) JsonObject(e.jsonObject + ("photoId" to JsonPrimitive("p1"))) else e }
        store.write(JsonObject(s + ("identities" to JsonArray(ids)) + ("steps" to JsonArray(s["steps"]!!.jsonArray + JsonObject(mapOf("broken" to JsonPrimitive(true))))) ).toString())
        run()
        assertEquals(listOf("p1"), snaps.list()[0].photoIds)
    }

    @Test fun `v1 fixture migrates and loads`() {
        store.write(Fixtures.text("state-v1.json"))
        val r = assertIs<LoadResult.Loaded>(run())
        assertEquals(2, r.state.schemaVersion)
        assertEquals(listOf(SnapReason.PreMigration), snaps.list().map { it.reason })
    }

    @Test fun `3-year fixture loads under 300 ms and saves under 50 ms`() {
        store.write(Fixtures.json("backup-3year.json")["state"].toString())
        val first = assertIs<LoadResult.Loaded>(run()) // migrates v1 → v2 and warms up the JVM
        repeat(3) { run(); store.write(json(first.state)) }
        val loadMs = measureTimeMillis { assertIs<LoadResult.Loaded>(run()) }
        val saveMs = measureTimeMillis { store.write(json(first.state)) }
        println("3-year: load $loadMs ms, save $saveMs ms")
        assertTrue(loadMs < 300, "load took $loadMs ms")
        assertTrue(saveMs < 50, "save took $saveMs ms")
    }
}
