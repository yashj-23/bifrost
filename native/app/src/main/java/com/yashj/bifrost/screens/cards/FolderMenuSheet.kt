package com.yashj.bifrost.screens.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.FolderKind
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.treeCards
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.ui.GhostButton

/** Starts Play cards on a folder's tree (nothing when it holds no cards). */
fun play(store: AppStore, folderId: Id) {
    val ids = treeCards(store.state.value, folderId).map { it.id }
    if (ids.isEmpty()) return
    store.feel.play(Moment.Open)
    store.openPlayer(folderId, ids)
}

/** A folder's long-press menu (web FolderMenu.tsx): a folder inside it, Play its cards (if any), or Edit it. */
@Composable
fun FolderMenuSheet(store: AppStore, nav: Nav, sheet: FolderMenu) {
    val s = store.state.value
    val f = s.folders.firstOrNull { it.id == sheet.id } ?: return
    val playable = treeCards(s, f.id).isNotEmpty()
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = f.name) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("New folder inside", { store.openSheet(FolderNew(f.section, f.id)) }, Modifier.fillMaxWidth())
            if (playable) GhostButton("Play cards", { store.closeSheet(); play(store, f.id) }, Modifier.fillMaxWidth())
            if (f.kind == FolderKind.Cards) GhostButton("Edit folder", { store.openSheet(FolderEdit(f.id)) }, Modifier.fillMaxWidth())
        }
    }
}
