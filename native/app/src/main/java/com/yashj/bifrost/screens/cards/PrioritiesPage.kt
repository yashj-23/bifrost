package com.yashj.bifrost.screens.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.Area
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.addPriority
import com.yashj.bifrost.domain.movePriorityUp
import com.yashj.bifrost.domain.removePriority
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.screens.home.lookOf
import com.yashj.bifrost.ui.Bg
import com.yashj.bifrost.ui.Chip
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.TopBar
import com.yashj.bifrost.ui.cached
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.mix
import com.yashj.bifrost.ui.txt

data class PriorityRemove(val areaId: Id) : Sheet

/**
 * Priorities, level 3 (web PrioritiesPage.tsx): areas ranked top to bottom (To-do follows this order). Each row is
 * glass over a soft glow of its area's colour; #1 is the big one. ↑ moves a row up; tap a row to remove it; chips add
 * the areas not ranked yet. Rows are cached pictures; only the order animates.
 */
@Composable
fun PrioritiesPage(store: AppStore, nav: Nav) {
    val s by store.state.collectShown()
    val rows = remember(s) { s.priorities.mapNotNull { p -> s.areas.firstOrNull { it.id == p.areaId && !it.archived } } }
    val free = remember(s) { s.areas.filter { a -> !a.archived && s.priorities.none { it.areaId == a.id } } }
    val c = lookOf(SectionId.Overview).a
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(mix(c, Color(0xFF0B0B0E), .06f), Bg))).padding(horizontal = 16.dp)) {
        TopBar("Overview", "Priorities", onBack = { nav.pop() }, edge = 2.dp)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(rows.withIndex().toList(), key = { it.value.id }) { (i, a) ->
                PriorityRow(a, i, Modifier.animateItem(), onOpen = { store.feel.play(Moment.Open); store.openSheet(PriorityRemove(a.id)) }) {
                    store.act { movePriorityUp(it, a.id) }
                    store.feel.play(Moment.Tap)
                }
            }
            if (free.isNotEmpty()) item(key = "free") {
                FlowRow(Modifier.padding(top = 6.dp).animateItem(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (a in free) Chip("+ ${a.name}", false, { store.act { addPriority(it, a.id) }; store.feel.play(Moment.On) }, color = hex(a.color))
                }
            }
            item(key = "end") { Box(Modifier.heightIn(min = 80.dp)) }
        }
    }
}

@Composable
private fun PriorityRow(a: Area, i: Int, modifier: Modifier, onOpen: () -> Unit, onUp: () -> Unit) {
    val color = hex(a.color)
    val top = i == 0
    val dark = Color(0xFF0D0E12)
    val shape = RoundedCornerShape(26.dp)
    Box(modifier.fillMaxWidth()) {
        // PB "neon" (Yash, N4a picks): a bright colour fill clipped to the rounded row (nothing spills past its edge),
        // a full-colour outline and a white rank badge with the number in a deeper shade of the colour.
        Row(
            Modifier.fillMaxWidth().cached().clip(shape)
                .background(Brush.horizontalGradient(listOf(mix(color, dark, .62f), mix(color, dark, .26f))))
                .drawBehind {
                    // A soft light behind the badge, inside the row.
                    val c = Offset(if (top) 38.dp.toPx() else 32.dp.toPx(), size.height / 2)
                    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .22f), Color.Transparent), c, 46.dp.toPx()), 46.dp.toPx(), c)
                    drawLine(Color.White.copy(alpha = .25f), Offset(26.dp.toPx(), .5.dp.toPx()), Offset(size.width - 26.dp.toPx(), .5.dp.toPx()), 1.dp.toPx())
                }
                .border(1.5.dp, color, shape)
                .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.weight(1f).heightIn(min = if (top) 84.dp else 56.dp).clip(RoundedCornerShape(20.dp)).semantics(mergeDescendants = true) { contentDescription = "${i + 1}. ${a.name}" }
                    .clickable(onClick = onOpen).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val side = if (top) 46.dp else 34.dp
                Box(
                    Modifier.padding(end = 12.dp).size(side).clip(RoundedCornerShape(if (top) 15.dp else 12.dp)).background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("${i + 1}", style = txt(if (top) 22 else 16, FontWeight.ExtraBold, mix(color, Color.Black, .62f)).merge(TextStyle(fontFeatureSettings = "tnum")))
                }
                BasicText(a.name, style = txt(if (top) 22 else 17, FontWeight.Bold, align = TextAlign.Start))
            }
            if (i > 0) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Color(0x26FFFFFF)).semantics { contentDescription = "Move ${a.name} up" }.clickable(onClick = onUp),
                    contentAlignment = Alignment.Center,
                ) { Icon(IconName.Arrow, Color.White, modifier = Modifier.rotate(-90f)) }
            }
        }
    }
}

/** Tapping a row: "Remove it from the list?" Removing toasts "Priority removed" with Undo (back in its place). */
@Composable
fun PriorityRemoveSheet(store: AppStore, sheet: PriorityRemove) {
    val s = store.state.value
    val a = s.areas.firstOrNull { it.id == sheet.areaId } ?: return
    val rank = s.priorities.indexOfFirst { it.areaId == a.id } + 1
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = a.name) {
        BasicText("Priority $rank. Remove it from the list? Its steps stay in To-do.", Modifier.padding(bottom = 16.dp), style = txt(15, color = Mut, align = TextAlign.Start))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", store::closeSheet, Modifier.weight(1f))
            SolidButton("Remove", {
                store.closeSheet()
                store.feel.play(Moment.Off)
                store.actUndoable("Priority removed") { st ->
                    val at = st.priorities.indexOfFirst { it.areaId == a.id }
                    val p = st.priorities.getOrNull(at)
                    removePriority(st, a.id) to { later ->
                        if (p == null || later.priorities.any { it.areaId == a.id }) later
                        else later.copy(priorities = later.priorities.toMutableList().apply { add(at.coerceAtMost(size), p) })
                    }
                }
            }, Modifier.weight(1f))
        }
    }
}
