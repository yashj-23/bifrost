package com.yashj.bifrost.ui

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp

/**
 * A ring of `colors` around a rounded box, turned by `angle()` degrees and drawn with `alpha()` (Yash's M3+ pick:
 * the brain dump field's turning edge, and the sweep around a newly added item). Both are read while drawing, so an
 * animation only redraws the ring, never recomposes. Nothing is drawn while alpha is 0.
 */
fun Modifier.sweepRing(colors: List<Color>, radius: Dp, width: Dp, angle: () -> Float, alpha: () -> Float, stops: List<Float>? = null): Modifier =
    drawWithCache {
        val cx = size.width / 2; val cy = size.height / 2
        val shader = SweepGradient(cx, cy, colors.map { it.toArgb() }.toIntArray(), stops?.toFloatArray())
        val brush = ShaderBrush(shader)
        val m = Matrix()
        val w = width.toPx()
        val r = CornerRadius(radius.toPx() - w / 2)
        onDrawWithContent {
            drawContent()
            val a = alpha()
            if (a > 0f) {
                m.setRotate(angle(), cx, cy)
                shader.setLocalMatrix(m)
                drawRoundRect(brush, topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2), size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w), cornerRadius = r, style = Stroke(w), alpha = a)
            }
        }
    }
