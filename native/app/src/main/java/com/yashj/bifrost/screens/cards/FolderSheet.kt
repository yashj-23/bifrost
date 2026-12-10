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
