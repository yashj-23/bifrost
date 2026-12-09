package com.yashj.bifrost.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val PIECES = 16
private const val BURST_MS = 800
private val Gold = Color(0xFFFFC93C)

/** The confetti burst when something is done (web Burst.tsx): 16 pieces fly out of a point and fade. */
class Bursts {
    internal class One(val id: Long, val at: Offset, val color: Color, val dist: FloatArray, val spin: FloatArray)
    internal val live = mutableStateListOf<One>()
    private var next = 0L
    /** Off when Android's animations are off. */
    var reduced = false

    fun fire(at: Offset, color: Color) {
        if (reduced) return
        live += One(next++, at, color, FloatArray(PIECES) { 50f + Random.nextFloat() * 50f }, FloatArray(PIECES) { Random.nextFloat() * 300f })
    }
}

/** Draws the live bursts; put it once over the whole app. */
@Composable
fun BurstLayer(bursts: Bursts) {
    for (b in bursts.live) key(b.id) {
        val p = remember { Animatable(0f) }
        LaunchedEffect(Unit) { p.animateTo(1f, tween(BURST_MS, easing = E)); bursts.live.remove(b) }
        Canvas(Modifier.fillMaxSize()) {
            val v = p.value
            val px = 8.dp(density)
            for (i in 0 until PIECES) {
                val a = 2 * PI * i / PIECES
                val d = b.dist[i] * density * v
                val c = Offset(b.at.x + (cos(a) * d).toFloat(), b.at.y + (sin(a) * d).toFloat())
                rotate(b.spin[i] * v, c) {
                    scale(1f - .6f * v, c) {
                        drawRoundRect(if (i % 3 != 0) b.color else Gold, c - Offset(px / 2, px / 2), Size(px, px), CornerRadius(3 * density), alpha = 1f - v)
                    }
                }
            }
        }
    }
}

private fun Int.dp(density: Float) = this * density
