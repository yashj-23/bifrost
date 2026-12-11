package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppJson
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.Fixtures
import com.yashj.bifrost.domain.at
import com.yashj.bifrost.domain.iso
import com.yashj.bifrost.domain.seedAt
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Base64
import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Port of src/domain/backup.test.ts (TECH-DESIGN §4.6).
class BackupTest {
    private val now = at(2026, 12, 7, 9)
    private val mb = 1024 * 1024
    private fun read(text: String) = readBackup(text, text.length.toLong(), now)
    private fun ok(text: String) = assertIs<ReadResult.Ok>(read(text))
    private fun withPhotos(vararg ids: String?): AppState = seedAt(now).let { s ->
        s.copy(identities = s.identities.mapIndexed { i, x -> if (i < ids.size) x.copy(photoId = ids[i]) else x })
    }
    private fun jpeg(size: Int) = ByteArray(size).also { it[0] = 0xff.toByte(); it[1] = 0xd8.toByte(); it[2] = 0xff.toByte() }

    @Test fun `round trip`() {
        val seed = seedAt(now)
        val text = buildBackup(seed, emptyMap(), now, "0.1.1")
        val file = AppJson.parseToJsonElement(text).jsonObject
        assertEquals("bifrost", file["app"]!!.jsonPrimitive.content)
        assertEquals(2, file["schemaVersion"]!!.jsonPrimitive.content.toInt())
        assertEquals(iso(now), file["exportedAt"]!!.jsonPrimitive.content)
        assertEquals("0.1.1", file["appVersion"]!!.jsonPrimitive.content)
        assertEquals(JsonObject(emptyMap()), file["photos"])
        val r = ok(text)
        assertEquals(seed, r.state)
        assertEquals(emptyList(), r.fixes)
        assertEquals(Preview(4, 5, 0, null), r.preview)
    }

    @Test fun `reads the valid fixture with its photo`() {
        val r = ok(Fixtures.text("backup-valid.json"))
        assertEquals(emptyList(), r.fixes)
        assertEquals(listOf("photo00001"), r.photos.keys.toList())
        assertEquals("photo00001", r.state.identities[0].photoId)
    }

    @Test fun `web backup restores with photos - the same bytes`() {
        val url = Fixtures.json("backup-valid.json")["photos"]!!.jsonObject["photo00001"]!!.jsonPrimitive.content
        val bytes = Base64.getDecoder().decode(url.substringAfter("base64,"))
        assertContentEquals(bytes, ok(Fixtures.text("backup-valid.json")).photos["photo00001"])
        // and a backup built from those bytes says png again
        val again = buildBackup(withPhotos("photo00001"), mapOf("photo00001" to bytes), now, "0.8.0")
        assertTrue(again.contains("data:image/png;base64,"))
    }

    @Test fun `rejects too big`() = assertEquals(ReadResult.Err(ReadError.TooBig), readBackup("{}", 31L * mb, now))

    @Test fun `rejects not-json`() = assertEquals(ReadResult.Err(ReadError.NotJson), read("""{"app": "bifrost", """))

    @Test fun `rejects not-bifrost`() = assertEquals(ReadResult.Err(ReadError.NotBifrost), read(Fixtures.text("backup-not-bifrost.json")))

    @Test fun `rejects newer`() = assertEquals(ReadResult.Err(ReadError.Newer), read(Fixtures.text("backup-newer.json")))

    @Test fun `rejects a bifrost file whose state cannot be repaired as invalid`() =
        assertEquals(ReadResult.Err(ReadError.Invalid), read("""{"app":"bifrost","schemaVersion":1,"exportedAt":"","appVersion":"","state":"garbage","photos":{}}"""))

    @Test fun `drops a bad photo with a note`() {
        val r = ok(Fixtures.text("backup-bad-photo.json"))
        assertTrue("Dropped 1 broken photo" in r.fixes)
        assertEquals(listOf("photo00001"), r.photos.keys.toList())
        assertEquals("photo00001", r.state.identities[0].photoId)
        assertNull(r.state.identities[1].photoId)
    }

    @Test fun `drops a photo over 2 MB or that is not base64`() {
        val big = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(jpeg(2 * mb + 1))
        val text = buildBackup(withPhotos("big", "junk"), emptyMap(), now, "0.1.1").let { t ->
            val doc = AppJson.parseToJsonElement(t).jsonObject
            JsonObject(doc + ("photos" to JsonObject(mapOf("big" to JsonPrimitive(big), "junk" to JsonPrimitive("data:image/png;base64,%%%not base64%%%"))))).toString()
        }
        val r = ok(text)
        assertTrue("Dropped 2 broken photos" in r.fixes)
        assertEquals(emptyMap(), r.photos)
        assertNull(r.state.identities[0].photoId)
        assertNull(r.state.identities[1].photoId)
    }

    @Test fun `keeps a JPEG of exactly 2 MB`() {
        val r = ok(buildBackup(withPhotos("edge"), mapOf("edge" to jpeg(2 * mb)), now, "0.1.1"))
        assertFalse(r.fixes.any { it.startsWith("Dropped") })
        assertEquals(2 * mb, r.photos["edge"]?.size)
        assertEquals("edge", r.state.identities[0].photoId)
    }

