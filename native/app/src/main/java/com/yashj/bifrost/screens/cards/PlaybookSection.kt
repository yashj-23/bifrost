package com.yashj.bifrost.screens.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.topFolders
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Folder
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.screens.PageFrame
import com.yashj.bifrost.screens.home.lookOf
import com.yashj.bifrost.ui.NewFolder
import com.yashj.bifrost.domain.Section as Part

/** Playbook, level 2 (web PlaybookSection.tsx): a glass folder per top Playbook folder (long press: its menu), then New folder. */
@Composable
fun PlaybookSection(store: AppStore, nav: Nav) {
    val s by store.state.collectShown()
    val list = remember(s) { topFolders(s, Part.Playbook) }
    PageFrame(lookOf(SectionId.Playbook).a, "Rules and knowledge", "Playbook", onBack = { nav.pop() }, intro = "Your rules and what you've learned. A few cards come back each day.") {
        FolderGrid(list.map { f -> @Composable { m: Modifier -> FolderTile(store, nav, s, f, Folder(f.id), m) } } +
            listOf(@Composable { m: Modifier -> NewFolder("New folder", m) { store.feel.play(Moment.Open); store.openSheet(FolderNew(Part.Playbook, null)) } }))
    }
}
