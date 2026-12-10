package com.yashj.bifrost.screens.todo

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.DUMP_COLORS
import com.yashj.bifrost.domain.DumpType
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.addDump
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.Chip
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt
import java.time.Instant

fun dumpColor(t: DumpType): Color = hex(DUMP_COLORS.getValue(t))

/** The brain dump's input (web DumpInput.tsx): "What's on your mind?" in the chosen type's colour, and the type chips. */
@Composable
fun DumpInput(store: AppStore, onAdded: () -> Unit = {}) {
    var text by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(DumpType.Task) }
    fun add() {
        if (text.isBlank()) return
        store.act { addDump(it, text, type, Instant.now()) }
        text = ""
        store.feel.play(Moment.On)
        onAdded()
    }
    Field(text, LIMITS.LINE, { text = it }, store::toastOnce, "What's on your mind?", accent = dumpColor(type), onSubmit = ::add, label = "Brain dump")
    FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (t in DumpType.entries) Chip(t.name, t == type, { if (t != type) { type = t; store.feel.play(Moment.Tap) } }, color = dumpColor(t))
    }
}

/** The Brain dump side of To-do (web DumpPane.tsx): get it out fast, then Sort it one item at a time. */
@Composable
internal fun DumpPane(store: AppStore, s: AppState) {
    val n = s.dump.size
    Spacer(Modifier.height(14.dp))
    DumpInput(store)
    if (n > 0) {
        Row(
            Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF3B82F6))
                .clickable { store.feel.play(Moment.Open); store.openSheet(SortIt) }.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(IconName.Arrow, Color.White)
            Column {
                BasicText("Sort it", style = txt(16, FontWeight.Bold, Color.White, TextAlign.Start))
                BasicText("$n ${if (n == 1) "item" else "items"} · about ${(n + 1) / 2} min", style = txt(13, color = Color(0xCCFFFFFF), align = TextAlign.Start))
            }
        }
    }
    Column(Modifier.padding(top = 14.dp)) {
        for (d in s.dump) key(d.id) {
            Row(
                Modifier.padding(bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TypeBadge(d.type)
                BasicText(d.text, Modifier.weight(1f), style = txt(15, align = TextAlign.Start))
            }
        }
        if (n == 0) BasicText("Empty. Your head is clear.", Modifier.fillMaxWidth().padding(30.dp), style = txt(14, color = Mut))
    }
}

@Composable
internal fun TypeBadge(t: DumpType) {
    val c = dumpColor(t)
    Row(Modifier.clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = .16f)).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(end = 5.dp).size(6.dp).clip(CircleShape).background(c))
        BasicText(t.name, style = txt(11.5f, FontWeight.Bold, c))
    }
}
