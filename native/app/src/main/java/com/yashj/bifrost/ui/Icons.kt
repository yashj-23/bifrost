package com.yashj.bifrost.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class IconName { Plus, Check, Back, Arrow, Cam, X, Pen, Play }

/** The few line icons the kit needs (web Icon.tsx: 24-unit box, 2.2 stroke, round ends). */
@Composable
fun Icon(name: IconName, color: Color = Ink, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 24f
        fun p(vararg xy: Float) = Path().apply { moveTo(xy[0] * u, xy[1] * u); for (i in 2 until xy.size step 2) lineTo(xy[i] * u, xy[i + 1] * u) }
        val stroke = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (name) {
            IconName.Plus -> { drawLine(color, Offset(12 * u, 5 * u), Offset(12 * u, 19 * u), 2.2f * u, StrokeCap.Round); drawLine(color, Offset(5 * u, 12 * u), Offset(19 * u, 12 * u), 2.2f * u, StrokeCap.Round) }
            IconName.Check -> drawPath(p(5f, 12.5f, 10f, 17.5f, 19f, 7f), color, style = stroke)
            IconName.Back -> drawPath(p(15f, 5f, 8f, 12f, 15f, 19f), color, style = stroke)
            IconName.Arrow -> { drawPath(p(5f, 12f, 19f, 12f), color, style = stroke); drawPath(p(13f, 6f, 19f, 12f, 13f, 18f), color, style = stroke) }
            IconName.Cam -> {
                drawRoundRect(color, Offset(3 * u, 7 * u), androidx.compose.ui.geometry.Size(18 * u, 12 * u), androidx.compose.ui.geometry.CornerRadius(2.5f * u), style = stroke)
                drawPath(p(8.5f, 7f, 10f, 4.5f, 14f, 4.5f, 15.5f, 7f), color, style = stroke)
                drawCircle(color, 3.4f * u, Offset(12 * u, 13 * u), style = stroke)
            }
            IconName.Pen -> { drawPath(p(4f, 20f, 4.5f, 16f, 15.5f, 5f, 19f, 8.5f, 8f, 19.5f, 4f, 20f), color, style = stroke); drawPath(p(13f, 7.5f, 16.5f, 11f), color, style = stroke) }
            IconName.Play -> drawPath(p(8f, 5.5f, 18.5f, 12f, 8f, 18.5f).apply { close() }, color, style = stroke)
            IconName.X -> { drawLine(color, Offset(6 * u, 6 * u), Offset(18 * u, 18 * u), 2.2f * u, StrokeCap.Round); drawLine(color, Offset(18 * u, 6 * u), Offset(6 * u, 18 * u), 2.2f * u, StrokeCap.Round) }
        }
    }
}
