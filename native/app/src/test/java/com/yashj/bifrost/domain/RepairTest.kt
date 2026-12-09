package com.yashj.bifrost.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Port of src/domain/repair.test.ts. A test breaks the seed as raw JSON, then repairs it.
class RepairTest {
    private val now = LocalDateTime.of(2026, 12, 7, 9, 0).atZone(ZoneOffset.UTC).toInstant()
    private val seed = createSeed(now, ZoneOffset.UTC)
    private fun raw(s: AppState = seed): JsonObject = AppJson.encodeToJsonElement(AppState.serializer(), s).jsonObject
    private fun JsonObject.with(k: String, v: JsonElement) = JsonObject(this + (k to v))
    private fun JsonObject.without(k: String) = JsonObject(this - k)
    private fun repair(doc: JsonElement) = repairDoc(doc, now)
    private fun json(a: Any?): JsonElement = when (a) {
        null -> JsonNull; is JsonElement -> a; is String -> JsonPrimitive(a); is Number -> JsonPrimitive(a); is Boolean -> JsonPrimitive(a)
        is List<*> -> JsonArray(a.map { json(it) })
        is Map<*, *> -> JsonObject(a.entries.associate { (k, v) -> k.toString() to json(v) })
        else -> error("json($a)")
    }

    @Test fun `valid doc gives no fixes`() {
        val r = assertNotNull(repair(raw()))
        assertEquals(emptyList(), r.fixes)
        assertEquals(seed, r.state)
    }

    @Test fun `one broken step dropped, the rest kept`() {
        val steps = raw()["steps"]!!.jsonArray
        val broken = JsonObject(steps[1].jsonObject + ("text" to JsonPrimitive(5)))
        val r = assertNotNull(repair(raw().with("steps", JsonArray(listOf(steps[0], broken, steps[2])))))
        assertEquals(listOf(seed.steps[0], seed.steps[2]), r.state.steps)
        assertTrue("Removed 1 broken step" in r.fixes)
    }

    @Test fun `missing settings gives defaults`() {
        val r = assertNotNull(repair(raw().without("settings")))
        assertEquals(DEFAULT_SETTINGS, r.state.settings)
        assertTrue(r.fixes.isNotEmpty())
    }

    @Test fun `partial settings merged`() {
        val r = assertNotNull(repair(raw().with("settings", json(mapOf("sound" to false)))))
        assertEquals(DEFAULT_SETTINGS.copy(sound = false), r.state.settings)
        assertTrue(r.fixes.isNotEmpty())
    }

    @Test fun `invalid setting value resets only that key`() {
        val settings = raw()["settings"]!!.jsonObject.let { JsonObject(it + ("sound" to JsonPrimitive(false)) + ("volume" to JsonPrimitive(7))) }
        val r = assertNotNull(repair(raw().with("settings", settings)))
        assertEquals(DEFAULT_SETTINGS.copy(sound = false), r.state.settings)
        assertTrue("Reset 1 setting to its default" in r.fixes)
    }

    @Test fun `long text shortened`() {
        val s = seed.copy(
            steps = seed.steps.mapIndexed { i, x -> if (i == 0) x.copy(text = "a".repeat(150)) else x },
            cards = seed.cards.mapIndexed { i, x -> if (i == 0) x.copy(text = "👨‍👩‍👧".repeat(300)) else x },
        )
        val r = assertNotNull(repair(raw(s)))
        assertEquals("a".repeat(100), r.state.steps[0].text)
        assertEquals("👨‍👩‍👧".repeat(280), r.state.cards[0].text)
        assertTrue("Shortened 2 long lines" in r.fixes)
    }

    @Test fun `dangling priority removed`() {
        val r = assertNotNull(repair(raw(seed.copy(priorities = seed.priorities + Priority("nope", "Gone area")))))
        assertEquals(seed.priorities, r.state.priorities)
        assertTrue("Removed 1 priority for a missing area" in r.fixes)
    }

    @Test fun `dangling pinAreaIds and identityId cleared, identity areaId kept`() {
        val areaId = seed.areas[0].id
        val s = seed.copy(
            cards = seed.cards.mapIndexed { i, c -> if (i == 0) c.copy(pinAreaIds = PinAreas.Some(listOf(areaId, "gone")), identityId = "missing") else c },
            identities = seed.identities.mapIndexed { i, x -> if (i == 0) x.copy(areaId = "deleted-area") else x },
        )
        val r = assertNotNull(repair(raw(s)))
        assertEquals(PinAreas.Some(listOf(areaId)), r.state.cards[0].pinAreaIds)
        assertNull(r.state.cards[0].identityId)
        assertEquals("deleted-area", r.state.identities[0].areaId)
        assertTrue("Removed 1 pin to a missing area" in r.fixes)
        assertTrue("Unlinked 1 card from a missing identity" in r.fixes)
    }

