package com.yashj.bifrost.screens.todo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.SortTarget
import com.yashj.bifrost.domain.UndoKey
import com.yashj.bifrost.domain.orderedAreas
import com.yashj.bifrost.domain.removeWithUndo
import com.yashj.bifrost.domain.sortItem
import com.yashj.bifrost.domain.suggestArea
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.ui.Card2
import com.yashj.bifrost.ui.Chip
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Label
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt

data object SortIt : Sheet

private const val NOTES_COLOR = "#A78BFA"

/**
 * Sort it (web SortSheet.tsx): one item at a time, one tap to send it somewhere. The pass goes through the items in
 * the dump when it opened, so things added meanwhile wait for the next pass. Items deleted meanwhile are skipped.
 */
@Composable
fun SortSheet(store: AppStore) {
    val ids = remember { store.state.value.dump.map { it.id } }
    var i by remember { mutableIntStateOf(0) }
    val s by store.state.collectShown()
    var at = i
    while (at < ids.size && s.dump.none { it.id == ids[at] }) at++
    val item = s.dump.firstOrNull { at < ids.size && it.id == ids[at] }

    fun send(target: SortTarget) {
        val it0 = item ?: return
        val day = store.today.value
        if (target == SortTarget.Bin) store.actUndoable("Binned") { removeWithUndo(it, UndoKey.Dump, it0.id) }
        else store.act { sortItem(it, it0.id, target, day) }
        store.feel.play(if (target == SortTarget.Bin) Moment.Off else Moment.On)
        if (at + 1 < ids.size) { i = at + 1; return }
        store.closeSheet()
        store.feel.play(Moment.Done)
        store.toast(if (store.state.value.dump.isNotEmpty()) "Sorted. The rest can wait." else "Brain dump is clear")
    }

    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "Sort it") {
        if (item == null) return@Sheet
        val areas = orderedAreas(s)
        val suggested = suggestArea(item.text, areas)
        BasicText("${at + 1} of ${ids.size} · where does this go?", style = txt(14, color = Mut, align = TextAlign.Start))
        Column(Modifier.padding(vertical = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Card2).padding(18.dp)) {
            TypeBadge(item.type)
            BasicText(item.text, Modifier.padding(top = 10.dp), style = txt(22, FontWeight.Bold, align = TextAlign.Start))
        }
        Label("Move it to")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (suggested != null) Chip("Move to ${suggested.name}?", true, { send(SortTarget.Area(suggested.id)) }, color = hex(suggested.color))
            for (a in areas) Chip("${a.name} · later", false, { send(SortTarget.Area(a.id)) }, color = hex(a.color))
            Chip("Notes", false, { send(SortTarget.Notes) }, color = hex(NOTES_COLOR))
        }
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Bin it", { send(SortTarget.Bin) }, Modifier.weight(1f))
            GhostButton("Keep for now", { send(SortTarget.Keep) }, Modifier.weight(1f))
        }
    }
}
