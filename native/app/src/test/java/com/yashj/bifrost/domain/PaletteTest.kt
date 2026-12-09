package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// Port of src/domain/palette.test.ts (including its ids case).
class PaletteTest {
    private val t = "2026-12-07T08:00:00.000Z"
    private fun area(i: Int, color: String, archived: Boolean = false) = Area("a$i", "Area $i", color, "book", emptyList(), archived, t)
    private fun withAreas(colors: List<String>) = minimalState().copy(areas = colors.mapIndexed { i, c -> area(i, c) })

    @Test fun `PALETTE has 20 unique colours`() {
        assertEquals(20, PALETTE.size)
        assertEquals(20, PALETTE.map { it.uppercase() }.toSet().size)
        assertEquals("#3B82F6", PALETTE[0]); assertEquals("#E11D48", PALETTE[19])
    }

    @Test fun `nextColor skips colours in use`() = assertEquals(PALETTE[4], nextColor(withAreas(PALETTE.take(4))))

    @Test fun `archived items free their colour`() {
        val s = withAreas(PALETTE.take(4))
        val s2 = s.copy(areas = s.areas.mapIndexed { i, a -> if (i == 0) a.copy(archived = true) else a })
        assertEquals(PALETTE[0], nextColor(s2))
    }

    @Test fun `counts identities, routines and folders too`() {
        val s = withAreas(listOf(PALETTE[0])).copy(
            identities = listOf(Identity("i1", "Reader", "a0", PALETTE[1], "", Lists(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()), null, false, 0.0, false, t)),
            routines = listOf(Routine("r1", "Gym", PALETTE[2], listOf(0), 0.0, false, t)),
            folders = listOf(Folder("f1", Section.Overview, "Notes", PALETTE[3], "note", FolderKind.Notes, 0.0, null)),
        )
        assertEquals(PALETTE[4], nextColor(s))
    }

    @Test fun `case-insensitive`() = assertEquals(PALETTE[1], nextColor(withAreas(listOf("#3b82f6"))))

    @Test fun `all 20 used gives least-used first`() {
        val s = withAreas(PALETTE + PALETTE[3])
        val c = nextColor(s)
        assertNotEquals(PALETTE[3], c)
        assertTrue(c in PALETTE)
        assertEquals(PALETTE[1], nextColor(s.copy(areas = s.areas + area(99, PALETTE[0]))))
    }

    @Test fun `newId gives 1000 unique ids of length 10`() {
        val ids = List(1000) { newId() }
        assertEquals(1000, ids.toSet().size)
        ids.forEach { assertTrue(Regex("^[0-9a-z]{10}$").matches(it), it) }
    }
}
