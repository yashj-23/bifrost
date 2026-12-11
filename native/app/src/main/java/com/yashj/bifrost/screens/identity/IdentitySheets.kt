package com.yashj.bifrost.screens.identity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.Identity
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.txt

/** Read every line of one tile's list (k: 0–3). */
data class IdentityRead(val id: Id, val k: Int) : Sheet

/** Edit an identity (Task 4). */
data class IdentityEdit(val id: Id) : Sheet

/**
 * The 5 lists, in order, with their headings (web EditIdentitySheet LISTS); the first 4 are the tiles'. Only those 4
 * are shown and edited (Yash, N5 feedback 4); the 5th ("Old emotions to drop") stays in the document as it is.
 */
val LISTS: List<Pair<String, (Identity) -> List<String>>> = listOf(
    "Thought cues" to { it.lists.thought },
    "Choices" to { it.lists.choice },
    "Behaviors" to { it.lists.behavior },
    "Feel instead" to { it.lists.feel },
    "Old emotions to drop" to { it.lists.drop },
)

/** How many of [LISTS] the edit sheet shows. */
const val SHOWN_LISTS = 4

/** A tile's whole list (web IdentityPage reading sheet), with Edit. */
@Composable
fun ReadListSheet(store: AppStore, sheet: IdentityRead) {
    val i = store.state.value.identities.firstOrNull { it.id == sheet.id } ?: return
    val (title, list) = LISTS[sheet.k]
    val lines = list(i).filter { it.isNotBlank() }
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = title) {
        if (lines.isEmpty()) BasicText("Nothing here yet.", style = txt(15, color = Mut, align = TextAlign.Start))
        for (l in lines) {
            BasicText(
                l, Modifier.padding(bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x0DFFFFFF)).padding(horizontal = 14.dp, vertical = 12.dp),
                style = txt(15, align = TextAlign.Start),
            )
        }
        SolidButton("Edit", { store.openSheet(IdentityEdit(sheet.id)) }, Modifier.fillMaxWidth().padding(top = 10.dp))
    }
}
