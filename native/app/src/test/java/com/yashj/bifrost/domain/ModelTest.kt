package com.yashj.bifrost.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// Port of src/domain/schema.test.ts (the model half; the clampText cases are in LimitsTest), plus the
// native-only round-trip cases: a web backup must come back field for field.
class ModelTest {
    private fun encode(s: AppState) = AppJson.encodeToString(AppState.serializer(), s)
    private fun decode(t: String) = AppJson.decodeFromString(AppState.serializer(), t)

    @Test fun `parses a minimal valid state`() {
        assertEquals(minimalState(), decode(encode(minimalState())))
    }

    @Test fun `structural model ignores text length`() {
        val s = minimalState().copy(steps = listOf(Step("s1", "a1", "x".repeat(500), 0.0, null)))
        assertEquals(500, decode(encode(s)).steps[0].text.length)
    }

    @Test fun `unknown keys are ignored`() {
        val withExtra = JsonObject(Json.parseToJsonElement(encode(minimalState())).jsonObject + ("hacker" to JsonPrimitive(1)))
        assertEquals(minimalState(), decode(withExtra.toString()))
        assertTrue("hacker" !in encode(decode(withExtra.toString())))
    }

    @Test fun `rejects wrong types`() {
        val bad = JsonObject(Json.parseToJsonElement(encode(minimalState())).jsonObject + ("steps" to JsonPrimitive("x")))
        assertFailsWith<Exception> { decode(bad.toString()) }
    }

    @Test fun `DEFAULT_SETTINGS`() {
        with(DEFAULT_SETTINGS) {
            assertEquals(4, dayStartHour); assertEquals(1, streakMinTicks); assertEquals(3, dailyCount)
            assertEquals(12, ritualUntilHour); assertEquals(Reminders("08:00", "21:30"), reminders)
            assertEquals(true, autoBackup); assertEquals(true, sound); assertEquals(true, vibration)
            assertEquals(0.9, volume); assertEquals(TodoTab.Areas, todoTab); assertEquals(StreakMode.Flowers, streakMode)
        }
    }

    // The web backup fixtures are schema v1: they round-trip after migrate() in MigrationsTest (Task 4).
    @Test fun `web v2 state round-trips byte-equivalent JSON`() {
        val original = Fixtures.json("state-v2.json")
        val again = Json.parseToJsonElement(encode(decode(original.toString())))
        assertEquals(Fixtures.normal(original), Fixtures.normal(again))
    }

    @Test fun `optional step fields are left out when empty`() {
        val json = encode(minimalState().copy(steps = listOf(Step("s1", "a1", "x", 0.0, null))))
        assertTrue("origin" !in json && "activeFrom" !in json, json)
        val tagged = Step("s2", "a1", "y", 1.0, null, origin = StepOrigin.LeftNote, activeFrom = "2026-12-08")
        val back = decode(encode(minimalState().copy(steps = listOf(tagged)))).steps[0]
        assertEquals(tagged, back)
        assertTrue("\"leftNote\"" in encode(minimalState().copy(steps = listOf(tagged))))
    }

    @Test fun `pinAreaIds all and list both round-trip`() {
        fun card(p: PinAreas) = Card("c1", "f1", "t", null, p, null, null, 0.0, "2026-12-07T08:00:00.000Z")
        for (p in listOf(PinAreas.All, PinAreas.Some(listOf("a1", "a2")), PinAreas.Some(emptyList()))) {
            val s = minimalState().copy(cards = listOf(card(p)))
            assertEquals(p, decode(encode(s)).cards[0].pinAreaIds)
        }
        assertTrue("\"pinAreaIds\":\"all\"" in encode(minimalState().copy(cards = listOf(card(PinAreas.All)))))
    }

    @Test fun `CURRENT_SCHEMA is 2`() = assertEquals(2, CURRENT_SCHEMA)
}
