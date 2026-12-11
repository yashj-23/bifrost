package com.yashj.bifrost.ui.eclipse

import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints

/** The shader draws at this fraction of the screen's resolution, then is scaled up: it is all soft light. */
const val ECLIPSE_RES = .25f

/** Draw the shader on every Nth frame: while holding or opening, and once the note rests open. */
const val ECLIPSE_EVERY = 2
const val ECLIPSE_REST_EVERY = 4

/**
 * The F1 eclipse over the identity page (N8). [t] = hold progress, [m] = the note's opening, [center] = the ring's
 * centre in this layer's px. All three are read only while drawing. Runs a frame clock only while it is shown. API 33+ (RuntimeShader).
 */
@RequiresApi(33)
@Composable
fun EclipseLayer(t: () -> Float, m: () -> Float, center: () -> Offset, photoRadiusDp: Float, color: Color, noteBox: FloatArray, trim: EclipseTrim = EclipseTrim()) {
    val shader = remember { RuntimeShader(ECLIPSE_AGSL) }
    val brush = remember(shader) { ShaderBrush(shader) }
    // The shader is redrawn every 2nd frame while held, every 4th once the note rests open: it is slow soft light,
    // and the M13's GPU cannot fill the screen with it 60 times a second (N8 phone check). Only this state is read
    // while drawing, so nothing else asks for a redraw.
    var frame by remember { mutableStateOf(Triple(0f, t(), m())) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        var k = 0
        while (true) withFrameNanos {
            val tt = t(); val mm = m()
            val every = if (mm >= 1f && tt >= 1f) ECLIPSE_REST_EVERY else ECLIPSE_EVERY
            if (k++ % every == 0) frame = Triple((it - start) / 1e9f, tt, mm)
        }
    }
    val density = LocalDensity.current.density
    val res = ECLIPSE_RES
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxSize().testTag("eclipse")
            // Measured small, drawn into an offscreen buffer of that size, then scaled up to the screen.
            .layout { me, c ->
                val w = (c.maxWidth * res).toInt().coerceAtLeast(1); val h = (c.maxHeight * res).toInt().coerceAtLeast(1)
                val pl = me.measure(Constraints.fixed(w, h))
                layout(c.maxWidth, c.maxHeight) {
                    pl.placeWithLayer(0, 0) {
                        scaleX = 1 / res; scaleY = 1 / res
                        transformOrigin = TransformOrigin(0f, 0f); compositingStrategy = CompositingStrategy.Offscreen
                    }
                }
            }
            .drawBehind {
                val (time, tt, mm) = frame
                shader.setEclipse(EclipseFrame(size.width, size.height, density * res, tt, mm, time, center() * res, photoRadiusDp, color, noteBox, trim))
                drawRect(brush)
            },
    )
}
