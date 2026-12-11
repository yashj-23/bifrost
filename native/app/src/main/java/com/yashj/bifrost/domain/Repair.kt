package com.yashj.bifrost.domain

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.time.Instant

// Load-time repair (TECH-DESIGN §4.2), port of src/domain/repair.ts: fix one field at a time and keep everything
// else. Each fix adds one plain-English line for the "We fixed {n} small problem(s)" notice.
//
// The web checked shapes with zod. Here an entry is "good" when it decodes into its Kotlin class AND passes the
// range checks zod also made (routine days 0–6, 4 ticks a day, the settings' ranges): see isStructurallyValid.

data class Repaired(val state: AppState, val fixes: List<String>)

private fun validRoutine(r: Routine) = r.days.all { it in 0..6 }
private fun validTicks(t: Ticks) = t.size == 4
private fun validSettings(s: Settings) = s.volume in 0.0..1.0 && s.dayStartHour in 0..23 && s.streakMinTicks in 1..4 &&
    s.dailyCount >= 0 && s.ritualUntilHour in 0..24

/** The checks zod made beyond types. A decoded state that fails them goes through repair. */
fun isStructurallyValid(s: AppState): Boolean = s.schemaVersion == CURRENT_SCHEMA && s.routines.all(::validRoutine) &&
    s.checkins.values.all { days -> days.values.all(::validTicks) } && validSettings(s.settings)

/** The whole document decoded and structurally valid, or null (then load repairs it). */
fun decodeValid(doc: JsonElement): AppState? =
    runCatching { AppJson.decodeFromJsonElement(AppState.serializer(), doc) }.getOrNull()?.takeIf(::isStructurallyValid)

private fun <T> decodeOrNull(ser: KSerializer<T>, e: JsonElement): T? = runCatching { AppJson.decodeFromJsonElement(ser, e) }.getOrNull()

