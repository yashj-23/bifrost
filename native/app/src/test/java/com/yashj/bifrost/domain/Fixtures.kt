package com.yashj.bifrost.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/** Test helpers shared by the domain and data tests. */
object Fixtures {
    fun text(name: String): String =
        requireNotNull(javaClass.classLoader!!.getResource("fixtures/$name")) { "missing fixture $name" }.readText()

    fun json(name: String): JsonObject = Json.parseToJsonElement(text(name)) as JsonObject

    /** JSON with every number turned into a double, so 1 and 1.0 compare equal (JS writes 1, Kotlin writes 1.0). */
    fun normal(e: JsonElement): JsonElement = when (e) {
        is JsonObject -> JsonObject(e.mapValues { normal(it.value) })
        is JsonArray -> JsonArray(e.map { normal(it) })
        is JsonPrimitive -> if (!e.isString && e.doubleOrNull != null) JsonPrimitive(e.doubleOrNull) else e
    }
}

/** The smallest valid state, as in schema.test.ts. */
fun minimalState(): AppState = AppState(
    schemaVersion = 2,
    createdAt = "2026-12-07T08:00:00.000Z",
    areas = listOf(Area("a1", "Study", "#3B82F6", "book", listOf("exam"), false, "2026-12-07T08:00:00.000Z")),
    steps = emptyList(), routines = emptyList(), routineLog = emptyMap(), identities = emptyList(),
    checkins = emptyMap(), priorities = emptyList(), folders = emptyList(), cards = emptyList(), dump = emptyList(),
    dailyPlan = emptyList(), pinSeen = emptyMap(), ritual = Ritual(null, null, emptyList()), settings = DEFAULT_SETTINGS,
)

val UTC: java.time.ZoneId = java.time.ZoneOffset.UTC

/** Local (UTC) time, like JS `new Date(y, m0, d, h)` in the web tests. */
fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0): java.time.Instant =
    java.time.LocalDateTime.of(y, m, d, h, min).atZone(UTC).toInstant()

fun seedAt(now: java.time.Instant): AppState = createSeed(now, UTC)
