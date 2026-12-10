package com.yashj.bifrost.screens.todo

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.txt

/**
 * One step (or routine) row (web StepRow.tsx): a tap ticks it; a long press opens its menu when `onMenu` is given.
 * `tag` is a small label above the text ("from past you").
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StepRow(text: String, on: Boolean, color: Color, onToggle: () -> Unit, onMenu: (() -> Unit)? = null, tag: String? = null) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(22.dp)).background(Card)
            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(22.dp))
            .semantics { role = Role.Checkbox; stateDescription = if (on) "Done" else "Not done" }
            .combinedClickable(onClick = onToggle, onLongClick = onMenu, onLongClickLabel = if (onMenu != null) "Step menu" else null)
            .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).then(if (on) Modifier.background(color) else Modifier.border(2.dp, Color(0x45FFFFFF), CircleShape)),
            contentAlignment = Alignment.Center,
        ) { if (on) Icon(IconName.Check, Color.White, 16.dp) }
        Column(Modifier.weight(1f)) {
            if (tag != null) BasicText(tag, Modifier.padding(bottom = 2.dp), style = txt(11.5f, FontWeight.Bold, color, align = androidx.compose.ui.text.style.TextAlign.Start))
            BasicText(
                text,
                style = txt(16, color = if (on) Mut else Color.White, align = androidx.compose.ui.text.style.TextAlign.Start)
                    .merge(TextStyle(textDecoration = if (on) TextDecoration.LineThrough else null)),
            )
        }
    }
}
