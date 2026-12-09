package com.yashj.bifrost.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

// Port of src/domain/migrations.test.ts, plus the web backups (schema v1) round-tripping after migrate.
class MigrationsTest {
    private fun obj(vararg p: Pair<String, JsonElement>) = JsonObject(mapOf(*p))

    @Test fun `v1 to v2 every folder gets parentId null and nothing else changes`() {
        val fixture = Fixtures.json("state-v1.json")
        val r = migrate(fixture)
        assertEquals(1, r.from)
        val doc = r.doc.jsonObject
        assertEquals(JsonPrimitive(2), doc["schemaVersion"])
        val want = JsonArray(fixture["folders"]!!.jsonArray.map { JsonObject(it.jsonObject + ("parentId" to JsonNull)) })
        assertEquals(want, doc["folders"])
        assertEquals(fixture, JsonObject(doc + ("schemaVersion" to JsonPrimitive(1)) + ("folders" to fixture["folders"]!!)))
    }

    @Test fun `v2 passes through unchanged`() {
        val fixture = Fixtures.json("state-v2.json")
        val r = migrate(fixture)
        assertEquals(2, r.from)
        assertSame(fixture, r.doc)
    }

    @Test fun `newer schema throws`() {
        val e = assertFailsWith<NewerSchema> { migrate(obj("schemaVersion" to JsonPrimitive(3))) }
        assertEquals(3, e.version)
    }

    @Test fun `missing schemaVersion is treated as 1`() {
        val r = migrate(obj("areas" to JsonArray(emptyList())))
        assertEquals(1, r.from)
        assertEquals(obj("areas" to JsonArray(emptyList()), "schemaVersion" to JsonPrimitive(2)), r.doc)
    }

    @Test fun `every fixture migrates and parses`() {
        for (f in listOf("state-v1.json", "state-v2.json")) {
            AppJson.decodeFromJsonElement(AppState.serializer(), migrate(Fixtures.json(f)).doc)
        }
    }

    @Test fun `runs steps in order`() {
        fun add(v: Int, tag: String): (JsonElement) -> JsonElement = { d ->
            val o = d.jsonObject
            val order = (o["order"] as? JsonArray ?: JsonArray(emptyList())) + JsonPrimitive(tag)
            JsonObject(o + ("schemaVersion" to JsonPrimitive(v)) + ("order" to JsonArray(order)))
        }
        val r = migrate(obj("schemaVersion" to JsonPrimitive(1)), mapOf(1 to add(2, "a"), 2 to add(3, "b")), 3)
        assertEquals(1, r.from)
        assertEquals(Json.parseToJsonElement("""{"schemaVersion":3,"order":["a","b"]}"""), r.doc)
    }

    @Test fun `a gap in the chain throws instead of skipping a step`() {
        val e = assertFailsWith<IllegalStateException> { migrate(obj("schemaVersion" to JsonPrimitive(1)), mapOf(2 to { d -> d }), 3) }
        assertEquals("No migration from schema 1 to 2", e.message)
    }

    @Test fun `is at schema 2`() = assertEquals(2, CURRENT_SCHEMA)

    @Test fun `web v1 backups round-trip after migrate`() {
        for (f in listOf("backup-valid.json", "backup-3year.json")) {
            val migrated = migrate(Fixtures.json(f)["state"]!!).doc
            val again = Json.parseToJsonElement(AppJson.encodeToString(AppState.serializer(), AppJson.decodeFromJsonElement(AppState.serializer(), migrated)))
            assertEquals(Fixtures.normal(migrated), Fixtures.normal(again), f)
        }
    }
}
