package com.yashj.bifrost.screens.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.FolderKind
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.addCard
import com.yashj.bifrost.domain.topFolders
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Folder
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.Notes
import com.yashj.bifrost.nav.Priorities
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.screens.PageFrame
import com.yashj.bifrost.screens.home.lookOf
import com.yashj.bifrost.ui.Card2
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.NewFolder
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt
import java.time.Instant
import com.yashj.bifrost.domain.Section as Part

data class FolderMenu(val id: String) : Sheet
data object OverviewAdd : Sheet
data object NoteNew : Sheet

const val NOTES_COLOR = "#A78BFA"

private fun plural(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"

/** Overview, level 2 (web OverviewSection.tsx): Priorities, Notes, own folders, then Add (a new folder or a quick note). */
@Composable
fun OverviewSection(store: AppStore, nav: Nav) {
    val s by store.state.collectShown()
    val list = remember(s) { topFolders(s, Part.Overview) }
    val live = remember(s) { s.priorities.mapNotNull { p -> s.areas.firstOrNull { it.id == p.areaId && !it.archived } } }
    PageFrame(lookOf(SectionId.Overview).a, "The big picture", "Overview", onBack = { nav.pop() }, intro = "What matters most, and the notes you want to keep.") {
        FolderGrid(list.map { f ->
            @Composable { m: Modifier ->
                when (f.kind) {
                    FolderKind.Priorities -> RouteFolder(nav, Priorities, hex(f.color), plural(live.size, "area", "areas"), f.name, live.joinToString(" · ") { it.name }.ifEmpty { "None yet" }, m)
                    FolderKind.Notes -> FolderTile(store, nav, s, f, Notes, m, noun = "note" to "notes")
                    FolderKind.Cards -> FolderTile(store, nav, s, f, Folder(f.id), m)
                }
            }
        } + listOf(@Composable { m: Modifier -> NewFolder("Add", m, sub = "A folder or a note") { store.feel.play(Moment.Open); store.openSheet(OverviewAdd) } }))
    }
}

/** "Add to Overview": a new folder, or a quick note into Notes. */
@Composable
fun OverviewAddSheet(store: AppStore) {
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "Add to Overview") {
        BasicText("A folder for anything you want to keep, or a quick note.", Modifier.padding(bottom = 14.dp), style = txt(14, color = Mut, align = TextAlign.Start))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Choice("New folder", "Goals, ideas, people, anything", IconName.Plus, Modifier.weight(1f)) { store.openSheet(FolderNew(Part.Overview, null)) }
            Choice("New note", "Goes into Notes", IconName.Pen, Modifier.weight(1f)) { store.openSheet(NoteNew) }
        }
    }
}

@Composable
private fun Choice(title: String, sub: String, icon: IconName, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(Card2).clickable(onClick = onClick).padding(16.dp), horizontalAlignment = Alignment.Start) {
        Icon(icon, Mut)
        BasicText(title, Modifier.padding(top = 10.dp), style = txt(16, FontWeight.Bold, align = TextAlign.Start))
        BasicText(sub, Modifier.padding(top = 2.dp), style = txt(13, color = Mut, align = TextAlign.Start))
    }
}

/** A quick note into Notes. Toasts "Note saved". */
@Composable
fun NoteNewSheet(store: AppStore) {
    var value by remember { mutableStateOf("") }
    fun save() {
        val notes = store.state.value.folders.firstOrNull { it.kind == FolderKind.Notes } ?: return
        if (value.isBlank()) return
        store.act(important = true) { addCard(it, notes.id, value, Instant.now()) }
        store.toast("Note saved")
        store.closeSheet()
    }
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "New note") {
        Field(value, LIMITS.CARD, { value = it }, store::toastOnce, "Write it down…", accent = hex(NOTES_COLOR), lines = 3, label = "Note")
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", store::closeSheet, Modifier.weight(1f))
            SolidButton("Save", ::save, Modifier.weight(1f), enabled = value.isNotBlank())
        }
    }
}
