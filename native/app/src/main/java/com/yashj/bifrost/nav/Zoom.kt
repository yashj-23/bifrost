package com.yashj.bifrost.nav

// The classic zoom (web v0.7.1, Yash's pick M2 "light bloom"), a little slower: the tapped card grows into the page,
// a soft disc of its colours blooms out of it, and the screen underneath sinks to 95% and dims. Back reverses it.
//
// Built by hand from finished pictures, so a frame only moves and fades textures (no layout, no redraw):
// - each screen is one GPU layer; the page grows out of the card inside a rounded clip that opens from the card's
//   rect to the full screen, and its content is scaled from the card's width to full width;
// - a snapshot of the card (its recorded drawing, kept as a layer) is stretched over the clip and fades out as the
//   page fades in, so the card itself seems to swell into the page.
// Compose's own sharedBounds did the same look but cost ~3x the GPU time on the M13 (29 of 78 frames late vs 5 of 98).

import com.yashj.bifrost.ui.*
import com.yashj.bifrost.debug.FolderScreen
import com.yashj.bifrost.debug.SectionScreen
import com.yashj.bifrost.debug.HomeScreen
import com.yashj.bifrost.debug.Exp
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.layer.CompositingStrategy as LayerStrategy

val Ease = CubicBezierEasing(.3f, .9f, .3f, 1f)
/** Yash: 900/780 was "too smooth, too slow" (2026-12-09), then 700/560 "a bit faster" (2026-12-10). Web v0.7.x: 780 / 680. */
const val PUSH_MS = 600
const val POP_MS = 480
const val BLOOM_MS = 780
/** Close A eases in and out (the open's ease-out, run backwards, jumped at the start). */
val CloseEase = CubicBezierEasing(.4f, 0f, .2f, 1f)
/** Close A: the card snapshot comes back over a longer stretch than on the open, so the landing is soft. */
private const val CROSS_BACK = .6f
/** The landing glow and settle after a close. */
const val LAND_MS = 480
/** The card snapshot is gone and the page fully shown at this point of the zoom (web: offset .45). */
private const val CROSS = .45f

sealed interface Screen {
    data object Home : Screen
    data class Section(val id: String) : Screen
    data class Folder(val section: String, val id: String) : Screen
}

/** One level of the stack: the screen, the card it grew from, and how far it has grown (0 = card, 1 = full). */
class Entry(val screen: Screen, val key: String?) {
    val p = Animatable(if (key == null) 1f else 0f)
    /** Close B: 0 = in place, 1 = dropped away. */
    val out = Animatable(0f)
    var closing = false
}

/** How far the level above covers this one: 1 = fully covering, 0 = gone. */
private fun cover(above: Entry?): Float = when {
    above == null -> 0f
    above.out.value > 0f -> 1f - above.out.value
    else -> above.p.value
}

class Nav {
    val stack = mutableStateListOf(Entry(Screen.Home, null))
    val cards = mutableMapOf<String, Rect>()
    val colors = mutableMapOf<String, Pair<Color, Color>>()
    val ghosts = mutableMapOf<String, GraphicsLayer>()
    var busy = false
    /** The card the last close landed on, and how far its landing (glow ring + settle) has run. */
    var landKey by mutableStateOf<String?>(null)
    val land = Animatable(1f)
    /** Which close Yash is trying: "A" folds back into the card, "B" drops the page away. */
    var closeStyle by mutableStateOf("A")
    var onMove: (String) -> Unit = {}
    var open: (Screen, String) -> Unit = { _, _ -> }
    var back: () -> Unit = {}
}

/** Where the growing page is at p: its clip in screen pixels, and the scale of its content. */
private class Geo(r: Rect, p: Float, w: Float, h: Float) {
    val left = r.left * (1 - p)
    val top = r.top * (1 - p)
    val right = r.right + (w - r.right) * p
    val bottom = r.bottom + (h - r.bottom) * p
    val s = (right - left) / w
    /** The clip's height in the page's own (unscaled) pixels. */
    val innerH = (bottom - top) / s
}

private class Clip(val h: Float, val r: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rounded(RoundRect(0f, 0f, size.width, h, CornerRadius(r)))
}

