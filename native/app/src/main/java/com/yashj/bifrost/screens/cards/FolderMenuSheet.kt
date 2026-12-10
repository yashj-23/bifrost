package com.yashj.bifrost.screens.cards

import androidx.compose.runtime.Composable
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.nav.Nav

/** A folder's long-press menu (web FolderMenu.tsx). Its choices come with Task 4. */
@Composable
fun FolderMenuSheet(store: AppStore, nav: Nav, sheet: FolderMenu) {
    val f = store.state.value.folders.firstOrNull { it.id == sheet.id } ?: return
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = f.name) {}
}
