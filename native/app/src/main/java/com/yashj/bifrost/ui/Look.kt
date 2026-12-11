@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.yashj.bifrost.ui

// The look, copied from the web app's CSS (PageCard.css, GlassFolder.css, tokens.css): glow cards and glass folders.
// Everything here is drawn by Android's RenderThread from display lists; the folder front is a real live blur.

import androidx.compose.ui.layout.layout
import com.yashj.bifrost.debug.Exp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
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

/**
 * Keeps what is drawn inside as one finished picture (a GPU layer) that is only redrawn when its content changes.
 * Fading, scaling or moving it then costs one texture draw, like Chrome's composited layers. Without it, Android
 * re-ran every gradient, shadow and blur on every frame of the zoom: 117 ms frames on the M13 (Mali-G52).
 */
fun Modifier.cached(): Modifier = if (Exp.off("nocache")) this else this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }

/** How far a glow card's shadow and pool reach past the card: the room its one cached layer needs. */
private val ROOM_X = 34.dp
private val ROOM_TOP = 34.dp
private val ROOM_BOTTOM = 74.dp

/**
 * One offscreen layer bigger than the card by the glow's reach, while the card keeps its own size in the layout.
 * Everything inside is painted once and then only moved.
 */
fun Modifier.glowRoom(): Modifier = if (Exp.off("noroom")) this else this
    .layout { m, c ->
        val x = ROOM_X.roundToPx(); val top = ROOM_TOP.roundToPx(); val bottom = ROOM_BOTTOM.roundToPx()
        val p = m.measure(c.copy(maxWidth = if (c.hasBoundedWidth) c.maxWidth + 2 * x else c.maxWidth, minWidth = c.minWidth + 2 * x))
        layout(p.width - 2 * x, p.height - top - bottom) { p.place(-x, -top) }
    }
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .padding(start = ROOM_X, end = ROOM_X, top = ROOM_TOP, bottom = ROOM_BOTTOM)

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

/**
 * The card's coloured shadow. It must sit OUTSIDE the card's cached layer: a layer clips to its own bounds, and a
 * shadow drawn inside it was cut off at the card's edge (the hard brown/blue corners Yash saw, 2026-12-10).
 */
fun Modifier.glowShadow(a: Color): Modifier =
    if (Exp.off("noshadow")) this else this.shadow(28.dp, CardShape, ambientColor = a, spotColor = a)

/** The card face (.pgc.glow): a dark fill with 7% of its colour, light at the bottom, a rim that glows at the bottom. */
fun Modifier.glowFace(a: Color, b: Color): Modifier = this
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
    // The whole card, glow and pool included, is painted once into one layer with room around it for the glow; a
    // scroll then only moves that picture. Painting the shadows and pools again every frame was what made Home's
    // scroll lag on the M13 (N5 Task 1: its GPU, not the app, was the limit).
    Box(Modifier.fillMaxWidth().graphicsLayer { scaleX = s; scaleY = s }.glowRoom()) {
        Pool(a, b, Modifier.matchParentSize())
        Column(
            face.fillMaxWidth().heightIn(min = minHeight).glowShadow(a).glowFace(a, b)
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
fun Papers(a: Color, modifier: Modifier, middle: Boolean = true) {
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
        if (middle) sheet(.30f * w, (-6).dp.toPx(), .40f * w, -1f, mix(a, Color.White, .5f))
        sheet(.41f * w, 4.dp.toPx(), .48f * w, 6f, a)
    }
}

/** How far the folder's soft coloured glow reaches below it (web: box-shadow 0 10px 24px colour 26%). */
private val GLOW = 22.dp
/** The folder: where its front starts and how tall the front is. N6: smaller than N5's (120) and inset in its tile, so
 * it is about square and its close ring has room around it; papers and photos keep their size. */
private val FRONT_TOP = 48.dp
private val FRONT_H = 88.dp
private val FOLDER_INSET = 12.dp
/** How far the close ring sits outside a folder, in dp (Yash, N6: never touching it). */
const val FOLDER_RING_GAP = 10f
private val FOLDER_H = FRONT_TOP + FRONT_H
private val TabShape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)

/**
 * A piece of frosted glass: the folder's papers, drawn again behind it and blurred live by the GPU, under a white
 * sheen. `top` is where this piece sits in the folder, so the blurred papers line up with the real ones.
 */
