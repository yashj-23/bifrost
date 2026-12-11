package com.yashj.bifrost.domain

import java.time.Instant

// Identities and their 4 daily ticks (TECH-DESIGN §3.1), port of src/domain/identities.ts.
// checkins[identityId][day] = [Thought, Choice, Behavior, Feeling].

const val HOME_MAX = 4
const val EMPTY_LINE = "Add one in Edit"

private val NO_TICKS: Ticks = listOf(false, false, false, false)

fun ticksOf(s: AppState, identityId: Id, day: DayKey): Ticks = s.checkins[identityId]?.get(day) ?: NO_TICKS

private fun setTicks(s: AppState, identityId: Id, day: DayKey, t: Ticks) =
    s.copy(checkins = s.checkins + (identityId to ((s.checkins[identityId] ?: emptyMap()) + (day to t))))

/** k: 0 Thought, 1 Choice, 2 Behavior, 3 Feeling. */
fun toggleTick(s: AppState, identityId: Id, k: Int, today: DayKey): AppState =
    setTicks(s, identityId, today, ticksOf(s, identityId, today).mapIndexed { i, on -> if (i == k) !on else on })

/** All 4 ticks for today (the Streaks "Check in"). */
fun fillTicks(s: AppState, identityId: Id, today: DayKey): AppState = setTicks(s, identityId, today, listOf(true, true, true, true))

/** No ticks for today (undoing the Streaks "Check in" the same day). */
fun clearTicks(s: AppState, identityId: Id, today: DayKey): AppState = setTicks(s, identityId, today, NO_TICKS)

private fun firstLine(lines: List<String>) = lines.firstOrNull { it.isNotBlank() }?.trim() ?: EMPTY_LINE

fun tileLines(i: Identity): List<String> = listOf(firstLine(i.lists.thought), firstLine(i.lists.choice), firstLine(i.lists.behavior), firstLine(i.lists.feel))

private fun cleanLines(lines: List<String>) = lines.mapNotNull { cleanText(it, LIMITS.LINE) }

data class NewIdentity(val name: String, val iam: String, val areaId: Id, val color: String?)

fun createIdentity(s: AppState, input: NewIdentity, now: Instant): AppState {
    val name = cleanText(input.name, LIMITS.NAME) ?: return s
    val order = (s.identities.maxOfOrNull { it.order } ?: -1.0) + 1
    val i = Identity(
        newId(), name, input.areaId, input.color ?: nextColor(s), cleanText(input.iam, LIMITS.IAM) ?: "",
        Lists(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()), null, false, order, false, iso(now),
    )
    return s.copy(identities = s.identities + i)
}

private fun mapIdentity(s: AppState, id: Id, f: (Identity) -> Identity) = s.copy(identities = s.identities.map { if (it.id == id) f(it) else it })

data class IdentityPatch(val name: String? = null, val iam: String? = null, val color: String? = null, val areaId: Id? = null, val lists: Lists? = null)

fun editIdentity(s: AppState, id: Id, patch: IdentityPatch): AppState {
    val name = patch.name?.let { cleanText(it, LIMITS.NAME) }
    val lists = patch.lists?.let { Lists(cleanLines(it.thought), cleanLines(it.choice), cleanLines(it.behavior), cleanLines(it.feel), cleanLines(it.drop)) }
    return mapIdentity(s, id) { i ->
        i.copy(
            name = name ?: i.name,
            iam = patch.iam?.let { cleanText(it, LIMITS.IAM) ?: "" } ?: i.iam,
            color = patch.color ?: i.color,
            areaId = patch.areaId ?: i.areaId,
            lists = lists ?: i.lists,
        )
    }
}

/** N8: stores the identity's note as typed (line breaks kept), cut to LIMITS.NOTE; a blank note is "". */
fun setNote(s: AppState, id: Id, text: String): AppState {
    if (s.identities.none { it.id == id }) return s
    val t = if (text.isBlank()) "" else clampText(text, LIMITS.NOTE).text
    return mapIdentity(s, id) { it.copy(note = t) }
}

fun setPhoto(s: AppState, id: Id, photoId: Id?): AppState = mapIdentity(s, id) { it.copy(photoId = photoId) }

/** Home shows at most 4 identities: turning on a fifth is blocked (second = true) and the state is unchanged. */
fun setOnHome(s: AppState, id: Id, on: Boolean): Pair<AppState, Boolean> {
    val i = s.identities.find { it.id == id }
    if (i == null || i.onHome == on) return s to false
    if (on && s.identities.count { it.onHome && !it.archived } >= HOME_MAX) return s to true
    return mapIdentity(s, id) { it.copy(onHome = on) } to false
}

/** Hides the identity; its check-ins (and so its streak history) stay stored. */
fun archiveIdentity(s: AppState, id: Id): AppState = mapIdentity(s, id) { it.copy(archived = true, onHome = false) }

data class IdentityGroup(val area: Area?, val identities: List<Identity>)

/** Live identities by live area, in area order; those whose area is archived or missing go last, under "Other" (area null). */
fun identitiesByArea(s: AppState): List<IdentityGroup> {
    val live = s.identities.filter { !it.archived }.sortedBy { it.order }
    val areas = s.areas.filter { !it.archived }
    val known = areas.map { it.id }.toSet()
    return (areas.map { a -> IdentityGroup(a, live.filter { it.areaId == a.id }) } + IdentityGroup(null, live.filter { it.areaId !in known }))
        .filter { it.identities.isNotEmpty() }
}
