package com.yashj.bifrost.screens.identity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.HOME_MAX
import com.yashj.bifrost.domain.IdentityPatch
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.Lists
import com.yashj.bifrost.domain.archiveIdentity
import com.yashj.bifrost.domain.editIdentity
import com.yashj.bifrost.domain.setOnHome
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.ui.Card2
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.Label
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.Toggle
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt

const val HOME_FULL = "Home shows $HOME_MAX. Turn one off first."
private val Danger = Color(0xFFF87171)

/**
 * Edit an identity (web EditIdentitySheet.tsx): name, "I am…", the 4 tile lists (add, change, remove lines; the 5th is kept as it is), Show on Home
 * (at most 4) and Archive (asks first). Nothing is stored until Save; Cancel or back drops the edits. Empty lines are
 * dropped on save.
 */
@Composable
fun EditIdentitySheet(store: AppStore, nav: Nav, sheet: IdentityEdit) {
    val i = remember { store.state.value.identities.firstOrNull { it.id == sheet.id } } ?: return
    var name by remember { mutableStateOf(i.name) }
    var iam by remember { mutableStateOf(i.iam) }
    val lists = remember { LISTS.map { (_, get) -> get(i).toMutableStateList() } }
    var onHome by remember { mutableStateOf(i.onHome) }
    var confirming by remember { mutableStateOf(false) }
    val accent = hex(i.color)

    fun toggleHome(on: Boolean) {
        if (on && setOnHome(store.state.value, i.id, true).second) store.toast(HOME_FULL) else onHome = on
    }
    fun save() {
        val patch = IdentityPatch(name = name, iam = iam, lists = Lists(lists[0], lists[1], lists[2], lists[3], lists[4]))
        store.act(important = true) { s -> setOnHome(editIdentity(s, i.id, patch), i.id, onHome).first }
        store.closeSheet()
    }
    fun archive() {
        store.act(important = true) { archiveIdentity(it, i.id) }
        store.closeSheet()
        nav.pop()
    }

    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "Edit identity") {
        Label("Name")
        Field(name, LIMITS.NAME, { name = it }, store::toastOnce, "Name", accent = accent, label = "Identity name")
        Label("I am…")
        Field(iam, LIMITS.IAM, { iam = it }, store::toastOnce, "I am someone who…", accent = accent, lines = 2, label = "I am…")
        LISTS.take(SHOWN_LISTS).forEachIndexed { k, (heading, _) ->
            Label(heading)
            lists[k].forEachIndexed { n, line ->
                Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Field(line, LIMITS.LINE, { lists[k][n] = it }, store::toastOnce, "", Modifier.weight(1f), accent = accent, label = "$heading ${n + 1}")
                    Box(
                        Modifier.padding(start = 6.dp).size(44.dp).clip(CircleShape).semantics { contentDescription = "Remove $heading ${n + 1}" }
                            .clickable { lists[k].removeAt(n) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(IconName.X, color = Mut, size = 16.dp) }
                }
            }
            BasicText(
                "+ Add a line",
                Modifier.heightIn(min = 44.dp).semantics { contentDescription = "Add a line to $heading" }.clickable { lists[k].add("") }.padding(vertical = 12.dp),
                style = txt(14, FontWeight.SemiBold, accent, align = TextAlign.Start),
            )
        }
        Toggle("Show on Home", onHome, ::toggleHome, Modifier.padding(top = 8.dp), color = accent)
        BasicText(
            if (confirming) "Archive ${i.name}? Its streak is kept." else "Archive identity",
            Modifier.padding(top = 14.dp).fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(Card2)
                .clickable { if (confirming) archive() else confirming = true }.padding(horizontal = 16.dp, vertical = 14.dp),
            style = txt(15, FontWeight.SemiBold, Danger, align = TextAlign.Start),
        )
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", store::closeSheet, Modifier.weight(1f))
            SolidButton("Save", ::save, Modifier.weight(1f), enabled = name.isNotBlank())
        }
    }
}
