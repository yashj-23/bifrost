package com.yashj.bifrost.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.domain.DayLevel

/** How long one breath of today's square takes, in and out. */
private const val BREATH_MS = 1300

/** A kept day: its square glows (G2). */
private fun glows(d: DayLevel, min: Int) = !d.beforeStart && d.active && d.level >= min && d.level > 0

/**
 * The streak grid (web DotGrid.tsx, .mg / .hcal): 7 to a row, one cell per day in 5 shades of the colour, the last
 * cells rounded in proportion to their size (Home's look at any size). One Canvas, so a grid of 35 days is one draw.
 */
@Composable
fun DotGrid(
    days: List<DayLevel>, color: Color, min: Int, modifier: Modifier = Modifier, gap: Dp = 2.5.dp,
    /** Each day as its growth glyph instead of a shaded dot (settings.streakMode = flowers); faint before the start. */
    flowers: Boolean = false,
    /** Today's square, when checked, breathes slowly (Yash's N5 pick G2). Off for reduced motion. */
    breathe: Boolean = false,
) {
    val rows = (days.size + 6) / 7
    val kept = days.count { !it.beforeStart && it.active && it.level >= min }
    val todayOn = breathe && !flowers && days.lastOrNull()?.let { glows(it, min) } == true
    // Read only while drawing, so the breath redraws one grid and recomposes nothing.
    val breath = if (todayOn) rememberInfiniteTransition(label = "breath").animateFloat(
        0f, 1f, infiniteRepeatable(tween(BREATH_MS, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath",
    ) else null
    // Its own layer when breathing, so a breath redraws the grid and not the card's whole picture.
    Canvas(modifier.aspectRatio(7f / rows).then(if (todayOn) Modifier.graphicsLayer() else Modifier).semantics { contentDescription = "$kept of ${days.size} days" }) {
        val g = gap.toPx()
        val cell = (size.width - 6 * g) / 7
        val r = CornerRadius(cell * .3f)
        // G2: a soft halo of the colour under each checked square, drawn first so no halo covers a neighbour.
        if (!flowers) for ((i, d) in days.withIndex()) {
            if (!glows(d, min)) continue
            val c = Offset((i % 7) * (cell + g) + cell / 2, (i / 7) * (cell + g) + cell / 2)
            val b = if (i == days.lastIndex && breath != null) breath.value else 0f
            val reach = cell * (1.05f + .25f * b)
            // Fainter for fewer ticks, so "brighter = more ticks" still holds.
            val k = d.level.coerceAtMost(4) / 4f
            drawCircle(Brush.radialGradient(0f to color.copy(alpha = (.55f + .2f * b) * k), .55f to color.copy(alpha = .18f * k), 1f to Color.Transparent, center = c, radius = reach), reach, c)
        }
        for ((i, d) in days.withIndex()) {
            val o = Offset((i % 7) * (cell + g), (i / 7) * (cell + g))
            if (flowers) {
                val f = faint(d)
                glyph(if (f) 0 else d.level, color, o, cell, if (f) .45f else 1f)
                continue
            }
            val c = when {
                faint(d) || d.level == 0 -> Off
                d.level == 1 -> color.copy(alpha = .28f)
                d.level == 2 -> color.copy(alpha = .5f)
                d.level == 3 -> color.copy(alpha = .75f)
                else -> color
            }
            if (glows(d, min)) {
                // A light core, brighter at the top: the square looks lit from inside (reference: the old web app).
                val core = Offset(o.x + cell / 2, o.y + cell * .35f)
                drawRoundRect(Brush.radialGradient(0f to mix(color, Color.White, .5f).copy(alpha = c.alpha), .7f to c, center = core, radius = cell * .75f), o, Size(cell, cell), r)
            } else drawRoundRect(c, o, Size(cell, cell), r)
        }
    }
}
