package com.yashj.bifrost.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

// The 5 growth stages of a day (web glyphs.svg.tsx, from prototype 2's <symbol>s), drawn on a 24-unit square:
// 0 an empty day (a grey flower), 1 a sprout, 2 two leaves, 3 a bud, 4 a full flower with a glow.

/** The stage names, by level (web GROW). */
val GROW = listOf("Slipped", "1 · sprout", "2 · leaves", "3 · bud", "4 · bloom")

private val Leaf = Color(0xFF4ADE80)
private val Leaf2 = Color(0xFF22C55E)
private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

private val L1 by lazy { path("M12 15.2c-3.8.2-5.4-2-5.4-4.6 3.1-.2 5.4 1.6 5.4 4.6z") }
private val L2a by lazy { path("M12 16.6c-3.8.2-5.4-2-5.4-4.6 3.1-.2 5.4 1.6 5.4 4.6z") }
private val L2b by lazy { path("M12 13.4c3.8.2 5.4-2 5.4-4.6-3.1-.2-5.4 1.6-5.4 4.6z") }
private val L3 by lazy { path("M12 18.6c-3.2.2-4.6-1.7-4.6-3.9 2.7-.2 4.6 1.3 4.6 3.9z") }
private val Bud by lazy { path("M12 3c-3 1.8-4.2 4.2-4.2 6.4 0 2.4 1.9 3.9 4.2 3.9s4.2-1.5 4.2-3.9C16.2 7.2 15 4.8 12 3z") }
private val Sepal by lazy { path("M8.3 10.8c1.1 2.1 2.4 2.6 3.7 2.6s2.6-.5 3.7-2.6c-1.3.6-2.4.9-3.7.9s-2.4-.3-3.7-.9z") }

private fun DrawScope.petals(cy: Float, rx: Float, ry: Float, c: Color) {
    for (k in 0 until 8) rotate(k * 45f, Offset(12f, 12f)) { drawOval(c, Offset(12f - rx, cy - ry), Size(2 * rx, 2 * ry)) }
}

private fun DrawScope.stem(y0: Float, y1: Float, w: Float, c: Color = Leaf) = drawLine(c, Offset(12f, y0), Offset(12f, y1), w, StrokeCap.Round)

private fun DrawScope.shadow(cy: Float, rx: Float, c: Color) = drawOval(c.copy(alpha = .35f), Offset(12f - rx, cy - 1.2f), Size(2 * rx, 2.4f))

/** One day's stage, `side` pixels square at `at`, in the identity's colour; `alpha` fades it (faint days). */
fun DrawScope.glyph(level: Int, color: Color, at: Offset, side: Float, alpha: Float = 1f) {
    translate(at.x, at.y) {
        scale(side / 24f, Offset.Zero) {
            when (level) {
                0 -> { petals(6.4f, 2.7f, 3.9f, Color.White.copy(alpha = .15f * alpha)); drawCircle(Color.White.copy(alpha = .2f * alpha), 2.8f, Offset(12f, 12f)) }
                1 -> { shadow(20f, 4f, color.copy(alpha = alpha)); stem(19.5f, 14f, 1.8f, Leaf.copy(alpha = alpha)); drawPath(L1, Leaf, alpha) }
                2 -> {
                    shadow(20.5f, 4.4f, color.copy(alpha = alpha)); stem(20f, 10f, 1.8f, Leaf.copy(alpha = alpha))
                    drawPath(L2a, Leaf, alpha); drawPath(L2b, Leaf2, alpha)
                }
                3 -> {
                    stem(21.5f, 12.5f, 1.7f, Leaf.copy(alpha = alpha)); drawPath(L3, Leaf, alpha); drawPath(Bud, color, alpha)
                    drawLine(Color.White.copy(alpha = .35f * alpha), Offset(12f, 5.5f), Offset(12f, 12.5f), 1f); drawPath(Sepal, Leaf2, alpha)
                }
                else -> {
                    drawCircle(color.copy(alpha = .2f * alpha), 11.5f, Offset(12f, 12f))
                    petals(5.6f, 3.1f, 4.4f, color.copy(alpha = alpha))
                    drawCircle(Color(0xFFFFC93C).copy(alpha = alpha), 3.4f, Offset(12f, 12f))
                    drawCircle(Color(0xFFB5462B).copy(alpha = alpha), 1.3f, Offset(12f, 12f))
                }
            }
        }
    }
}

