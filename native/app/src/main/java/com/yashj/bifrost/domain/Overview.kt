package com.yashj.bifrost.domain

import java.time.Instant

// Overview, port of src/domain/overview.ts (Yash's 2026-12-08 scope cuts): priorities, cards in any folder, own
// folders. Cards are plain text here: no identity links and no area pins.

private fun text(s: String, max: Int) = clampText(s.trim(), max).text

fun movePriorityUp(s: AppState, areaId: Id): AppState {
    val i = s.priorities.indexOfFirst { it.areaId == areaId }
    if (i <= 0) return s
    val next = s.priorities.toMutableList()
    next[i - 1] = s.priorities[i]; next[i] = s.priorities[i - 1]
    return s.copy(priorities = next)
}

/** Appends the area last. Ignored for an archived or unknown area, or one already ranked. */
fun addPriority(s: AppState, areaId: Id, line: String = ""): AppState {
    val live = s.areas.any { it.id == areaId && !it.archived }
    if (!live || s.priorities.any { it.areaId == areaId }) return s
    return s.copy(priorities = s.priorities + Priority(areaId, text(line, LIMITS.LINE)))
}

fun removePriority(s: AppState, areaId: Id): AppState = s.copy(priorities = s.priorities.filter { it.areaId != areaId })

/** Newest first: the new card's order is one below the folder's lowest. Blank text adds nothing. */
fun addCard(s: AppState, folderId: Id, body: String, now: Instant): AppState {
    val t = text(body, LIMITS.CARD).ifEmpty { return s }
    val order = s.cards.filter { it.folderId == folderId }.minOfOrNull { it.order }?.minus(1) ?: 0.0
    return s.copy(cards = s.cards + Card(newId(), folderId, t, null, PinAreas.Some(emptyList()), null, null, order, iso(now)))
}

/** New text for a card; blank keeps the old text. */
fun editCard(s: AppState, id: Id, body: String): AppState {
    val t = text(body, LIMITS.CARD).ifEmpty { return s }
    return s.copy(cards = s.cards.map { if (it.id == id) it.copy(text = t) else it })
}

fun removeCardWithUndo(s: AppState, id: Id): Undoable = removeWithUndo(s, UndoKey.Cards, id)

private fun Folder.builtIn() = kind != FolderKind.Cards

/** A folder of cards, last among its siblings. Inside `parentId` it takes the parent's section; an unknown parent or a blank name adds nothing. */
fun addFolder(s: AppState, section: Section, name: String, color: String, parentId: Id? = null): AppState {
    val n = text(name, LIMITS.NAME).ifEmpty { return s }
    val parent = parentId?.let { p -> s.folders.find { it.id == p } ?: return s }
    val sec = parent?.section ?: section
    val order = s.folders.filter { it.section == sec && it.parentId == parentId }.maxOfOrNull { it.order }?.plus(1) ?: 0.0
    return s.copy(folders = s.folders + Folder(newId(), sec, n, color, "note", FolderKind.Cards, order, parentId))
}

data class FolderPatch(val name: String? = null, val color: String? = null)

/** Rename or recolour an own folder; Priorities and Notes are left alone. A blank name keeps the old one. */
fun editFolder(s: AppState, id: Id, patch: FolderPatch): AppState {
    val f = s.folders.find { it.id == id }
    if (f == null || f.builtIn()) return s
    val n = patch.name?.let { text(it, LIMITS.NAME) }?.ifEmpty { null } ?: f.name
    return s.copy(folders = s.folders.map { if (it.id == id) it.copy(name = n, color = patch.color ?: it.color) else it })
}

/** Removes an own folder with every folder and card inside it. Undo puts them back into whatever the state is by then. */
fun removeFolderWithUndo(s: AppState, id: Id): Undoable {
    val f = s.folders.find { it.id == id }
    if (f == null || f.builtIn()) return s to { later -> later }
    val ids = withDescendants(s, id).toSet()
    val folders = s.folders.filter { it.id in ids }
    val cards = s.cards.filter { it.folderId in ids }
    val state = s.copy(folders = s.folders.filter { it.id !in ids }, cards = s.cards.filter { it.folderId !in ids })
    return state to { later ->
        if (later.folders.any { it.id == id }) later
        else {
            val haveF = later.folders.map { it.id }.toSet()
            val haveC = later.cards.map { it.id }.toSet()
            later.copy(folders = later.folders + folders.filter { it.id !in haveF }, cards = later.cards + cards.filter { it.id !in haveC })
        }
    }
}

/** The first non-empty line of a card. */
fun mainLine(body: String): String = body.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: ""
