package com.yashj.bifrost.screens.streaks

import com.yashj.bifrost.nav.collectShown
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.DayKey
import com.yashj.bifrost.domain.DayLevel
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.StreakMode
import com.yashj.bifrost.domain.activeToday
import com.yashj.bifrost.domain.allIdentityDays
import com.yashj.bifrost.domain.clearTicks
import com.yashj.bifrost.domain.fillTicks
import com.yashj.bifrost.domain.identityDays
import com.yashj.bifrost.domain.isTicked
import com.yashj.bifrost.domain.routineDays
import com.yashj.bifrost.domain.streakStats
import com.yashj.bifrost.domain.ticksOf
import com.yashj.bifrost.domain.toggleRoutine
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.nav.Streak
import com.yashj.bifrost.nav.ghost
import com.yashj.bifrost.nav.navKey
import com.yashj.bifrost.nav.track
import com.yashj.bifrost.nav.opensFrom
import com.yashj.bifrost.screens.PageFrame
import com.yashj.bifrost.screens.home.lookOf
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.DotGrid
import com.yashj.bifrost.ui.GROW
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.LocalBursts
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.SwipeTabs
import com.yashj.bifrost.ui.cached
import com.yashj.bifrost.ui.glyph
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.mix
import com.yashj.bifrost.ui.txt
import java.time.ZoneId

private val LEGEND_COLOR = Color(0xFFEC4899)

/** One streak card: an identity (Check in fills all 4 ticks) or a routine (Check in ticks today; none on a day off).
 *  Tapping "Checked in" undoes it, today only (Yash, N3 feedback 13). */
private class Row(val id: Id, val routine: Boolean, val name: String, val color: Color, val days: List<DayLevel>, val done: Boolean, val off: Boolean, val check: (AppState, DayKey) -> AppState)

private fun rows(s: AppState, today: DayKey, zone: ZoneId): List<Row> =
    s.identities.filter { !it.archived }.sortedBy { it.order }.map { i ->
        Row(i.id, false, i.name, hex(i.color), identityDays(s, i.id, today, zone), ticksOf(s, i.id, today).all { it }, false) { st, t ->
            if (ticksOf(st, i.id, t).all { it }) clearTicks(st, i.id, t) else fillTicks(st, i.id, t)
        }
    } + s.routines.filter { !it.archived }.sortedBy { it.order }.map { r ->
        Row(r.id, true, r.name, hex(r.color), routineDays(s, r.id, today, zone), isTicked(s, r.id, today), !activeToday(r, today)) { st, t ->
            toggleRoutine(st, r.id, t)
        }
    }

/** "Day 12 · best 18 · 27 of last 35" for the first Home identity (or the first identity). */
internal fun headline(s: AppState, today: DayKey, zone: ZoneId): String {
    val live = s.identities.filter { !it.archived }.sortedBy { it.order }
    val top = live.firstOrNull { it.onHome } ?: live.firstOrNull() ?: return "Check in to start a streak"
    val min = s.settings.streakMinTicks
    val all = streakStats(allIdentityDays(s, top.id, today, zone), min, today)
    val last = streakStats(identityDays(s, top.id, today, zone, 35), min, today)
    return "Day ${all.current} · best ${all.best} · ${last.counted} of last 35"
}

/**
 * Streaks, level 2 (web StreaksSection.tsx): the top identity's Day / best / counted, the Dots ⇄ Flowers switch
 * (settings.streakMode), a grid card per identity then per routine with Check in, and the legend. A grid opens its
 * big page.
 */
