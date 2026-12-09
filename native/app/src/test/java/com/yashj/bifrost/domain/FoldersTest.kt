package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

// Port of src/domain/folders.test.ts: folders inside folders, to any depth.
class FoldersTest {
    private val now = at(2026, 12, 8, 10)
    private fun byName(s: AppState, n: String) = s.folders.first { it.name == n }

    /** Knowledge → Physics → Mechanics, with a card in each of Physics and Mechanics. */
    private fun nested(): Pair<AppState, Folder> {
        var s = seedAt(now)
        val knowledge = byName(s, "Knowledge")
        s = addFolder(s, Section.Overview, "Physics", "#ff0000", knowledge.id)
        s = addFolder(s, Section.Overview, "Mechanics", "#00ff00", byName(s, "Physics").id)
        s = addCard(s, byName(s, "Physics").id, "F = m a", now)
        s = addCard(s, byName(s, "Mechanics").id, "v = u + a t", now)
        return s to knowledge
    }

    @Test fun `a folder inside a folder takes its section from the parent and goes last among its siblings`() {
        val (s, knowledge) = nested()
        val physics = byName(s, "Physics")
        assertEquals(Triple(knowledge.id, Section.Playbook, FolderKind.Cards), Triple(physics.parentId, physics.section, physics.kind))
        val s2 = addFolder(s, Section.Playbook, "Chemistry", "#0000ff", knowledge.id)
        assertEquals(listOf("Physics", "Chemistry"), childFolders(s2, knowledge.id).map { it.name })
        assertSame(s, addFolder(s, Section.Playbook, "Lost", "#000000", "missing-id"))
    }

    @Test fun `sections list only their top folders`() {
        assertEquals(listOf("Environment", "Past mistakes", "Knowledge", "Rules"), topFolders(nested().first, Section.Playbook).map { it.name })
    }

    @Test fun `folderPath runs from the top folder down`() {
        val s = nested().first
        assertEquals(listOf("Knowledge", "Physics", "Mechanics"), folderPath(s, byName(s, "Mechanics").id).map { it.name })
    }

    @Test fun `deleting a folder takes everything inside it, Undo brings it all back`() {
        val (s, knowledge) = nested()
        val (state, undo) = removeFolderWithUndo(s, knowledge.id)
        for (n in listOf("Knowledge", "Physics", "Mechanics")) assertFalse(state.folders.any { it.name == n })
        assertFalse(state.cards.any { it.text == "F = m a" || it.text == "v = u + a t" })
        val back = undo(state)
        assertEquals(s.folders.size, back.folders.size)
        assertEquals(s.cards.size, back.cards.size)
    }

    @Test fun `the Playbook plan sees cards in sub-folders, right after their parent`() {
        val s = nested().first
        val texts = playbookCards(s).map { it.text }
        val i = texts.indexOf("F = m a")
        assertEquals("v = u + a t", texts[i + 1])
        assertEquals(s.cards.filter { it.folderId == byName(s, "Knowledge").id }.sortedBy { it.order }.last().text, texts[i - 1])
    }

    @Test fun `folderCount says folders and cards`() {
        val (s, knowledge) = nested()
        assertEquals("1 card", folderCount(s, byName(s, "Mechanics").id))
        val k = s.cards.count { it.folderId == knowledge.id }
        assertEquals("1 folder · $k cards", folderCount(s, knowledge.id))
        assertEquals("1 note", folderCount(s, byName(s, "Mechanics").id, "note" to "notes"))
    }
}
