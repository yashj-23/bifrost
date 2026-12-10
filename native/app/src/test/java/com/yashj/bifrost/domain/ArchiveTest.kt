package com.yashj.bifrost.domain

import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The Archived list in Settings (Yash, N3 feedback 5: "how do I reach an archived folder?").
class ArchiveTest {
    private val now = Instant.parse("2026-12-10T08:00:00Z")
    private fun seed() = seedAt(now)

    @Test fun `archived lists areas then identities then routines`() {
        val s0 = seed()
        val a = s0.areas[0]; val i = s0.identities[0]; val r = s0.routines[0]
        val s = archiveRoutine(archiveIdentity(archiveArea(s0, a.id), i.id), r.id)
        assertEquals(
            listOf(ArchivedItem(ArchivedKind.Area, a.id, a.name), ArchivedItem(ArchivedKind.Identity, i.id, i.name), ArchivedItem(ArchivedKind.Routine, r.id, r.name)),
            archivedItems(s),
        )
        assertEquals(emptyList<ArchivedItem>(), archivedItems(s0))
    }

    // Review Focus 5: a restored area comes back unranked (its old priority isn't put back).
    @Test fun `restoreArchivedArea brings it back without its priority`() {
        val s0 = seed()
        val ranked = s0.priorities[0].areaId
        val s = restoreArchived(archiveArea(s0, ranked), ArchivedKind.Area, ranked)
        assertFalse(s.areas.first { it.id == ranked }.archived)
        assertEquals(null, rankOf(s, ranked))
    }

    @Test fun `restoring an identity whose area is archived restores the area too`() {
        val s0 = seed()
        val i = s0.identities[0]
        val s = restoreArchived(archiveIdentity(archiveArea(s0, i.areaId), i.id), ArchivedKind.Identity, i.id)
        assertFalse(s.identities.first { it.id == i.id }.archived)
        assertFalse(s.areas.first { it.id == i.areaId }.archived)
    }

    @Test fun `restore a routine`() {
        val s0 = seed()
        val r = s0.routines[0]
        val s = restoreArchived(archiveRoutine(s0, r.id), ArchivedKind.Routine, r.id)
        assertFalse(s.routines.first { it.id == r.id }.archived)
    }

    @Test fun `last backup labels`() {
        val z = ZoneId.of("Asia/Kolkata")
        assertEquals("never", lastBackupLabel(null, "2026-12-10", 4, z))
        assertEquals("today", lastBackupLabel("2026-12-10T05:00:00.000Z", "2026-12-10", 4, z))
        assertEquals("yesterday", lastBackupLabel("2026-12-09T05:00:00.000Z", "2026-12-10", 4, z))
        assertEquals("3 days ago", lastBackupLabel("2026-12-07T05:00:00.000Z", "2026-12-10", 4, z))
        assertTrue(lastBackupLabel("2026-12-11T05:00:00.000Z", "2026-12-10", 4, z) == "today") // a clock set back
    }
}
