package com.yashj.bifrost.domain

import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of src/domain/seed.test.ts.
class SeedTest {
    private val zone = ZoneOffset.UTC
    private val now = LocalDateTime.of(2026, 12, 7, 9, 0).atZone(zone).toInstant()
    private fun seed() = createSeed(now, zone)

    @Test fun `seed is structurally valid`() = assertTrue(isStructurallyValid(seed()))

    @Test fun `seed counts`() {
        val s = seed()
        assertEquals(4, s.areas.size); assertEquals(5, s.identities.size); assertEquals(5, s.routines.size)
        assertEquals(listOf(FolderKind.Notes, FolderKind.Priorities), s.folders.filter { it.section == Section.Overview }.map { it.kind }.sortedBy { it.name })
        assertEquals(4, s.folders.count { it.section == Section.Playbook })
        assertEquals(6, s.folders.size); assertEquals(3, s.priorities.size); assertEquals(4, s.dump.size)
    }

    @Test fun `no history`() {
        val s = seed()
        assertEquals(emptyMap(), s.checkins); assertEquals(emptyMap(), s.routineLog)
    }

    @Test fun `colours are unique`() {
        val s = seed()
        val colors = (s.areas.map { it.color } + s.identities.map { it.color } + s.routines.map { it.color } + s.folders.map { it.color }).map { it.uppercase() }
        assertEquals(colors.size, colors.toSet().size)
    }

    @Test fun `exactly 4 onHome identities`() {
        val s = seed()
        assertEquals(4, s.identities.count { it.onHome })
        assertTrue(s.identities.take(4).all { it.onHome })
    }

    @Test fun `no card is pinned and every card identityId exists or is null`() {
        val s = seed()
        val ids = s.identities.map { it.id }.toSet()
        for (c in s.cards) {
            assertEquals(PinAreas.Some(emptyList()), c.pinAreaIds)
            c.identityId?.let { assertTrue(it in ids) }
        }
        assertTrue(s.cards.any { it.identityId != null })
    }

    @Test fun `ports the prototype content`() {
        val s = seed()
        val study = s.areas.first { it.name == "Study" }
        assertEquals(listOf("chapter", "exam", "pyq", "revise", "study"), study.keywords)
        val steps = s.steps.filter { it.areaId == study.id }.sortedBy { it.order }
        assertEquals(7, steps.size)
        assertEquals("Open Chapter 1, solve question 1", steps[0].text); assertEquals("2026-12-06", steps[0].doneOn)
        assertTrue(steps.drop(1).all { it.doneOn == null })
        assertEquals(1, s.steps.count { it.doneOn != null })
        assertEquals(listOf("Fear of looking stupid", "Panic when nothing works"), s.identities.first { it.name == "Independent Engineer" }.lists.drop)
        val rules = s.cards.filter { it.folderId == s.folders.first { f -> f.name == "Rules" }.id }
        assertEquals(6, rules.size)
        assertTrue(rules.any { it.text == "Phone goes in the other room before I study." })
        assertEquals(listOf("Study", "Coding", "Gym"), s.priorities.map { p -> s.areas.first { it.id == p.areaId }.name })
    }

    @Test fun `seed matches the frozen v1 fixture's content`() {
        // The web seed of 2026-12-07 09:00Z, migrated: same texts, colours and shape (ids are random).
        val fixture = AppJson.decodeFromJsonElement(AppState.serializer(), migrate(Fixtures.json("state-v1.json")).doc)
        val s = seed()
        assertEquals(fixture.areas.map { it.name to it.color }, s.areas.map { it.name to it.color })
        assertEquals(fixture.identities.map { Triple(it.name, it.color, it.lists) }, s.identities.map { Triple(it.name, it.color, it.lists) })
        assertEquals(fixture.routines.map { it.name to it.color }, s.routines.map { it.name to it.color })
        assertEquals(fixture.folders.map { it.name to it.color }, s.folders.map { it.name to it.color })
        assertEquals(fixture.cards.map { it.text }, s.cards.map { it.text })
        assertEquals(fixture.steps.map { Triple(it.text, it.order, it.doneOn) }, s.steps.map { Triple(it.text, it.order, it.doneOn) })
        assertEquals(fixture.dump.map { it.text to it.type }, s.dump.map { it.text to it.type })
        assertEquals(fixture.settings, s.settings)
    }
}
