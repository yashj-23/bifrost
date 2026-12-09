package com.yashj.bifrost.spike

// The look, copied from the web app's CSS (PageCard.css, GlassFolder.css, tokens.css): glow cards and glass folders.
// Everything here is drawn by Android's RenderThread from display lists; the folder front is a real live blur.

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Bg = Color(0xFF060608)
val Ink = Color(0xFFF4F4F6)
val Ink2 = Color(0xFFD9DAE0)
val Mut = Color(0xFF8E8F99)

/** CSS color-mix(in srgb, a t%, b). */
fun mix(a: Color, b: Color, t: Float): Color =
    Color(b.red + (a.red - b.red) * t, b.green + (a.green - b.green) * t, b.blue + (a.blue - b.blue) * t, 1f)

fun txt(size: Int, weight: FontWeight = FontWeight.Normal, color: Color = Ink, align: TextAlign = TextAlign.Center) =
    TextStyle(fontSize = size.sp, fontWeight = weight, color = color, textAlign = align)

val CardShape = RoundedCornerShape(30.dp)

/**
 * Keeps what is drawn inside as one finished picture (a GPU layer) that is only redrawn when its content changes.
 * Fading, scaling or moving it then costs one texture draw, like Chrome's composited layers. Without it, Android
 * re-ran every gradient, shadow and blur on every frame of the zoom: 117 ms frames on the M13 (Mali-G52).
 */
fun Modifier.cached(): Modifier = if (Exp.off("nocache")) this else this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }

/** The press: the card dips a little while held, like `.pgc:active{transform:scale(.975)}`. */
@Composable
fun pressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    return animateFloatAsState(if (pressed) 0.975f else 1f, tween(250), label = "press").value
}

/** The light that pools on the ground under a card (.cw::before), drawn behind it. */
@Composable
fun Pool(a: Color, b: Color, modifier: Modifier) {
    if (Exp.off("nopool")) return
    Canvas(modifier) {
        val w = size.width * 1.16f
        val h = size.height * 0.62f + 64.dp.toPx()
        val left = -size.width * 0.08f
        val top = size.height + 62.dp.toPx() - h
        for ((c, x) in listOf(a to 0.33f, b to 0.67f)) {
            val center = Offset(left + w * x, top + h * 0.52f)
            scale(1f, (h * 0.46f) / (w * 0.36f), center) {
                drawCircle(
                    Brush.radialGradient(0f to c.copy(alpha = .55f), 0.45f to c.copy(alpha = .22f), 1f to Color.Transparent, center = center, radius = w * 0.36f),
                    radius = w * 0.36f, center = center,
                )
            }
        }
    }
}

/** The card face (.pgc.glow): a dark fill with 7% of its colour, light at the bottom, a rim that glows at the bottom. */
fun Modifier.glowFace(a: Color, b: Color): Modifier = this
    .then(if (Exp.off("noshadow")) Modifier else Modifier.shadow(28.dp, CardShape, ambientColor = a, spotColor = a))
    .clip(CardShape)
    .drawWithCache {
        val fill = Brush.verticalGradient(listOf(mix(a, Color(0xFF111116), .07f), Color(0xFF0E0E13)))
        val center = Offset(size.width / 2, size.height * 1.05f)
        val r = size.width * 0.9f
        val light = Brush.radialGradient(0f to a.copy(alpha = .26f), .75f to Color.Transparent, center = center, radius = r)
        onDrawBehind {
            drawRect(fill)
            scale(1f, (size.height * 0.55f) / r, center) { drawCircle(light, r, center) }
        }
    }
    .border(
        1.dp,
        Brush.verticalGradient(0f to Color(0x1CFFFFFF), .38f to Color(0x12FFFFFF), .7f to b.copy(alpha = .45f), 1f to a),
        CardShape,
    )

@Composable
fun GlowCard(
    a: Color, b: Color, minHeight: Dp, onClick: () -> Unit,
    face: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val s = pressScale(source)
    Box(Modifier.fillMaxWidth().graphicsLayer { scaleX = s; scaleY = s }) {
        Pool(a, b, Modifier.matchParentSize())
        Column(
            face.fillMaxWidth().heightIn(min = minHeight).glowFace(a, b)
                .clickable(source, indication = null, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

// ---- Glass folder (GlassFolder.css) ----

private val FolderFront = RoundedCornerShape(20.dp)

/** The three sheets peeking out of a folder: white, a light tint, and the folder's colour on top. */
@Composable
fun Papers(a: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = 92.dp.toPx()
        val r = CornerRadius(12.dp.toPx())
        fun sheet(x: Float, y: Float, width: Float, deg: Float, c: Color) {
            rotate(deg, Offset(x + width / 2, y + h / 2)) {
                drawRoundRect(Color(0x55000000), Offset(x, y + 2.dp.toPx()), Size(width, h), r)
                drawRoundRect(c, Offset(x, y), Size(width, h), r)
            }
        }
        sheet(.12f * w, 0f, .48f * w, -7f, Color(0xFFECECEF))
        sheet(.30f * w, (-6).dp.toPx(), .40f * w, -1f, mix(a, Color.White, .5f))
        sheet(.41f * w, 4.dp.toPx(), .48f * w, 6f, a)
    }
}

@Composable
fun GlassFolder(a: Color, count: String, name: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier, body: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    Column(modifier.clickable(source, indication = null, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(body.fillMaxWidth().height(132.dp)) {
            Papers(a, Modifier.matchParentSize())
            // The tab of the front.
            Box(
                Modifier.offset(y = 39.dp).width(70.dp).height(10.dp)
                    .background(mix(a, Color(0xFF1C1C1D), .18f), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
            )
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(84.dp)
                    .shadow(16.dp, FolderFront, ambientColor = a, spotColor = a)
                    .clip(FolderFront)
                    .background(Bg)
            ) {
                // The live frosted glass: the same papers, drawn again behind the front and blurred by the GPU.
                Papers(
                    a,
                    Modifier.fillMaxWidth().wrapContentHeight(Alignment.Bottom, unbounded = true).height(132.dp)
                        .then(if (Exp.off("noblur")) Modifier else Modifier.blur(10.dp, BlurredEdgeTreatment.Unbounded)),
                )
                Box(Modifier.fillMaxSize().background(Color(0x16FFFFFF)).border(1.dp, Color(0x14FFFFFF), FolderFront))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x38FFFFFF)))
                Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.size(16.dp).border(1.6.dp, Ink, RoundedCornerShape(4.dp)))
                    Spacer(Modifier.weight(1f))
                    BasicText(count, style = txt(12, FontWeight.SemiBold, Color(0xCCFFFFFF)))
                }
            }
        }
        BasicText(name, Modifier.padding(top = 10.dp), style = txt(16, FontWeight.SemiBold))
        BasicText(line, Modifier.padding(top = 4.dp).width(150.dp), style = txt(12, color = Mut))
    }
}

/** A round back button. */
@Composable
fun BackButton(onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF1D1E25)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText("‹", style = txt(26, FontWeight.Medium)) }
}