    @Test fun `more than 4 onHome trimmed to 4`() {
        val s = seed.copy(identities = seed.identities.map { it.copy(onHome = true) })
        val r = assertNotNull(repair(raw(s)))
        val onHome = r.state.identities.filter { it.onHome }
        assertEquals(4, onHome.size)
        assertEquals(s.identities.sortedBy { it.order }.take(4).map { it.id }.sorted(), onHome.map { it.id }.sorted())
        assertTrue("Took 1 identity off Home (max 4)" in r.fixes)
    }

    @Test fun `broken record entries dropped, the rest kept`() {
        val rid = seed.routines[0].id
        val r = assertNotNull(repair(raw().with("routineLog", json(mapOf(rid to listOf("2026-12-06"), "bad" to "x")))))
        assertEquals(mapOf(rid to listOf("2026-12-06")), r.state.routineLog)
        assertTrue("Removed 1 broken routine log entry" in r.fixes)
    }

    @Test fun `one broken check-in day dropped, the other days kept`() {
        val iid = seed.identities[0].id
        val good = (1..28).associate { "2026-11-%02d".format(it) to listOf(true, false, true, false) }
        val days = good + ("2026-11-29" to listOf(true))
        val r = assertNotNull(repair(raw().with("checkins", json(mapOf(iid to days)))))
        assertEquals(mapOf(iid to good), r.state.checkins)
        assertTrue("Removed 1 broken check-in" in r.fixes)
    }

    @Test fun `a check-in entry that is not an object is dropped whole`() {
        val iid = seed.identities[0].id
        val r = assertNotNull(repair(raw().with("checkins", json(mapOf(iid to mapOf("2026-11-01" to listOf(true, true, true, true)), "bad" to "x")))))
        assertEquals(mapOf(iid to mapOf("2026-11-01" to listOf(true, true, true, true))), r.state.checkins)
        assertTrue("Removed 1 broken check-in" in r.fixes)
    }

    @Test fun `one broken routine log day dropped, the rest kept`() {
        val rid = seed.routines[0].id
        val r = assertNotNull(repair(raw().with("routineLog", json(mapOf(rid to listOf("2026-01-01", "2026-01-02", 7))))))
        assertEquals(mapOf(rid to listOf("2026-01-01", "2026-01-02")), r.state.routineLog)
        assertTrue("Removed 1 broken routine log entry" in r.fixes)
    }

    @Test fun `missing top-level array gives empty, with a fix line`() {
        val r = assertNotNull(repair(raw().without("dump")))
        assertEquals(emptyList(), r.state.dump)
        assertTrue("Restored missing dump items" in r.fixes)
    }

    @Test fun `the result is structurally valid`() {
        val r = assertNotNull(repair(raw().with("ritual", JsonPrimitive("broken")).with("schemaVersion", JsonPrimitive("x"))))
        assertTrue(isStructurallyValid(r.state))
        assertEquals(CURRENT_SCHEMA, r.state.schemaVersion)
    }

    @Test fun `garbage returns null`() {
        assertNotNull(repair(raw()))
        assertNull(repair(JsonPrimitive("hello")))
        assertNull(repair(JsonNull))
        assertNull(repair(JsonArray(emptyList())))
        assertNull(repair(JsonPrimitive(42)))
    }

    @Test fun `an object with none of our fields returns null`() {
        assertNotNull(repair(buildJsonObject { put("areas", buildJsonArray { }) }))
        assertNull(repair(JsonObject(emptyMap())))
        assertNull(repair(buildJsonObject { put("foo", 1) }))
    }

    @Test fun `out-of-range values that decode fine are still caught`() {
        // Kotlin types accept these; the web's zod schema did not. Each must count as broken.
        val days = raw()["routines"]!!.jsonArray.mapIndexed { i, e -> if (i == 0) JsonObject(e.jsonObject + ("days" to json(listOf(0, 9)))) else e }
        val r = assertNotNull(repair(raw().with("routines", JsonArray(days))))
        assertEquals(seed.routines.drop(1), r.state.routines)
        assertTrue("Removed 1 broken routine" in r.fixes)
        assertTrue(!isStructurallyValid(seed.copy(settings = seed.settings.copy(streakMinTicks = 5))))
        assertTrue(!isStructurallyValid(seed.copy(checkins = mapOf("i" to mapOf("2026-11-01" to listOf(true))))))
    }
}
