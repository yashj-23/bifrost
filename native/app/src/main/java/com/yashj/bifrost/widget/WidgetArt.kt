package com.yashj.bifrost.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.yashj.bifrost.R
import com.yashj.bifrost.domain.WidgetModel

// N9: W1 drawn by the app itself, so it has the app's fonts and glow (a widget's own views can't). The board
// (design/boards/n9/widget.dc.html, W1) is a 132-unit square: everything below is in those units, scaled to the size.

private const val U = 132f
private const val PAD = 12f
private const val DOT = 9f
private const val DOT_GAP = 6f
private const val DOT_Y = 90f

/** Where dot `i`'s centre is, in pixels, on a widget `sizePx` wide. */
fun dotCenter(i: Int, sizePx: Int): PointF {
    val k = sizePx / U
    return PointF((PAD + DOT / 2 + i * (DOT + DOT_GAP)) * k, DOT_Y * k)
}

fun drawWidget(context: Context, m: WidgetModel, sizePx: Int): Bitmap {
    val b = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val c = Canvas(b)
    c.scale(sizePx / U, sizePx / U)
    val card = RectF(0.5f, 0.5f, U - 0.5f, U - 0.5f)
    val shape = Path().apply { addRoundRect(card, 24f, 24f, Path.Direction.CW) }

    // Background: near-black at 94 %, violet light from the top-left.
    c.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF00D0D13.toInt() })
    c.save()
    c.clipPath(shape)
    c.scale(1f, 0.66f, 33f, 0f) // the board's light is an ellipse, 90 % wide and 60 % tall
    c.drawCircle(33f, 0f, 119f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(33f, 0f, 119f, intArrayOf(0x338B5CF6, 0x008B5CF6), floatArrayOf(0f, 0.7f), Shader.TileMode.CLAMP)
    })
    c.restore()
    c.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = 0x14FFFFFF })

    val doto = Typeface.create(context.resources.getFont(R.font.doto), 900, false)
    val geist = context.resources.getFont(R.font.geist)

    // The day count, with its violet glow.
    val num = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = doto; textSize = 46f; color = Color.WHITE
        setShadowLayer(14f, 0f, 0f, 0x8CA78BFA.toInt())
    }
    c.drawText(m.dayN.toString(), PAD, lineBaseline(num, PAD, 46f), num)

    val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = geist; textSize = 11f; color = 0xFFA3A5AF.toInt() }
    c.drawText("days going", PAD, lineBaseline(small, PAD + 48f, 14f), small)

    // One dot per Home identity: a ring until it counts today, then filled with a glow.
    m.dots.forEachIndexed { i, d ->
        val col = runCatching { Color.parseColor(d.color) }.getOrDefault(Color.WHITE)
        val x = PAD + DOT / 2 + i * (DOT + DOT_GAP)
        if (d.counted) {
            c.drawCircle(x, DOT_Y, DOT / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = col; setShadowLayer(7f, 0f, 0f, (col and 0x00FFFFFF) or (0xA6 shl 24))
            })
        } else {
            c.drawCircle(x, DOT_Y, DOT / 2 - 0.75f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f; color = col })
        }
    }

    val nudge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(geist, 600, false); textSize = 11f
        color = when { m.dots.isEmpty() -> 0xFFA3A5AF.toInt(); m.done -> 0xFF86EFAC.toInt(); else -> 0xFFFB7185.toInt() }
    }
    c.drawText(m.line, PAD, lineBaseline(nudge, 104f, 14f), nudge)
    return b
}

/** The baseline that centres one line of `p` in a box `height` tall starting at `top`. */
private fun lineBaseline(p: Paint, top: Float, height: Float): Float {
    val fm = p.fontMetrics
    return top + (height - (fm.descent - fm.ascent)) / 2 - fm.ascent
}
