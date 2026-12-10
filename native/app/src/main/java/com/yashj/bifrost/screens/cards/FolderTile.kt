package com.yashj.bifrost.screens.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.Folder
import com.yashj.bifrost.domain.childFolders
import com.yashj.bifrost.domain.folderCount
import com.yashj.bifrost.domain.mainLine
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.Route
import com.yashj.bifrost.nav.ghost
import com.yashj.bifrost.nav.navKey
import com.yashj.bifrost.nav.track
import com.yashj.bifrost.ui.GlassFolder
import com.yashj.bifrost.ui.cached
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.mix

/** The line under a folder: its first card's main line, else its sub-folders' names, else "Empty" (web FolderTile). */
fun folderLine(s: AppState, f: Folder): String {
    val first = s.cards.filter { it.folderId == f.id }.minByOrNull { it.order }
    if (first != null) return mainLine(first.text)
    return childFolders(s, f.id).joinToString(" · ") { it.name }.ifEmpty { "Empty" }
}

/** A glass folder that zooms into `route` (web opener). */
@Composable
fun RouteFolder(nav: Nav, route: Route, color: Color, count: String, name: String, line: String, modifier: Modifier, onLongClick: (() -> Unit)? = null) {
    val key = navKey(route)
    GlassFolder(
        color, count, name, line, onClick = { nav.push(route, key) }, modifier = modifier,
        body = Modifier.track(nav, key, color, mix(color, Color.White, .4f), opens = route).ghost(nav, key).cached(),
        onLongClick = onLongClick,
    )
}

/**
 * A folder's glass tile (web FolderTile.tsx): its count ("2 folders · 3 cards"), its first card (or sub-folder
 * names), opens its page; a long press asks for its menu.
 */
@Composable
fun FolderTile(store: AppStore, nav: Nav, s: AppState, f: Folder, route: Route, modifier: Modifier, noun: Pair<String, String> = "card" to "cards", menu: Boolean = true) {
    RouteFolder(
        nav, route, hex(f.color), folderCount(s, f.id, noun), f.name, folderLine(s, f), modifier,
        onLongClick = if (menu) ({ store.feel.play(Moment.Open); store.openSheet(FolderMenu(f.id)) }) else null,
    )
}

/** Folder cells two to a row (web .folders grid). */
@Composable
fun FolderGrid(cells: List<@Composable (Modifier) -> Unit>) {
    for (row in cells.chunked(2)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for (c in row) c(Modifier.weight(1f))
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}