@Composable
fun App(nav: Nav) {
    val scope = rememberCoroutineScope()
    val bloom = remember { Animatable(0f) }
    var bloomAt by remember { mutableStateOf<Pair<Offset, Pair<Color, Color>>?>(null) }

    fun open(to: Screen, key: String) {
        if (nav.busy) return
        nav.busy = true
        val r = nav.cards[key]
        val c = nav.colors[key]
        if (r != null && c != null && !Exp.off("nobloom")) {
            bloomAt = r.center to c
            scope.launch { bloom.snapTo(0f); bloom.animateTo(1f, tween(BLOOM_MS, easing = CubicBezierEasing(.2f, .8f, .3f, 1f))) }
        }
        nav.onMove("open $key")
        val e = Entry(to, key)
        nav.stack.add(e)
        scope.launch { e.p.animateTo(1f, tween(PUSH_MS, easing = Ease)); nav.busy = false }
    }
    fun back() {
        if (nav.busy || nav.stack.size <= 1) return
        nav.busy = true
        val e = nav.stack.last()
        nav.onMove("close ${e.screen}")
        e.closing = true
        scope.launch {
            if (nav.closeStyle == "B") e.out.animateTo(1f, tween(POP_MS, easing = CloseEase))
            else e.p.animateTo(0f, tween(POP_MS, easing = CloseEase))
            nav.stack.remove(e); nav.busy = false
            // The landing: the card settles and a ring of its colours glows out of its edge.
            if (e.key != null && !Exp.off("noland")) {
                nav.landKey = e.key
                nav.land.snapTo(0f)
                nav.land.animateTo(1f, tween(LAND_MS, easing = CubicBezierEasing(.2f, .7f, .3f, 1f)))
            }
        }
    }
    nav.open = ::open
    nav.back = ::back
    BackHandler(enabled = nav.stack.size > 1) { back() }

    Box(Modifier.fillMaxSize().background(Bg)) {
        for ((i, e) in nav.stack.withIndex()) key(e) {
            Level(nav, e, above = nav.stack.getOrNull(i + 1)) {
                when (val s = e.screen) {
                    Screen.Home -> HomeScreen(nav)
                    is Screen.Section -> SectionScreen(nav, s.id)
                    is Screen.Folder -> FolderScreen(nav, s)
                }
            }
        }
        // The bloom out of the tapped card: a bright core and one light of each of its colours drifting apart.
        // Each is one soft disc drawn once, then only moved, scaled and faded, and added onto the screen (Screen
        // blending) so the colours glow instead of darkening (Yash: brighter, esp. the purple Identity).
        bloomAt?.let { (at, c) ->
            val p = { bloom.value }
            Orb(at, lift(c.first, .45f), p, dx = 0f, dy = 0f, from = .4f, to = 6f, peak = 1f)
            Orb(at, lift(c.first, .2f), p, dx = -110f, dy = -150f, from = .6f, to = 4.6f, peak = .9f)
            Orb(at, lift(c.second, .2f), p, dx = 120f, dy = 130f, from = .6f, to = 4.6f, peak = .9f)
        }
        val landKey = nav.landKey
        val landRect = landKey?.let { nav.cards[it] }
        val landColors = landKey?.let { nav.colors[it] }
        if (landRect != null && landColors != null && nav.land.value < 1f) LandRing(landRect, landColors, nav)
    }
}

/** A colour lifted toward white, so dark colours (the Identity purple) still glow on a dark screen. */
private fun lift(c: Color, t: Float) = mix(Color.White, c, t)

/** One light of the bloom: grows from `from` to `to` times 140 dp, drifts by (dx, dy) dp, peaks at a third. */
@Composable
private fun Orb(at: Offset, c: Color, p: () -> Float, dx: Float, dy: Float, from: Float, to: Float, peak: Float) {
    val d = LocalDensity.current
    val px = with(d) { 140.dp.toPx() }
    val dxp = with(d) { dx.dp.toPx() }
    val dyp = with(d) { dy.dp.toPx() }
    Canvas(
        Modifier.size(140.dp).graphicsLayer {
            val v = p()
            val drift = 1f - (1f - v) * (1f - v)
            translationX = at.x - px / 2 + dxp * drift
            translationY = at.y - px / 2 + dyp * drift
            val s = from + (to - from) * drift
            scaleX = s; scaleY = s
            alpha = if (v < .3f) peak * (v / .3f) else peak * (1f - (v - .3f) / .7f)
            blendMode = BlendMode.Screen
        }
    ) {
        drawCircle(Brush.radialGradient(0f to c, .45f to c.copy(alpha = .45f), 1f to Color.Transparent))
    }
}

