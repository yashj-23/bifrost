package com.yashj.bifrost.nav

import com.yashj.bifrost.domain.Id

// The zoom stack's routes (TECH-DESIGN §6), port of src/nav/routes.ts. Home is the empty stack; then at most a
// Section (level 2), then a Page (level 3); folders can open inside folders, deeper.

enum class SectionId(val key: String) { Overview("overview"), Identity("identity"), Todo("todo"), Streaks("streaks"), Playbook("playbook") }

sealed interface Route

data class Section(val s: SectionId) : Route

sealed interface Page : Route
data class Area(val id: Id) : Page
data object Routines : Page
data class IdentityPage(val id: Id) : Page
data class Streak(val id: Id, val isRoutine: Boolean) : Page
data class Folder(val id: Id) : Page
data object Priorities : Page
data object Notes : Page

/** Can `r` go on top of `stack`? A Section only on Home, a Page on a Section; a Folder also on any deeper page. */
fun canPush(stack: List<Route>, r: Route): Boolean = when (r) {
    is Section -> stack.isEmpty()
    is Folder -> stack.isNotEmpty()
    is Page -> stack.size == 1
}

/** The key of the card that opens `r` (web `navKey`), so a close can find that card again after a re-render. */
fun navKey(r: Route): String = when (r) {
    is Section -> r.s.key
    is Area -> "area:${r.id}"
    Routines -> "routines"
    is IdentityPage -> "identity:${r.id}"
    is Streak -> "streak:${r.id}"
    is Folder -> "folder:${r.id}"
    Priorities -> "priorities"
    Notes -> "notes"
}

enum class BackAction { CloseSheet, Pop, Minimise }

/** The Android back button (port of src/nav/back.ts): the open sheet, then the top level, then minimise at Home. */
fun backAction(sheetOpen: Boolean, depth: Int): BackAction = when {
    sheetOpen -> BackAction.CloseSheet
    depth > 0 -> BackAction.Pop
    else -> BackAction.Minimise
}
