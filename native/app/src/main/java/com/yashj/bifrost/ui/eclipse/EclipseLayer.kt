package com.yashj.bifrost.ui.eclipse

import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
const val ECLIPSE_RES = .5f

/**
 * The F1 eclipse over the identity page (N8). [t] = hold progress, [m] = the note's opening, [center] = the ring's
 * centre in this layer's px. Runs a frame clock only while it is shown. API 33+ (RuntimeShader).
 */
@RequiresApi(33)
@Composable
fun EclipseLayer(t: Float, m: Float, center: Offset, photoRadiusDp: Float, color: Color, noteBox: FloatArray, trim: EclipseTrim = EclipseTrim()) {
    val shader = remember { RuntimeShader(ECLIPSE_AGSL) }
    val brush = remember(shader) { ShaderBrush(shader) }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { time = (it - start) / 1e9f }
    }
    val density = LocalDensity.current.density
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxSize().testTag("eclipse")
            // Measured small, drawn into an offscreen buffer of that size, then scaled up to the screen.
            .layout { me, c ->
                val w = (c.maxWidth * ECLIPSE_RES).toInt().coerceAtLeast(1); val h = (c.maxHeight * ECLIPSE_RES).toInt().coerceAtLeast(1)
                val pl = me.measure(Constraints.fixed(w, h))
                layout(c.maxWidth, c.maxHeight) {
                    pl.placeWithLayer(0, 0) {
                        scaleX = 1 / ECLIPSE_RES; scaleY = 1 / ECLIPSE_RES
                        transformOrigin = TransformOrigin(0f, 0f); compositingStrategy = CompositingStrategy.Offscreen
                    }
                }
            }
            .drawBehind {
                shader.setEclipse(EclipseFrame(size.width, size.height, density * ECLIPSE_RES, t, m, time, center * ECLIPSE_RES, photoRadiusDp, color, noteBox, trim))
                drawRect(brush)
            },
    )
}
