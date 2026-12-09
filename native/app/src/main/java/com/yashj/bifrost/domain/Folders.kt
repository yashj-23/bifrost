package com.yashj.bifrost.domain

// Folders inside folders (schema 2), port of src/domain/folders.ts: parentId null = the top of a section.

fun topFolders(s: AppState, section: Section): List<Folder> = s.folders.filter { it.section == section && it.parentId == null }.sortedBy { it.order }

fun childFolders(s: AppState, parentId: Id): List<Folder> = s.folders.filter { it.parentId == parentId }.sortedBy { it.order }

/** The folder and every folder inside it, at any depth. */
fun withDescendants(s: AppState, id: Id): List<Id> {
    val out = mutableListOf(id)
    var i = 0
    while (i < out.size) {
        for (f in s.folders) if (f.parentId == out[i] && f.id !in out) out += f.id
        i++
    }
    return out
}

/** From the top folder down to `id` (empty when it does not exist). */
fun folderPath(s: AppState, id: Id): List<Folder> {
    val path = ArrayDeque<Folder>()
    val seen = mutableSetOf<Id>()
    var f = s.folders.find { it.id == id }
    while (f != null && seen.add(f.id)) {
        path.addFirst(f)
        val parent = f.parentId
        f = parent?.let { p -> s.folders.find { it.id == p } }
    }
    return path.toList()
}

/** A folder's cards, then its sub-folders' cards, depth first (what Play shows, and the Playbook plan's order). */
fun treeCards(s: AppState, id: Id): List<Card> {
    val out = mutableListOf<Card>()
    val seen = mutableSetOf<Id>()
    fun walk(fid: Id) {
        if (!seen.add(fid)) return
        out += s.cards.filter { it.folderId == fid }.sortedBy { it.order }
        for (f in childFolders(s, fid)) walk(f.id)
    }
    walk(id)
    return out
}

/** "2 folders · 3 cards", or just the cards (in `noun`, e.g. notes) when there are no sub-folders. */
fun folderCount(s: AppState, id: Id, noun: Pair<String, String> = "card" to "cards"): String {
    val n = s.cards.count { it.folderId == id }
    val m = s.folders.count { it.parentId == id }
    val cards = "$n ${if (n == 1) noun.first else noun.second}"
    return if (m > 0) "$m ${if (m == 1) "folder" else "folders"} · $cards" else cards
}
