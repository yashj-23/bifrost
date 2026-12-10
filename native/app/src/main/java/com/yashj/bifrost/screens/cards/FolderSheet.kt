package com.yashj.bifrost.screens.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.addFolder
import com.yashj.bifrost.domain.nextColor
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Label
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.Swatches
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.domain.Section as Part

data class FolderNew(val section: Part, val parentId: Id?) : Sheet

/** New folder (web FolderSheet.tsx): a name and a colour, in a section or inside a folder. Toasts "Folder added". */
@Composable
fun FolderNewSheet(store: AppStore, sheet: FolderNew) {
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(nextColor(store.state.value)) }
    fun create() {
        if (name.isBlank()) return
        store.act(important = true) { addFolder(it, sheet.section, name, color, sheet.parentId) }
        store.toast("Folder added")
        store.closeSheet()
    }
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "New folder") {
        Label("Name")
        Field(name, LIMITS.NAME, { name = it }, store::toastOnce, "e.g. Ideas", accent = hex(color), onSubmit = ::create, submitLabel = "Create", label = "Folder name")
        Label("Colour")
        Swatches(color, { color = it })
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", store::closeSheet, Modifier.weight(1f))
            SolidButton("Create", ::create, Modifier.weight(1f), enabled = name.isNotBlank())
        }
    }
}

/**
 * Edit folder (web FolderSheet.tsx): rename, recolour, Delete (asks once). Deleting takes the folder's whole tree, pops
 * every open page of it, and toasts "Folder deleted" with Undo.
 */
@Composable
fun FolderEditSheet(store: AppStore, nav: com.yashj.bifrost.nav.Nav, sheet: FolderEdit) {
    val folder = remember { store.state.value.folders.firstOrNull { it.id == sheet.id } } ?: return
    var name by remember { mutableStateOf(folder.name) }
    var color by remember { mutableStateOf(folder.color) }
    var confirming by remember { mutableStateOf(false) }
    fun save() {
        if (name.isBlank()) return
        store.act(important = true) { com.yashj.bifrost.domain.editFolder(it, folder.id, com.yashj.bifrost.domain.FolderPatch(name, color)) }
        store.closeSheet()
    }
    fun delete() {
        val gone = com.yashj.bifrost.domain.withDescendants(store.state.value, folder.id).toSet()
        store.closeSheet()
        nav.popWhile { it is com.yashj.bifrost.nav.Folder && it.id in gone }
        store.feel.play(com.yashj.bifrost.feel.Moment.Off)
        store.actUndoable("Folder deleted") { com.yashj.bifrost.domain.removeFolderWithUndo(it, folder.id) }
    }
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "Edit folder") {
        Label("Name")
        Field(name, LIMITS.NAME, { name = it }, store::toastOnce, "e.g. Ideas", accent = hex(color), label = "Folder name")
        Label("Colour")
        Swatches(color, { color = it })
        GhostButton(
            if (confirming) "Delete ${folder.name} and everything in it?" else "Delete folder",
            { if (confirming) delete() else confirming = true }, Modifier.fillMaxWidth().padding(top = 14.dp), color = Danger,
        )
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", store::closeSheet, Modifier.weight(1f))
            SolidButton("Save", ::save, Modifier.weight(1f), enabled = name.isNotBlank())
        }
    }
}
