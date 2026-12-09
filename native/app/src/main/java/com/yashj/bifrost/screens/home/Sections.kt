package com.yashj.bifrost.screens.home

import androidx.compose.ui.graphics.Color
import com.yashj.bifrost.nav.SectionId

/** Each Home card's glow colours (web Home.tsx PageCard glow/glow2) and its section page's top lines. */
data class SectionLook(val id: SectionId, val title: String, val a: Color, val b: Color, val kicker: String, val minHeight: Int)

val SECTION_LOOKS = listOf(
    SectionLook(SectionId.Overview, "Overview", Color(0xFFCBD5E1), Color(0xFF8B9CFF), "The big picture", 128),
    SectionLook(SectionId.Identity, "Identity", Color(0xFF7C5CFF), Color(0xFFE05CFF), "Who you are becoming", 176),
    SectionLook(SectionId.Todo, "To-do", Color(0xFF3B82F6), Color(0xFF22D3EE), "Today", 176),
    SectionLook(SectionId.Streaks, "Streaks", Color(0xFFF59E0B), Color(0xFFF43F5E), "Showing up", 176),
    SectionLook(SectionId.Playbook, "Playbook", Color(0xFF14B8A6), Color(0xFF84CC16), "Rules and knowledge", 150),
)

fun lookOf(id: SectionId) = SECTION_LOOKS.first { it.id == id }
