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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.editCard
import com.yashj.bifrost.domain.removeCardWithUndo
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.hex

internal val Danger = Color(0xFFFF6B6B)

/** A card's sheet (web CardSheet.tsx): edit its whole text, or delete it with Undo. */
@Composable
fun CardSheet(store: AppStore, sheet: CardEdit) {
    val s = store.state.value
    val card = remember { s.cards.firstOrNull { it.id == sheet.id } } ?: return
    val color = s.folders.firstOrNull { it.id == card.folderId }?.color?.let(::hex) ?: Color.White
    var value by remember { mutableStateOf(card.text) }
    fun save() {
        store.act(important = true) { editCard(it, card.id, value) }
        store.closeSheet()
    }
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "Card") {
        Field(value, LIMITS.CARD, { value = it }, store::toastOnce, "Card", accent = color, lines = 4, label = "Card text")
        GhostButton("Delete card", {
            store.closeSheet()
            store.feel.play(Moment.Off)
            store.actUndoable("Card deleted") { removeCardWithUndo(it, card.id) }
        }, Modifier.fillMaxWidth().padding(top = 14.dp), color = Danger)
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", store::closeSheet, Modifier.weight(1f))
            SolidButton("Save", ::save, Modifier.weight(1f), enabled = value.isNotBlank())
        }
    }
}
