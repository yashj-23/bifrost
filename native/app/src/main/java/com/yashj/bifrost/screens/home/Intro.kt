package com.yashj.bifrost.screens.home

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yashj.bifrost.ui.Bg
import com.yashj.bifrost.ui.Geist
import com.yashj.bifrost.ui.txt

/**
 * The app-open intro (N4 Task 4, Yash's pick I1 Bridge, refined): five soft rainbow bands draw themselves
 * one after another with a light at the tip, "Bifrost" rises under them with a sheen, then the word flies
 * up into Home's own title while the dark lifts and the cards rise. Once per app start; a tap skips it.
 * Everything reads the one clock [t] (ms) inside layer and draw blocks, so no frame recomposes.
 */
const val INTRO_MS = 1500

/** The title's colours (HomeScreen) and the bridge's bands, outer to inner. */
private val TitleColors = listOf(Color(0xFFB4A0FF), Color(0xFF7DD3FC), Color(0xFF86EFAC))
private val Bands = listOf(Color(0xFFC4B5FD), Color(0xFF93C5FD), Color(0xFF5EEAD4), Color(0xFFFDE68A), Color(0xFFF9A8D4))
private val Out = CubicBezierEasing(.22f, 1f, .36f, 1f)
private val InOut = CubicBezierEasing(.65f, 0f, .35f, 1f)

/** 0..1 progress of a step that starts at [from] ms and lasts [ms], eased. */
internal fun step(t: Float, from: Int, ms: Int, ease: CubicBezierEasing = Out): Float =
    ease.transform(((t - from) / ms).coerceIn(0f, 1f))

/** How far card [i] of Home has risen at intro time [t]: 0 = still below, 1 = in place. */
fun cardIn(t: Float, i: Int): Float = step(t, 1100 + i * 60, 400)

@Composable
fun Intro(t: () -> Float, onSkip: () -> Unit) {
    val density = LocalDensity.current
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .testTag("intro")
            .semantics { contentDescription = "Bifrost" }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Skip", onClick = onSkip),
    ) {
        val h = constraints.maxHeight.toFloat()
        // The dark that lifts to show Home.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - step(t(), 1080, 400, InOut) }.background(Bg))

        // The bridge: bands drawn as half rings, each starting 45 ms after the one outside it.
        Canvas(
            Modifier.align(Alignment.TopCenter).offset(y = with(density) { (h * .40f).toDp() } - 70.dp).size(240.dp, 130.dp)
                .graphicsLayer {
                    val lift = step(t(), 820, 380)
                    translationY = -28.dp.toPx() * lift
                    alpha = 1f - lift
                },
        ) {
            val now = t()
            val w = 5.dp.toPx(); val gap = 7.5.dp.toPx()
            val outer = size.width / 2 - w
            Bands.forEachIndexed { i, c ->
                val p = step(now, i * 45, 560)
                if (p <= 0f) return@forEachIndexed
                val r = outer - i * gap
                val tl = Offset(size.width / 2 - r, size.height - w / 2 - r)
                // A wide faint stroke under the band gives it a glow without a blur.
                drawArc(c.copy(alpha = .16f), 180f, 180f * p, false, tl, Size(r * 2, r * 2), style = Stroke(w * 3.2f, cap = StrokeCap.Round))
                drawArc(c, 180f, 180f * p, false, tl, Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round))
                if (i == 0 && p < 1f) {
                    // The light at the tip of the outer band while it draws.
                    val a = Math.toRadians(180.0 + 180.0 * p)
                    val tip = Offset(size.width / 2 + r * Math.cos(a).toFloat(), size.height - w / 2 + r * Math.sin(a).toFloat())
                    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .9f), Color.Transparent), tip, w * 2.6f), w * 2.6f, tip)
                }
            }
        }

        // "Bifrost", laid out exactly where Home's title sits, then moved to the centre until it flies home.
        var homeY by remember { mutableFloatStateOf(0f) }
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp).padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(" ", style = txt(12))
            // Measured outside the moving layer, so the spot is where Home's title really is.
            Box(Modifier.onGloballyPositioned { homeY = it.boundsInRoot().top }) {
            BasicText(
                "Bifrost",
                Modifier.graphicsLayer {
                        val now = t()
                        val fly = step(now, 820, 480, InOut)
                        val start = h * .46f - homeY
                        translationY = start * (1f - fly) + 8.dp.toPx() * (1f - step(now, 200, 450))
                        val s = 1.3f - .3f * fly
                        scaleX = s; scaleY = s
                        alpha = step(now, 200, 450)
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        // A light sweep across the letters, kept inside them.
                        val p = step(t(), 300, 800, InOut)
                        if (p > 0f && p < 1f) {
                            val x = -size.width * .4f + size.width * 1.8f * p
                            drawRect(
                                Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = .75f), Color.Transparent), Offset(x - size.width * .25f, 0f), Offset(x + size.width * .25f, size.height)),
                                blendMode = BlendMode.SrcAtop,
                            )
                        }
                    },
                style = TextStyle(fontFamily = Geist, fontSize = 26.sp, fontWeight = FontWeight.Bold, brush = Brush.horizontalGradient(TitleColors)),
            )
            }
        }
    }
}
