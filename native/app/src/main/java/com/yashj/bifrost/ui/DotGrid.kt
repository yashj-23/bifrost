package com.yashj.bifrost.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.domain.DayLevel

/**
 * The streak grid (web DotGrid.tsx, .mg / .hcal): 7 to a row, one cell per day in 5 shades of the colour, the last
 * (today) ringed. One Canvas, so a grid of 35 days is one draw.
 */
@Composable
fun DotGrid(
    days: List<DayLevel>, color: Color, min: Int, modifier: Modifier = Modifier, gap: Dp = 2.5.dp, radius: Dp = 2.5.dp, ringToday: Boolean = false,
    /** Each day as its growth glyph instead of a shaded dot (settings.streakMode = flowers); faint before the start. */
    flowers: Boolean = false,
) {
    val rows = (days.size + 6) / 7
    val kept = days.count { !it.beforeStart && it.active && it.level >= min }
    Canvas(modifier.aspectRatio(7f / rows).semantics { contentDescription = "$kept of ${days.size} days" }) {
        val g = gap.toPx()
        val cell = (size.width - 6 * g) / 7
        val r = CornerRadius(radius.toPx())
        for ((i, d) in days.withIndex()) {
            val o = Offset((i % 7) * (cell + g), (i / 7) * (cell + g))
            if (flowers) {
                val f = faint(d)
                glyph(if (f) 0 else d.level, color, o, cell, if (f) .45f else 1f)
                if (ringToday && i == days.lastIndex) drawRoundRect(Ink, o - Offset(1.5f, 1.5f), Size(cell + 3f, cell + 3f), r, style = Stroke(1.5.dp.toPx()))
                continue
            }
            val c = when {
                faint(d) || d.level == 0 -> Off
                d.level == 1 -> color.copy(alpha = .28f)
                d.level == 2 -> color.copy(alpha = .5f)
                d.level == 3 -> color.copy(alpha = .75f)
                else -> color
            }
            drawRoundRect(c, o, Size(cell, cell), r)
            if (ringToday && i == days.lastIndex) drawRoundRect(Ink, o - Offset(1.5f, 1.5f), Size(cell + 3f, cell + 3f), r, style = Stroke(1.5.dp.toPx()))
        }
    }
}
