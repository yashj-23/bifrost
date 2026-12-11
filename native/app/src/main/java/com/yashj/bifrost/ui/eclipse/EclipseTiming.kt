package com.yashj.bifrost.ui.eclipse

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.sin

/** The F1 eclipse's timing and colours (STYLE-BIBLE "Native N8"; prototype design/boards/n8/note-4.html, mode 11). */
object EclipseTiming {
    private fun ss(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }

    /**
     * How strong the eclipse is behind the note: full while holding, easing as the note opens ([m] .5 → 1) to about
     * 42 %, where it keeps breathing ±6 % ([timeS] in seconds), so it never snaps away (Yash, round 4).
     */
    fun backdrop(m: Float, timeS: Float): Float { val rest = .42f + .06f * sin(.8f * timeS); return 1f + (rest - 1f) * ss(.5f, 1f, m) }

    /** The page's dimming: with the hold ([t] → 45 %), then with the note ([m] → 60 %). */
    fun dim(t: Float, m: Float): Float = maxOf(t * .45f, m * .6f)

    /** The two companions of the identity colour: hue +42°, and hue −28° mixed 25 % toward dark. */
    fun companions(c: Color): Pair<Color, Color> = turn(c, 42f) to lerp(turn(c, -28f), Color(0xFF0B0B10), .25f)

    private fun turn(c: Color, deg: Float): Color {
        val mx = maxOf(c.red, c.green, c.blue); val mn = minOf(c.red, c.green, c.blue); val d = mx - mn
        if (d == 0f) return c
        var h = when (mx) { c.red -> ((c.green - c.blue) / d).mod(6f); c.green -> (c.blue - c.red) / d + 2f; else -> (c.red - c.green) / d + 4f } * 60f
        h = (h + deg).mod(360f)
        val s = d / mx; val v = mx
        val f = h / 60f; val i = f.toInt() % 6; val r = f - f.toInt()
        val p = v * (1 - s); val q = v * (1 - s * r); val t = v * (1 - s * (1 - r))
        val (R, G, B) = when (i) { 0 -> Triple(v, t, p); 1 -> Triple(q, v, p); 2 -> Triple(p, v, t); 3 -> Triple(p, q, v); 4 -> Triple(t, p, v); else -> Triple(v, p, q) }
        return Color(R, G, B, c.alpha)
    }
}
