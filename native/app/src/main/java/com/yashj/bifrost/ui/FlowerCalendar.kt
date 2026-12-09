package com.yashj.bifrost.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yashj.bifrost.domain.DayKey
import com.yashj.bifrost.domain.DayLevel
import com.yashj.bifrost.domain.weekday
import java.time.LocalDate

private val WD = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val MON = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val HEAD = listOf("M", "T", "W", "T", "F", "S", "S")

/** "Thu 26 Nov". */
fun shortDate(day: DayKey): String = LocalDate.parse(day).let { "${WD[weekday(day)]} ${it.dayOfMonth} ${MON[it.monthValue - 1]}" }

/** Before the start, or a routine's day off: drawn as a faint grey flower. */
fun faint(d: DayLevel) = d.beforeStart || !d.active

/** "Thu 26 Nov · 3 · bud", "… · not started", "… · day off", "… · 0 · Slipped". */
fun dayLabel(d: DayLevel): String =
    "${shortDate(d.day)} · ${if (d.beforeStart) "not started" else if (!d.active) "day off" else if (d.level == 0) "0 · Slipped" else GROW[d.level]}"

private val GAP = 4.dp

/**
 * The month of flowers (web FlowerCalendar.tsx): weekday letters, then one cell per day, Monday first, today ringed.
 * Empty days are grey flowers; days before the start and a routine's days off are faint. It is one Canvas (no
 * composable per day), so a tick redraws only this picture. `big`: the big streak page's larger cells, tappable.
 * `onToday` reports today's cell in root pixels (for the tick's burst).
 */
@Composable
fun FlowerCalendar(
    days: List<DayLevel>, color: Color, today: DayKey, modifier: Modifier = Modifier, big: Boolean = false,
    onDay: ((DayLevel) -> Unit)? = null, onToday: ((Offset) -> Unit)? = null,
) {
    val lead = if (days.isEmpty()) 0 else (weekday(days[0].day) + 6) % 7
    val rows = (lead + days.size + 6) / 7
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val numStyle = TextStyle(fontFamily = Geist, fontSize = (if (big) 10.5f else 9.5f).sp, color = Mut)
    val headStyle = TextStyle(fontFamily = Geist, fontSize = 11.sp, color = Mut, fontWeight = FontWeight.Medium)
    val nums = remember(days, big) { days.map { measurer.measure(LocalDate.parse(it.day).dayOfMonth.toString(), numStyle) } }
    val heads = remember { HEAD.map { measurer.measure(it, headStyle) } }
    val tap = rememberUpdatedState(onDay)
    val labels = remember(days) { days.joinToString(", ", transform = ::dayLabel) }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val g = with(density) { GAP.toPx() }
        val w = with(density) { maxWidth.toPx() }
        val cellW = (w - 6 * g) / 7
        val side = minOf(cellW, with(density) { (if (big) 34.dp else 30.dp).toPx() })
        val numH = nums.firstOrNull()?.size?.height?.toFloat() ?: 0f
        val headH = heads[0].size.height + g
        val cellH = with(density) { 3.dp.toPx() } + side + numH + with(density) { 2.dp.toPx() }
        fun cell(i: Int): Rect { // i: index into days
            val k = lead + i
            return Rect(Offset((k % 7) * (cellW + g), headH + (k / 7) * (cellH + g)), Size(cellW, cellH))
        }
        val height = with(density) { (headH + rows * cellH + (rows - 1).coerceAtLeast(0) * g).toDp() }
        Canvas(
            Modifier.fillMaxWidth().height(height)
                .semantics { contentDescription = "Last ${days.size} days"; stateDescription = labels }
                .then(if (onToday == null) Modifier else Modifier.onGloballyPositioned { c ->
                    val i = days.indexOfFirst { it.day == today }
                    if (i >= 0) onToday(c.positionInRoot() + cell(i).center)
                })
                .then(if (onDay == null) Modifier else Modifier.pointerInput(days) {
                    detectTapGestures { p -> days.indices.firstOrNull { cell(it).contains(p) }?.let { tap.value?.invoke(days[it]) } }
                })
                .cached(),
        ) {
            for ((x, h) in heads.withIndex()) drawText(h, topLeft = Offset(x * (cellW + g) + (cellW - h.size.width) / 2, 0f))
            for ((i, d) in days.withIndex()) {
                val r = cell(i)
                val f = faint(d)
                if (d.day == today) {
                    if (big) drawRoundRect(color.copy(alpha = .14f), r.topLeft, r.size, CornerRadius(12.dp.toPx()))
                    drawRoundRect(if (big) color else Ink, r.topLeft, r.size, CornerRadius((if (big) 12 else 10).dp.toPx()), style = Stroke(1.5.dp.toPx()))
                }
                glyph(if (f) 0 else d.level, color, Offset(r.left + (cellW - side) / 2, r.top + 2.dp.toPx()), side, if (f) .45f else 1f)
                val n = nums[i]
                drawText(n, topLeft = Offset(r.left + (cellW - n.size.width) / 2, r.top + 3.dp.toPx() + side), alpha = if (f) .6f else 1f)
            }
        }
    }
}
