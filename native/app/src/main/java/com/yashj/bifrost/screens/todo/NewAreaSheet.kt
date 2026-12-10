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
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.addArea
import com.yashj.bifrost.domain.nextColor
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Label
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.Swatches
import com.yashj.bifrost.ui.hex
import java.time.Instant

data object AreaNew : Sheet

/** New area (web NewAreaSheet.tsx): a name and a colour (the first free one). Toasts "Area added". */
@Composable
fun NewAreaSheet(store: AppStore) {
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(nextColor(store.state.value)) }
    fun create() {
        if (name.isBlank()) return
        store.act(important = true) { addArea(it, name, color, Instant.now()) }
        store.toast("Area added")
        store.closeSheet()
    }
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "New area") {
        Label("Name")
        Field(name, LIMITS.NAME, { name = it }, store::toastOnce, "e.g. Music", accent = hex(color), onSubmit = ::create, submitLabel = "Create", label = "Area name")
        Label("Colour")
        Swatches(color, { color = it })
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", store::closeSheet, Modifier.weight(1f))
            SolidButton("Create", ::create, Modifier.weight(1f), enabled = name.isNotBlank())
        }
    }
}
