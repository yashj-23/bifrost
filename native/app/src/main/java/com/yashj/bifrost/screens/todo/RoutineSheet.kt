package com.yashj.bifrost.screens.todo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.RoutinePatch
import com.yashj.bifrost.domain.addRoutine
import com.yashj.bifrost.domain.archiveRoutine
import com.yashj.bifrost.domain.editRoutine
import com.yashj.bifrost.domain.nextColor
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.Streak
import com.yashj.bifrost.ui.Card2
import com.yashj.bifrost.ui.Chip
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Label
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.Swatches
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt
import java.time.Instant

/** Edit a routine; `id == null` makes a new one. */
data class RoutineEdit(val id: Id?) : Sheet

private val DAYS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

/**
 * Edit routine (web RoutineSheet.tsx): name, the days it is on (all by default), colour, Archive (its history is kept;
 * from its big page this goes back). With no id it makes a new routine. Nothing is stored until Save / Create.
 */
@Composable
fun RoutineSheet(store: AppStore, nav: Nav, sheet: RoutineEdit) {
    val r = remember { sheet.id?.let { id -> store.state.value.routines.firstOrNull { it.id == id } } }
    if (sheet.id != null && r == null) return
    var name by remember { mutableStateOf(r?.name ?: "") }
    var color by remember { mutableStateOf(r?.color ?: nextColor(store.state.value)) }
    val days = remember { (r?.days ?: (0..6).toList()).toMutableStateList() }
    val accent = hex(color)

    fun save() {
        val on = days.sorted()
        if (r == null) store.act(important = true) { addRoutine(it, name, color, Instant.now(), on) }
        else store.act(important = true) { editRoutine(it, r.id, RoutinePatch(name, color, on)) }
        store.closeSheet()
    }
    fun archive() {
        r ?: return
        store.act(important = true) { archiveRoutine(it, r.id) }
        store.closeSheet()
        if (nav.stack.lastOrNull() == Streak(r.id, true)) nav.pop()
    }

    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = if (r == null) "New routine" else "Edit routine") {
        Label("Name")
        Field(name, LIMITS.NAME, { name = it }, store::toastOnce, "e.g. Stretch", accent = accent, label = "Routine name")
        Label("Days")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DAYS.forEachIndexed { d, label -> Chip(label, d in days, { if (d in days) days.remove(d) else days.add(d) }) }
        }
        Label("Colour")
        Swatches(color, { color = it })
        if (r != null) {
            BasicText(
                "Archive routine",
                Modifier.padding(top = 14.dp).fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(Card2)
                    .clickable(onClick = ::archive).padding(horizontal = 16.dp, vertical = 14.dp),
                style = txt(15, FontWeight.SemiBold, Color(0xFFF87171), TextAlign.Start),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", store::closeSheet, Modifier.weight(1f))
            SolidButton(if (r == null) "Create" else "Save", ::save, Modifier.weight(1f), enabled = name.isNotBlank() && days.isNotEmpty())
        }
    }
}