private fun count(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"

private val KNOWN_KEYS = AppState.serializer().descriptor.let { d -> (0 until d.elementsCount).map(d::getElementName) }

fun repairDoc(raw: JsonElement, now: Instant): Repaired? {
    // 1. Not an object, or an object that has none of our fields: nothing to repair.
    if (raw !is JsonObject || KNOWN_KEYS.none { it in raw }) return null
    val fixes = mutableListOf<String>()
    fun missingOrBroken(key: String, label: String) = fixes.add(if (raw[key] == null) "Restored missing $label" else "Replaced broken $label")

    // 2 + 3. Arrays: drop broken entries; a missing or invalid array becomes [].
    fun <T> array(key: String, ser: KSerializer<T>, one: String, many: String, ok: (T) -> Boolean = { true }): List<T> {
        val value = raw[key] as? JsonArray ?: run { missingOrBroken(key, many); return emptyList() }
        val kept = value.mapNotNull { e -> decodeOrNull(ser, e)?.takeIf(ok) }
        if (kept.size < value.size) fixes += "Removed ${count(value.size - kept.size, "broken $one", "broken $many")}"
        return kept
    }
    val areas = array("areas", Area.serializer(), "area", "areas")
    val steps = array("steps", Step.serializer(), "step", "steps")
    val routines = array("routines", Routine.serializer(), "routine", "routines", ::validRoutine)
    val identities = array("identities", Identity.serializer(), "identity", "identities")
    val priorities = array("priorities", Priority.serializer(), "priority", "priorities")
    val folders = array("folders", Folder.serializer(), "folder", "folders")
    val cards = array("cards", Card.serializer(), "card", "cards")
    val dump = array("dump", DumpItem.serializer(), "dump item", "dump items")
    val dailyPlan = array("dailyPlan", PlanDay.serializer(), "daily plan", "daily plans")

    // 2 + 3. Records: drop broken entries one level deep, so one bad day never drops a whole history.
    fun <T> record(key: String, label: String, one: String, many: String, entry: (JsonElement) -> Pair<T, Int>?): Map<Id, T> {
        val value = raw[key] as? JsonObject ?: run { missingOrBroken(key, label); return emptyMap() }
        var dropped = 0
        val kept = buildMap {
            for ((k, v) in value) {
                val r = entry(v)
                if (r == null) dropped++ else { put(k, r.first); dropped += r.second }
            }
        }
        if (dropped > 0) fixes += "Removed ${count(dropped, "broken $one", "broken $many")}"
        return kept
    }
    val routineLog = record("routineLog", "routine log", "routine log entry", "routine log entries") { v ->
        (v as? JsonArray)?.let { arr ->
            val days = arr.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
            days to (arr.size - days.size)
        }
    }
    val tickSer = ListSerializer(Boolean.serializer())
    val checkins = record("checkins", "check-ins", "check-in", "check-ins") { v ->
        (v as? JsonObject)?.let { o ->
            val days = o.mapNotNull { (d, t) -> decodeOrNull(tickSer, t)?.takeIf(::validTicks)?.let { d to it } }.toMap()
            days to (o.size - days.size)
        }
    }
    val pinSeen = record("pinSeen", "pin history", "pin record", "pin records") { v ->
        (v as? JsonPrimitive)?.takeIf { it.isString }?.let { it.content to 0 }
    }

    // 3. Scalars.
    if ((raw["schemaVersion"] as? JsonPrimitive)?.content != CURRENT_SCHEMA.toString()) missingOrBroken("schemaVersion", "data version")
    val createdAt = (raw["createdAt"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        ?: iso(now).also { missingOrBroken("createdAt", "start date") }

    // 3. Objects merged key by key: a bad value resets only its own key.
    val settings = mergeByKey(raw, "settings", Settings.serializer(), DEFAULT_SETTINGS, "setting", "settings", fixes, ::validSettings)
    val ritual = mergeByKey(raw, "ritual", Ritual.serializer(), Ritual(null, null, emptyList()), "morning ritual field", "morning ritual fields", fixes) { true }

    // 4 + 5. Long text, references to missing ids, more than 4 on Home.
    val state = tidy(
        AppState(CURRENT_SCHEMA, createdAt, areas, steps, routines, routineLog, identities, checkins, priorities, folders, cards, dump, dailyPlan, pinSeen, ritual, settings),
        fixes,
    )
    // 6. The result must pass the structural checks.
    return if (isStructurallyValid(state)) Repaired(state, fixes) else null
}

/**
 * Repair steps 4 and 5 on a decoded state: text over the limit cut, references to missing ids dropped, at most 4
 * identities on Home. Each change is added to `fixes`. A backup that needs none comes back as it was.
 */
fun tidy(s: AppState, fixes: MutableList<String>): AppState {
    // 4. Text over the limit is cut by characters as the user sees them.
    var shortened = 0
    fun clamp(s: String, max: Int) = clampText(s, max).also { if (it.cut) shortened++ }.text
    fun List<String>.clamp(max: Int) = map { clamp(it, max) }
    val areasCut = s.areas.map { it.copy(name = clamp(it.name, LIMITS.NAME)) }
    val steps = s.steps.map { it.copy(text = clamp(it.text, LIMITS.LINE)) }
    val routines = s.routines.map { it.copy(name = clamp(it.name, LIMITS.LINE)) }
    var identities = s.identities.map {
        val l = it.lists
        it.copy(
            name = clamp(it.name, LIMITS.NAME), iam = clamp(it.iam, LIMITS.IAM), note = clamp(it.note, LIMITS.NOTE),
            lists = Lists(l.thought.clamp(LIMITS.LINE), l.choice.clamp(LIMITS.LINE), l.behavior.clamp(LIMITS.LINE), l.feel.clamp(LIMITS.LINE), l.drop.clamp(LIMITS.LINE)),
        )
    }
    val folders = s.folders.map { it.copy(name = clamp(it.name, LIMITS.NAME)) }
    var cards = s.cards.map { it.copy(text = clamp(it.text, LIMITS.CARD)) }
    val dump = s.dump.map { it.copy(text = clamp(it.text, LIMITS.LINE)) }
    val priorities = s.priorities.map { it.copy(line = clamp(it.line, LIMITS.LINE)) }
    if (shortened > 0) fixes += "Shortened ${count(shortened, "long line", "long lines")}"

    // 5. References to missing ids. Identity areaId is kept on purpose: the "Other" group shows it.
    val areaIds = areasCut.map { it.id }.toSet()
    val identityIds = identities.map { it.id }.toSet()
    val keptPriorities = priorities.filter { it.areaId in areaIds }
    if (keptPriorities.size < priorities.size) fixes += "Removed ${count(priorities.size - keptPriorities.size, "priority", "priorities")} for a missing area"
    var lostPins = 0
    var unlinked = 0
    cards = cards.map { c ->
        var card = c
        val pins = card.pinAreaIds
        if (pins is PinAreas.Some) {
            val kept = pins.ids.filter { it in areaIds }
            lostPins += pins.ids.size - kept.size
            if (kept.size != pins.ids.size) card = card.copy(pinAreaIds = PinAreas.Some(kept))
        }
        if (card.identityId != null && card.identityId !in identityIds) { unlinked++; card = card.copy(identityId = null) }
        card
    }
    if (lostPins > 0) fixes += "Removed ${count(lostPins, "pin", "pins")} to a missing area"
    if (unlinked > 0) fixes += "Unlinked ${count(unlinked, "card", "cards")} from a missing identity"

    // onHome > 4: keep the first 4 in the order the user sees them (sortedBy is stable: ties keep list order).
    val homeIds = identities.filter { it.onHome }.sortedBy { it.order }.map { it.id }
    if (homeIds.size > 4) {
        val keep = homeIds.take(4).toSet()
        identities = identities.map { if (it.onHome && it.id !in keep) it.copy(onHome = false) else it }
        fixes += "Took ${count(homeIds.size - 4, "identity", "identities")} off Home (max 4)"
    }

    return s.copy(
        areas = areasCut, steps = steps, routines = routines, identities = identities, priorities = keptPriorities,
        folders = folders, cards = cards, dump = dump,
    )
}

private fun <T> mergeByKey(
    raw: JsonObject, key: String, ser: KSerializer<T>, defaults: T, one: String, many: String,
    fixes: MutableList<String>, ok: (T) -> Boolean,
): T {
    val value = raw[key] as? JsonObject ?: run {
        fixes += if (raw[key] == null) "Restored missing $many" else "Replaced broken $many"
        return defaults
    }
    val base = AppJson.encodeToJsonElement(ser, defaults).jsonObject
    var out = base
    var reset = 0
    for (k in base.keys) {
        val candidate = value[k]
        val tried = candidate?.let { JsonObject(out + (k to it)) }
        if (tried != null && decodeOrNull(ser, tried)?.let(ok) == true) out = tried else reset++
    }
    if (reset > 0) fixes += "Reset ${count(reset, one, many)} to ${if (reset == 1) "its default" else "their defaults"}"
    return AppJson.decodeFromJsonElement(ser, out)
}