@Composable
private fun Frost(a: Color, folderW: Dp, top: Dp, shape: Shape, modifier: Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    Box(modifier.clip(shape).background(Bg)) {
        Papers(
            a,
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).offset(y = -top).requiredSize(folderW, FOLDER_H)
                .then(if (Exp.off("noblur")) Modifier else Modifier.blur(10.dp, BlurredEdgeTreatment.Unbounded)),
        )
        // Whiter than v1 (Yash: "a bit more bright"): a sheen that is brighter at the top, like light on glass.
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0x3AFFFFFF), Color(0x22FFFFFF)))))
        Box(Modifier.matchParentSize().border(1.dp, Brush.verticalGradient(listOf(Color(0x50FFFFFF), Color(0x14FFFFFF))), shape))
        content()
    }
}

@Composable
fun GlassFolder(
    a: Color, count: String, name: String, onClick: () -> Unit, modifier: Modifier = Modifier, body: Modifier = Modifier,
    /** Identity photos (colour, photo id) shown as round papers in place of the middle sheet (web GlassFolder pics). */
    pics: List<Pair<Color, String?>>? = null,
    /** A long press: the folder's menu (web onMenu). */
    onLongClick: (() -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    Column(
        modifier.combinedClickable(source, indication = null, onLongClickLabel = if (onLongClick != null) "Folder menu" else null, onLongClick = onLongClick, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // One cached picture with room below for the glow, so nothing is cut off at its edge. The folder itself (papers
        // and front) is the inner box that `body` tracks, so a zoom's ring sits on the folder, not on the glow (N5).
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = FOLDER_INSET).height(FOLDER_H + GLOW).cached()) {
            val w = maxWidth
            // The soft glow of the folder's colour under its front.
            Canvas(Modifier.matchParentSize()) {
                // Sized to fade to nothing INSIDE this box (it is a cached layer, which clips): half the width across,
                // and from under the front down to the box's bottom edge.
                val c = Offset(size.width / 2, FOLDER_H.toPx() - 16.dp.toPx())
                val r = size.width * .5f
                scale(1f, (size.height - c.y) / r, c) {
                    drawCircle(Brush.radialGradient(0f to a.copy(alpha = .42f), .5f to a.copy(alpha = .16f), 1f to Color.Transparent, center = c, radius = r), r, c)
                }
            }
            Box(body.fillMaxWidth().height(FOLDER_H)) {
                Papers(a, Modifier.fillMaxWidth().height(FOLDER_H), middle = pics == null)
                if (pics != null) {
                    val photos = LocalPhotos.current
                    pics.forEachIndexed { i, (c, id) ->
                        Photo(id, c, photos, Modifier.offset(x = picX(i, pics.size, w.value, 62f).dp, y = 10.dp).size(62.dp))
                    }
                }
                // The tab of the front, frosted like the front (it was a solid block).
                Frost(a, w, 39.dp, TabShape, Modifier.offset(y = 39.dp).width(w * .44f).height(16.dp))
                Frost(a, w, FRONT_TOP, FolderFront, Modifier.offset(y = FRONT_TOP).fillMaxWidth().height(FRONT_H)) {
                    Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.Bottom) {
                        Box(Modifier.size(16.dp).border(1.6.dp, Ink, RoundedCornerShape(4.dp)))
                        Spacer(Modifier.weight(1f))
                        BasicText(count, style = txt(12, FontWeight.SemiBold, Color(0xE6FFFFFF)))
                    }
                }
            }
        }
        BasicText(name, Modifier.offset(y = -GLOW + 10.dp), style = txt(16, FontWeight.SemiBold))
    }
}

/**
 * Where photo ball `i` of `n` sits across a folder `w` wide (balls `d` wide, all in dp). One or two keep their N5
 * places; three spread evenly inside the folder, since its cached layer clips anything past the edge (review N6).
 */
internal fun picX(i: Int, n: Int, w: Float, d: Float): Float =
    if (n < 3) w * (.16f + i * .30f) else (w - d) * i / (n - 1)

/** The dashed "New …" folder (web .fd.new). */
@Composable
fun NewFolder(label: String, modifier: Modifier, sub: String? = null, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.padding(top = FRONT_TOP, start = FOLDER_INSET, end = FOLDER_INSET).fillMaxWidth().height(FRONT_H).border(1.5.dp, Color(0x22FFFFFF), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
            Icon(IconName.Plus)
        }
        BasicText(label, Modifier.padding(top = 10.dp), style = txt(16, FontWeight.SemiBold))
        if (sub != null) BasicText(sub, Modifier.padding(top = 2.dp), style = txt(13, color = Mut))
    }
}