    @Test fun `a photo id with no photo in the file is removed with a note`() {
        val r = ok(buildBackup(withPhotos("gone"), emptyMap(), now, "0.1.1"))
        assertTrue("Removed 1 missing photo" in r.fixes)
        assertNull(r.state.identities[0].photoId)
    }

    @Test fun `strips unknown keys and cuts long text with notes`() {
        val doc = AppJson.parseToJsonElement(buildBackup(seedAt(now), emptyMap(), now, "0.1.1")).jsonObject
        val st = doc["state"]!!.jsonObject
        fun JsonObject.with(k: String, v: kotlinx.serialization.json.JsonElement) = JsonObject(this + (k to v))
        fun listWith(key: String, f: (JsonObject) -> JsonObject) =
            kotlinx.serialization.json.JsonArray(st[key]!!.jsonArray.mapIndexed { i, e -> if (i == 0) f(e.jsonObject) else e })
        val state = st.with("evil", JsonPrimitive("<script>"))
            .with("areas", listWith("areas") { it.with("extra", JsonPrimitive(1)) })
            .with("steps", listWith("steps") { it.with("text", JsonPrimitive("a".repeat(150))) })
            .with("identities", listWith("identities") { it.with("iam", JsonPrimitive("b".repeat(200))) })
        val r = ok(doc.with("state", state).toString())
        assertEquals("a".repeat(100), r.state.steps[0].text)
        assertEquals("b".repeat(120), r.state.identities[0].iam)
        assertTrue("Shortened 2 long lines" in r.fixes)
        assertFalse(encodeState(r.state).contains("evil") || encodeState(r.state).contains("extra"))
    }

    @Test fun `imports the 3-year fixture`() {
        val text = Fixtures.text("backup-3year.json")
        read(text) // warm up the JVM
        lateinit var r: ReadResult.Ok
        val ms = measureTimeMillis { r = ok(text) }
        assertEquals(Preview(4, 20, 21900, "2023-12-08"), r.preview)
        assertEquals(10, r.photos.size)
        assertEquals(emptyList(), r.fixes)
        assertTrue(ms < 2000, "took $ms ms")
    }

    @Test fun `a web v0_7_3 backup restores exactly, photos included`() {
        // Final review (Review Focus 2): made by the web app's own buildBackup (schema 2, nested folder, a card pinned
        // to all areas, ticks, a photo), and read back by the web with no notes.
        val text = Fixtures.text("backup-web-v2.json")
        val web = Fixtures.json("backup-web-v2.json")
        val r = ok(text)
        assertEquals(emptyList(), r.fixes)
        // Equal field for field; a number compares by value (the web writes order 1, Kotlin's Double writes 1.0).
        assertEquals(byValue(web["state"]!!), byValue(AppJson.encodeToJsonElement(AppState.serializer(), r.state)))
        val url = web["photos"]!!.jsonObject["photo-1"]!!.jsonPrimitive.content
        assertContentEquals(Base64.getDecoder().decode(url.substringAfter(",")), r.photos["photo-1"])
    }

    // N8: a backup made before notes existed has no "note" key; it restores with every note empty.
    @Test fun `a pre-N8 backup restores with empty notes`() {
        val text = Fixtures.text("backup-valid.json")
        assertTrue(AppJson.parseToJsonElement(text).jsonObject["state"]!!.jsonObject["identities"]!!.jsonArray.none { "note" in it.jsonObject })
        val r = ok(text)
        assertTrue(r.state.identities.isNotEmpty())
        assertTrue(r.state.identities.all { it.note == "" })
        assertEquals(emptyList(), r.fixes)
    }

    @Test fun `a note survives a backup round trip`() {
        val s = seedAt(now)
        val noted = com.yashj.bifrost.domain.setNote(s, s.identities[0].id, "Line one\nLine two")
        val r = ok(buildBackup(noted, emptyMap(), now, "0.1.1"))
        assertEquals("Line one\nLine two", r.state.identities[0].note)
        assertEquals(noted, r.state)
    }

    private fun byValue(e: kotlinx.serialization.json.JsonElement): Any? = when (e) {
        is JsonObject -> e.mapValues { byValue(it.value) }
        is kotlinx.serialization.json.JsonArray -> e.map(::byValue)
        is JsonPrimitive -> if (e.isString) e.content else e.content.toDoubleOrNull() ?: e.content
        else -> null
    }
}

class NewerBackupTest {
    // The newer-version screen's Export backup: the stored document untouched, under its own schema version.
    @Test fun `newer backup keeps the document as it is`() {
        val raw = """{"schemaVersion":9,"areas":[],"future":{"x":1}}"""
        val out = kotlinx.serialization.json.Json.parseToJsonElement(buildNewerBackup(raw, 9, java.time.Instant.parse("2026-12-10T09:00:00Z"), "0.8.0-next")) as kotlinx.serialization.json.JsonObject
        kotlin.test.assertEquals("\"bifrost\"", out["app"].toString())
        kotlin.test.assertEquals("9", out["schemaVersion"].toString())
        kotlin.test.assertEquals(kotlinx.serialization.json.Json.parseToJsonElement(raw), out["state"])
    }

}
