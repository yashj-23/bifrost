package com.yashj.bifrost.screens.streaks

import com.yashj.bifrost.nav.collectShown
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.allIdentityDays
import com.yashj.bifrost.domain.allRoutineDays
import com.yashj.bifrost.domain.identityDays
import com.yashj.bifrost.domain.perTickCounts
import com.yashj.bifrost.domain.routineDays
import com.yashj.bifrost.domain.streakStats
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.screens.identity.IdentityEdit
import com.yashj.bifrost.screens.identity.TICK_NAMES
import com.yashj.bifrost.screens.todo.RoutineEdit
import com.yashj.bifrost.ui.Bg
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.FlowerCalendar
import com.yashj.bifrost.ui.GROW
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.Off
import com.yashj.bifrost.ui.dayLabel
import com.yashj.bifrost.ui.glyph
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.mix
import com.yashj.bifrost.ui.num
import com.yashj.bifrost.ui.shortDate
import com.yashj.bifrost.ui.txt

private const val N = 31

/**
 * The big streak page, level 3 (web BigStreak.tsx): the glowing header with the huge streak number, best / of 31 days
 * / full blooms, Edit (the identity or routine sheet), the big month (tap a day for its label), which ticks were kept
 * (identities only) and how a day grows.
 */
@Composable
fun BigStreak(store: AppStore, nav: Nav, id: Id, isRoutine: Boolean) {
    val s by store.state.collectShown()
    val today by store.today.collectShown()
    val zone = store.zone()
    val identity = if (isRoutine) null else s.identities.firstOrNull { it.id == id }
    val routine = if (isRoutine) s.routines.firstOrNull { it.id == id } else null
    val name = identity?.name ?: routine?.name ?: return
    val color = hex(identity?.color ?: routine!!.color)
    val min = s.settings.streakMinTicks
    val days = remember(s, today) { if (isRoutine) routineDays(s, id, today, zone, N) else identityDays(s, id, today, zone, N) }
    val all = remember(s, today) { streakStats(if (isRoutine) allRoutineDays(s, id, today, zone) else allIdentityDays(s, id, today, zone), min, today) }
    val win = remember(days) { streakStats(days, min, today) }
    val bars = remember(s, today) { if (isRoutine) null else perTickCounts(s, id, today, zone, N) }

    Column(Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth().background(Brush.radialGradient(listOf(color.copy(alpha = .8f), Color.Transparent), center = Offset(540f, -120f), radius = 1100f))
                .statusBarsPadding().padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassButton("Back", IconName.Back) { nav.pop() }
                BasicText("Last $N days", Modifier.weight(1f), style = txt(12.5f, FontWeight.Medium, Color(0xC0FFFFFF)))
                GlassButton("Edit $name", IconName.Pen) { store.openSheet(if (isRoutine) RoutineEdit(id) else IdentityEdit(id)) }
            }
            BasicText(name, Modifier.padding(top = 22.dp), style = txt(28, FontWeight.Bold, align = TextAlign.Start))
            Row(
                Modifier.padding(top = 12.dp, bottom = 18.dp).clearAndSetSemantics { contentDescription = "${all.current} day streak" },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BasicText("${all.current}", style = num(96, FontWeight.Black, Color.White).copy(shadow = Shadow(color, blurRadius = 56f)))
                BasicText("day\nstreak", style = txt(15, FontWeight.Medium, Color(0xCCFFFFFF), TextAlign.Start))
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(22.dp)).background(Color(0x33202028)).border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(22.dp))) {
                listOf("${all.best}" to "best", "${win.counted}" to "of $N days", "${win.blooms}" to "full blooms").forEachIndexed { k, (v, l) ->
                    if (k > 0) Box(Modifier.width(1.dp).height(56.dp).background(Color(0x1CFFFFFF)).align(Alignment.CenterVertically))
                    Column(
                        Modifier.weight(1f).padding(top = 12.dp, bottom = 10.dp).clearAndSetSemantics { contentDescription = "$v $l" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BasicText(v, style = txt(24, FontWeight.Bold))
                        BasicText(l, style = txt(11.5f, color = Color(0xB0FFFFFF)))
                    }
                }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            Column(
                Modifier.clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(mix(color, Card, .16f), Card, Card)))
                    .border(1.dp, color.copy(alpha = .3f), RoundedCornerShape(28.dp)).padding(start = 12.dp, top = 16.dp, end = 12.dp, bottom = 14.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp)) {
                    BasicText("${shortDate(days[0].day).drop(4)} – ${shortDate(today).drop(4)}", Modifier.weight(1f), style = txt(16, FontWeight.Bold, align = TextAlign.Start))
                    BasicText("tap a day", style = txt(13, color = Mut))
                }
                FlowerCalendar(days, color, today, big = true, onDay = { store.toast(dayLabel(it)) })
            }
            if (bars != null) {
                Slab("Which ticks you kept")
                Column(
                    Modifier.clip(RoundedCornerShape(22.dp)).background(Card).border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(22.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TICK_NAMES.forEachIndexed { k, n -> TickBar(n, bars[k], color) }
                }
            }
            Slab("How a day grows")
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Card).border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(22.dp))
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GROW.forEachIndexed { l, g ->
                    Column(Modifier.width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF16161C))
                                .border(1.dp, if (l == 4) color.copy(alpha = .5f) else Color(0x14FFFFFF), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Canvas(Modifier.size(30.dp)) { glyph(l, color, Offset.Zero, size.width) } }
                        BasicText(g, Modifier.padding(top = 6.dp), style = txt(10.5f, color = Mut))
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun Slab(text: String) = BasicText(text, Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp), style = txt(13, FontWeight.SemiBold, Mut, TextAlign.Start))

/** One tick's row: its name, a bar for how many of the 31 days it was kept, and the count (web .bar2). */
@Composable
private fun TickBar(name: String, count: Int, color: Color) {
    Row(Modifier.clearAndSetSemantics { contentDescription = "$name: $count of $N days" }, verticalAlignment = Alignment.CenterVertically) {
        BasicText(name, Modifier.width(72.dp), style = txt(13.5f, align = TextAlign.Start))
        Box(Modifier.weight(1f).padding(horizontal = 10.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Off)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(count / N.toFloat()).clip(RoundedCornerShape(5.dp)).background(Brush.horizontalGradient(listOf(color.copy(alpha = .4f), color))))
        }
        BasicText("$count", Modifier.width(28.dp), style = txt(18, FontWeight.Bold, color, TextAlign.End))
    }
}

/** A round frosted button in the header (web .ib.glass). */
@Composable
private fun GlassButton(label: String, icon: IconName, size: Dp = 44.dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Color(0x59202028)).border(1.dp, Color(0x2EFFFFFF), CircleShape)
            .semantics { contentDescription = label }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon) }
}
