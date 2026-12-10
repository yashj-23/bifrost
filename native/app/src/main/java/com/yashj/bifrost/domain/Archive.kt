package com.yashj.bifrost.domain

import java.time.Instant
import java.time.ZoneId

// The Archived list in Settings (Yash, N3 feedback 5): what was archived, and putting it back.

enum class ArchivedKind { Area, Identity, Routine }

data class ArchivedItem(val kind: ArchivedKind, val id: Id, val name: String)

/** Archived areas, then identities, then routines, each in its own order. */
fun archivedItems(s: AppState): List<ArchivedItem> =
    s.areas.filter { it.archived }.map { ArchivedItem(ArchivedKind.Area, it.id, it.name) } +
        s.identities.filter { it.archived }.sortedBy { it.order }.map { ArchivedItem(ArchivedKind.Identity, it.id, it.name) } +
        s.routines.filter { it.archived }.sortedBy { it.order }.map { ArchivedItem(ArchivedKind.Routine, it.id, it.name) }

/**
 * Brings an archived item back. An area comes back unranked (its old priority isn't restored); an identity whose
 * area is archived brings its area back too, so it has somewhere to show. It stays off Home.
 */
fun restoreArchived(s: AppState, kind: ArchivedKind, id: Id): AppState = when (kind) {
    ArchivedKind.Area -> s.copy(areas = s.areas.map { if (it.id == id) it.copy(archived = false) else it })
    ArchivedKind.Identity -> {
        val areaId = s.identities.firstOrNull { it.id == id }?.areaId
        s.copy(
            identities = s.identities.map { if (it.id == id) it.copy(archived = false) else it },
            areas = s.areas.map { if (it.id == areaId) it.copy(archived = false) else it },
        )
    }
    ArchivedKind.Routine -> s.copy(routines = s.routines.map { if (it.id == id) it.copy(archived = false) else it })
}

/** "today", "yesterday", "3 days ago" or "never", by the app's day (web Settings lastBackup). */
fun lastBackupLabel(iso: String?, today: DayKey, dayStartHour: Int, zone: ZoneId): String {
    if (iso == null) return "never"
    val n = daysBetween(dayKey(Instant.parse(iso), zone, dayStartHour), today)
    return when {
        n <= 0 -> "today"
        n == 1 -> "yesterday"
        else -> "$n days ago"
    }
}