/** The landing after a close: a ring of the card's colours glows out of its edge and fades. */
@Composable
private fun LandRing(r: Rect, c: Pair<Color, Color>, nav: Nav) {
    val d = LocalDensity.current
    Canvas(
        Modifier.size(with(d) { r.width.toDp() }, with(d) { r.height.toDp() }).graphicsLayer {
            val v = nav.land.value
            translationX = r.left; translationY = r.top
            val s = 1f + .05f * v
            scaleX = s; scaleY = s
            alpha = (1f - v) * .95f
            blendMode = BlendMode.Screen
        }
    ) {
        val rad = CornerRadius(30.dp.toPx())
        val brush = Brush.verticalGradient(listOf(lift(c.second, .5f), lift(c.first, .7f)))
        // A soft halo (wide faint strokes) under a thin bright line.
        for ((w, a) in listOf(14f to .12f, 8f to .22f, 4f to .4f)) {
            drawRoundRect(brush, cornerRadius = rad, style = Stroke(w.dp.toPx()), alpha = a)
        }
        drawRoundRect(brush, cornerRadius = rad, style = Stroke(1.5.dp.toPx()))
    }
}

/** One screen of the stack: grows out of its card while `e.p` runs, and sinks while the level above grows. */
@Composable
private fun Level(nav: Nav, e: Entry, above: Entry?, content: @Composable () -> Unit) {
    val radius = with(LocalDensity.current) { 30.dp.toPx() }
    Box(
        Modifier.fillMaxSize()
            // A covered screen takes no touches.
            .then(if (above == null) Modifier else Modifier.pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
            })
            .graphicsLayer {
                val o = e.out.value
                if (o > 0f) {
                    // Close B: the page drops back and away in place, and the screen below rises to meet you.
                    clip = false
                    transformOrigin = TransformOrigin(.5f, .35f)
                    val s = 1f - .1f * o
                    scaleX = s; scaleY = s
                    translationY = o * 48.dp.toPx()
                    return@graphicsLayer
                }
                val r = e.key?.let { nav.cards[it] }
                val p = e.p.value
                if (r == null || p >= 1f) { clip = false; return@graphicsLayer }
                val g = Geo(r, p, size.width, size.height)
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = g.s; scaleY = g.s
                translationX = g.left; translationY = g.top
                shape = Clip(g.innerH, radius * (1 - p) / g.s)
                clip = true
            }
            .drawWithContent {
                drawContent()
                if (e.key?.let { nav.cards[it] } == null) return@drawWithContent
                val ghost = nav.ghosts[e.key] ?: return@drawWithContent
                val p = e.p.value
                val cross = if (e.closing) CROSS_BACK else CROSS
                if (e.out.value > 0f || p >= cross || ghost.size.width == 0) return@drawWithContent
                ghost.alpha = 1f - p / cross
                // (Tried: blurring the snapshot so the card comes into focus as it lands. On the M13 it cost 15-30 ms an
                // open and caused odd 150-300 ms stalls on close; a live blur of the whole page cost 60-270 ms. Left out.)
                // Same scale both ways, from the top: stretching it to the clip's height turned the Identity rings into tall
                // ovals as it landed (Yash, 2026-12-10). It meets the clip exactly when the zoom reaches the card.
                val k = size.width / ghost.size.width
                scale(k, k, Offset.Zero) { drawLayer(ghost) }
            }
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                val q = cover(above)
                val cross = if (e.closing) CROSS_BACK else CROSS
                val own = if (e.key == null) 1f else (e.p.value / cross).coerceIn(0f, 1f) * (1f - e.out.value)
                alpha = if (q >= 1f) 0f else own * (1f - .75f * q)
                val s = 1f - .05f * q
                scaleX = s; scaleY = s
            }
        ) { content() }
    }
}

/** Remembers where a card is and what colours it has, for the zoom and the bloom. */
fun Modifier.track(nav: Nav, key: String, a: Color, b: Color): Modifier = this.onGloballyPositioned {
    nav.cards[key] = it.boundsInRoot()
    nav.colors[key] = a to b
}

/** Keeps a recorded copy of the card's drawing, the snapshot that swells into the page. */
@Composable
fun Modifier.ghost(nav: Nav, key: String): Modifier {
    val layer = rememberGraphicsLayer()
    layer.compositingStrategy = LayerStrategy.Offscreen
    nav.ghosts[key] = layer
    // No settle (scaling the card) on landing: the card is inside Home's cached layer, so moving it re-rendered all
    // of Home every frame (+50 ms lost a close on the M13). The ring above it does the landing instead.
    return this.drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawContent()
    }
}
