package com.yashj.bifrost.screens.todo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.UndoKey
import com.yashj.bifrost.domain.editStep
import com.yashj.bifrost.domain.removeWithUndo
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.hex

data class StepMenu(val id: Id) : Sheet

/** A step's long-press menu (web StepMenuSheet.tsx): Edit in place, or Delete with Undo. */
@Composable
fun StepMenuSheet(store: AppStore, sheet: StepMenu) {
    val s = store.state.value
    val step = s.steps.firstOrNull { it.id == sheet.id } ?: return
    val color = s.areas.firstOrNull { it.id == step.areaId }?.color?.let(::hex) ?: Color.White
    var editing by remember { mutableStateOf(false) }
    var value by remember { mutableStateOf(step.text) }
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "Step") {
        if (editing) {
            Field(value, LIMITS.LINE, { value = it }, store::toastOnce, "Step", accent = color, submitLabel = "Save", submitIcon = IconName.Arrow, label = "Edit step", onSubmit = {
                store.act { editStep(it, step.id, value) }
                store.closeSheet()
            })
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Edit", { editing = true }, Modifier.weight(1f))
                GhostButton("Delete", {
                    store.closeSheet()
                    store.feel.play(Moment.Off)
                    store.actUndoable("Step deleted") { removeWithUndo(it, UndoKey.Steps, step.id) }
                }, Modifier.weight(1f), color = Color(0xFFFF6B6B))
            }
        }
    }
}
