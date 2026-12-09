package com.yashj.bifrost.nav

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The 3-level rule of src/nav/routes.ts and Stack.tsx `fits`, and the back order of src/nav/back.ts.
class RouteTest {
    private val todo = Section(SectionId.Todo)
    private val area = Area("a1")

    @Test fun `a section opens only on Home`() {
        assertTrue(canPush(emptyList(), todo))
        assertFalse(canPush(listOf(todo), Section(SectionId.Overview)))
    }

    @Test fun `a page opens only on a section, never on Home`() {
        assertFalse(canPush(emptyList(), area))
        assertTrue(canPush(listOf(todo), area))
        assertTrue(canPush(listOf(todo), Routines))
    }

    @Test fun `a 4th level is refused unless it is a folder`() {
        val s = listOf(Section(SectionId.Playbook), Folder("f1"))
        assertFalse(canPush(s, area))
        assertFalse(canPush(s, Notes))
        assertTrue(canPush(s, Folder("f2")))
        assertTrue(canPush(s + Folder("f2"), Folder("f3")))
    }

    @Test fun `nav keys match the web`() {
        assertEquals(listOf("overview", "identity", "todo", "streaks", "playbook"), SectionId.entries.map { navKey(Section(it)) })
        assertEquals(
            listOf("area:a1", "routines", "identity:i1", "streak:s1", "folder:f1", "priorities", "notes"),
            listOf(area, Routines, IdentityPage("i1"), Streak("s1", isRoutine = true), Folder("f1"), Priorities, Notes).map(::navKey),
        )
    }

    @Test fun `back closes a sheet, then pops, then minimises`() {
        assertEquals(BackAction.CloseSheet, backAction(sheetOpen = true, depth = 2))
        assertEquals(BackAction.Pop, backAction(sheetOpen = false, depth = 1))
        assertEquals(BackAction.Minimise, backAction(sheetOpen = false, depth = 0))
    }
}
