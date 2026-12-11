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
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.ui.GhostButton

/** A folder's long-press menu (web FolderMenu.tsx): a folder inside it, or Edit it. */
@Composable
fun FolderMenuSheet(store: AppStore, nav: Nav, sheet: FolderMenu) {
    val s = store.state.value
    val f = s.folders.firstOrNull { it.id == sheet.id } ?: return
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = f.name) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("New folder inside", { store.openSheet(FolderNew(f.section, f.id)) }, Modifier.fillMaxWidth())
            if (f.kind == FolderKind.Cards) GhostButton("Edit folder", { store.openSheet(FolderEdit(f.id)) }, Modifier.fillMaxWidth())
        }
    }
}