@Composable
fun StreaksSection(store: AppStore, nav: Nav) {
    val s by store.state.collectShown()
    val today by store.today.collectShown()
    val zone = store.zone()
    val list = remember(s, today) { rows(s, today, zone) }
    val bursts = LocalBursts.current

    fun choose(m: StreakMode) {
        if (m == store.state.value.settings.streakMode) return // the live value (see TodoSection.choose)
        store.feel.play(Moment.Tap)
        store.act { st -> st.copy(settings = st.settings.copy(streakMode = m)) }
    }

    PageFrame(lookOf(SectionId.Streaks).a, headline(s, today, zone), "Streaks", onBack = { nav.pop() }) {
        SwipeTabs(listOf(StreakMode.Dots to "Dots", StreakMode.Flowers to "Flowers"), s.settings.streakMode, ::choose, "Show days as", "streakSides") { m ->
        val flowers = m == StreakMode.Flowers
        run {
        for (pair in list.chunked(2)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (r in pair) StreakCard(r, flowers, s.settings.streakMinTicks, nav, Modifier.weight(1f)) { at ->
                    store.act(important = true) { st -> r.check(st, today) }
                    if (r.done) store.feel.play(Moment.Tap) else {
                        store.feel.play(Moment.Done)
                        at?.let { bursts.fire(it, r.color) }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (flowers) {
            FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
                GROW.forEachIndexed { l, g ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.padding(end = 3.dp).size(20.dp)) { glyph(l, LEGEND_COLOR, Offset.Zero, size.width) }
                        BasicText(g, style = txt(12.5f, color = Mut))
                    }
                }
            }
        } else {
            BasicText("Brighter = more ticks · grey = slipped, never red", Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), style = txt(12.5f, color = Mut))
        }
        BasicText("Tap a grid to open it big.", Modifier.fillMaxWidth().padding(top = 6.dp), style = txt(14, color = Mut))
        }
        }
    }
}

@Composable
private fun StreakCard(r: Row, flowers: Boolean, min: Int, nav: Nav, modifier: Modifier, onCheck: (Offset?) -> Unit) {
    val route = Streak(r.id, r.routine)
    val key = navKey(route)
    var todayAt by remember { mutableStateOf<Offset?>(null) }
    // Under a page the level is still drawn, unseen: the breath would re-render it every frame (Shown.kt).
    val hidden = com.yashj.bifrost.nav.LocalHidden.current.value
    // The whole card is the tracked, ghosted picture, so the shine going back covers title, grid and Check in (N5).
    // Only from the page in view: the other Dots/Flowers page shows the same cards under the same keys (N8 review).
    val active = com.yashj.bifrost.ui.LocalTabActive.current
    Column(
        (if (active) modifier.track(nav, key, r.color, mix(r.color, Color.White, .4f)).ghost(nav, key) else modifier).cached()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.radialGradient(listOf(r.color.copy(alpha = .32f), Color.Transparent), radius = 420f, center = Offset(200f, 0f)))
            .background(Card.copy(alpha = .9f))
            .border(1.dp, r.color.copy(alpha = .3f), RoundedCornerShape(26.dp))
            .padding(start = 12.dp, top = 14.dp, end = 12.dp, bottom = 12.dp),
    ) {
        Column(
            // Only the title and grid open the page (and build it on a press): not Check in.
            (if (active) Modifier.opensFrom(nav, key, route) else Modifier).clearAndSetSemantics { contentDescription = "Open ${r.name}"; role = Role.Button; onClick { nav.push(route, key); true } }
                .clickable { nav.push(route, key) },
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(r.name, Modifier.weight(1f), style = txt(14, FontWeight.SemiBold, align = TextAlign.Start), maxLines = 1)
                Icon(IconName.Arrow, color = Mut, size = 16.dp)
            }
            DotGrid(
                r.days, r.color, min, Modifier.fillMaxWidth().onGloballyPositioned { c ->
                    // Today is the last cell: the burst starts there.
                    val b = c.boundsInRoot(); val n = r.days.size; val cell = b.width / 7
                    todayAt = Offset(b.left + ((n - 1) % 7 + .5f) * cell, b.top + ((n - 1) / 7 + .5f) * cell)
                },
                flowers = flowers, breathe = !nav.reduced && !hidden,
            )
        }
        val shape = RoundedCornerShape(22.dp)
        val base = Modifier.padding(top = 10.dp).fillMaxWidth().heightIn(min = 44.dp).clip(shape)
        if (r.off) {
            Box(base.background(Color(0x0AFFFFFF)).clearAndSetSemantics { contentDescription = "Day off ${r.name}" }, contentAlignment = Alignment.Center) {
                BasicText("Day off", style = txt(14, FontWeight.SemiBold, Mut))
            }
        } else {
            val label = if (r.done) "Checked in" else "Check in"
            Box(
                base.background(if (r.done) r.color else r.color.copy(alpha = .28f))
                    .clearAndSetSemantics { contentDescription = "$label ${r.name}"; role = Role.Button; onClick { onCheck(todayAt); true } }
                    .clickable { onCheck(todayAt) },
                contentAlignment = Alignment.Center,
            ) { BasicText(label, style = txt(14, FontWeight.Bold)) }
        }
    }
}
