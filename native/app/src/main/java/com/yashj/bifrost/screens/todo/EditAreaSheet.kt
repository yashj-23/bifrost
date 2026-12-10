package com.yashj.bifrost.screens.todo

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.AreaPatch
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.archiveArea
import com.yashj.bifrost.domain.editArea
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Label
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.Swatches
import com.yashj.bifrost.ui.hex

data class AreaEdit(val id: Id) : Sheet

private val Danger = Color(0xFFFF6B6B)

/** Edit area (web EditAreaSheet.tsx): name, colour, keywords for Sort it's suggestions, and Archive (asked twice). */
@Composable
fun EditAreaSheet(store: AppStore, nav: Nav, sheet: AreaEdit) {
    val area = remember { store.state.value.areas.firstOrNull { it.id == sheet.id } } ?: return
    var name by remember { mutableStateOf(area.name) }
    var color by remember { mutableStateOf(area.color) }
    var keywords by remember { mutableStateOf(area.keywords.joinToString(", ")) }
    var confirming by remember { mutableStateOf(false) }

    fun save() {
        store.act { editArea(it, area.id, AreaPatch(name = name, color = color, keywords = keywords.split(','))) }
        store.closeSheet()
    }

    fun archive() {
        store.act(important = true) { archiveArea(it, area.id) }
        store.closeSheet()
        nav.pop()
    }

    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "Edit area") {
        Label("Name")
        Field(name, LIMITS.NAME, { name = it }, store::toastOnce, "Area name", accent = hex(color), label = "Area name")
        Label("Colour")
        Swatches(color, { color = it })
        Label("Keywords for Sort it, separated by commas")
        Field(keywords, 200, { keywords = it }, store::toastOnce, "e.g. exam, chapter", accent = hex(color), label = "Keywords")
        if (confirming) GhostButton("Archive ${area.name}? Its steps are kept.", ::archive, Modifier.fillMaxWidth().padding(top = 14.dp), color = Danger)
        else GhostButton("Archive area", { confirming = true }, Modifier.fillMaxWidth().padding(top = 14.dp), color = Danger)
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", store::closeSheet, Modifier.weight(1f))
            SolidButton("Save", ::save, Modifier.weight(1f), enabled = name.isNotBlank())
        }
    }
}
