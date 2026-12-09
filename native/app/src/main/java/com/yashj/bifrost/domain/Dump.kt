package com.yashj.bifrost.domain

import java.time.Instant

// The brain dump (APP-GUIDE §5d), port of src/domain/dump.ts: get thoughts out fast, sort them later.

val DUMP_COLORS: Map<DumpType, String> = mapOf(
    DumpType.Task to "#3B82F6",
    DumpType.Idea to "#FACC15",
    DumpType.Worry to "#F472B6",
    DumpType.Note to "#A78BFA",
    DumpType.Question to "#34D399",
)

sealed interface SortTarget {
    data class Area(val areaId: Id) : SortTarget
    data object Notes : SortTarget
    data object Bin : SortTarget
    data object Keep : SortTarget
}

/** Newest first. */
fun addDump(s: AppState, text: String, type: DumpType, now: Instant): AppState {
    val t = cleanText(text, LIMITS.LINE) ?: return s
    return s.copy(dump = listOf(DumpItem(newId(), t, type, iso(now))) + s.dump)
}

private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")

/** Lower-case words of letters and digits, in any script. */
private fun words(text: String) = text.lowercase().split(NON_WORD).filter { it.isNotEmpty() }

/** The first area (in the order given) with a keyword that appears in `text` as whole words. */
fun suggestArea(text: String, areas: List<Area>): Area? {
    val hay = " ${words(text).joinToString(" ")} "
    return areas.firstOrNull { a -> a.keywords.any { k -> words(k).let { w -> w.isNotEmpty() && " ${w.joinToString(" ")} " in hay } } }
}

fun sortItem(s: AppState, itemId: Id, target: SortTarget, today: DayKey): AppState {
    val item = s.dump.find { it.id == itemId } ?: return s
    if (target == SortTarget.Keep) return s
    val rest = s.copy(dump = s.dump.filter { it.id != itemId })
    return when (target) {
        SortTarget.Bin, SortTarget.Keep -> rest
        is SortTarget.Area -> addStep(rest, target.areaId, item.text, today, top = false)
        SortTarget.Notes -> {
            val notes = s.folders.find { it.kind == FolderKind.Notes } ?: return s
            val order = (s.cards.filter { it.folderId == notes.id }.maxOfOrNull { it.order } ?: -1.0) + 1
            val card = Card(newId(), notes.id, clampText(item.text, LIMITS.CARD).text, null, PinAreas.Some(emptyList()), null, null, order, item.createdAt)
            rest.copy(cards = rest.cards + card)
        }
    }
}
