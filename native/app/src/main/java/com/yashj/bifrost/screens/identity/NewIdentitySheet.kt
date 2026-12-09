package com.yashj.bifrost.screens.identity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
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
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.NewIdentity
import com.yashj.bifrost.domain.addArea
import com.yashj.bifrost.domain.createIdentity
import com.yashj.bifrost.domain.nextColor
import com.yashj.bifrost.ui.Chip
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Label
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.Swatches
import com.yashj.bifrost.ui.hex
import java.time.Instant

data object IdentityNew : Sheet

private const val NEW = "new"

/**
 * New identity (web NewIdentitySheet.tsx): a name, an "I am…" sentence, its folder (an area, or a new one, which also
 * shows in To-do) and a colour (the first free one). Toasts "Identity added".
 */
@Composable
fun NewIdentitySheet(store: AppStore) {
    val start = remember { store.state.value }
    val areas = remember { start.areas.filter { !it.archived } }
    var name by remember { mutableStateOf("") }
    var iam by remember { mutableStateOf("") }
    var areaId by remember { mutableStateOf(areas.firstOrNull()?.id ?: NEW) }
    var folder by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(nextColor(start)) }
    val ready = areaId != NEW || folder.isNotBlank()
    val accent = hex(color)
    fun close() = store.closeSheet()

    com.yashj.bifrost.ui.Sheet(onClose = ::close, title = "New identity") {
        Label("Name")
        Field(name, LIMITS.NAME, { name = it }, store::toastOnce, "e.g. Strong Body", accent = accent)
        Label("I am…")
        Field(iam, LIMITS.IAM, { iam = it }, store::toastOnce, "I am someone who…", accent = accent, lines = 2)
        Label("Folder")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (a in areas) Chip(a.name, a.id == areaId, { areaId = a.id })
            Chip("+ New folder", areaId == NEW, { areaId = NEW })
        }
        if (areaId == NEW) {
            Field(folder, LIMITS.NAME, { folder = it }, store::toastOnce, "e.g. Swimming", Modifier.padding(top = 10.dp), accent = accent)
            Label("It also shows in To-do.")
        }
        Label("Colour")
        Swatches(color, { color = it })
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", ::close, Modifier.weight(1f))
            SolidButton("Create", {
                if (name.isBlank() || !ready) return@SolidButton
                val now = Instant.now()
                store.act(important = true) { s ->
                    val (s2, area) = if (areaId == NEW) folderArea(s, folder, color, now) else s to areaId
                    createIdentity(s2, NewIdentity(name, iam, area, color), now)
                }
                store.toast("Identity added")
                close()
            }, Modifier.weight(1f), enabled = ready && name.isNotBlank())
        }
    }
}

/** The live area named `name` (any case), or a new one: the new folder shows in To-do too. */
internal fun folderArea(s: AppState, name: String, color: String, now: Instant): Pair<AppState, Id> {
    val key = name.trim().lowercase()
    s.areas.firstOrNull { !it.archived && it.name.lowercase() == key }?.let { return s to it.id }
    val s2 = addArea(s, name, color, now)
    return s2 to s2.areas.last().id
}
