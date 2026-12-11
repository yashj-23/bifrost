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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.composed
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.launch
import android.os.SystemClock
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.layer.CompositingStrategy as LayerStrategy

/** Close A: the card snapshot comes back over a longer stretch than on the open, so the landing is soft. */
private const val CROSS_BACK = .6f
/** The card snapshot is gone and the page fully shown at this point of the zoom (web: offset .45). */
private const val CROSS = .45f

/**
 * A page built ahead (Nav.prepare) is drawn this faintly over its card, so Android really renders it (and its cached
 * layers) while the finger is down, yet nothing shows (1/255).
 */
private const val PREP_ALPHA = .004f

/** How far the level above covers this one: 1 = fully covering, 0 = gone. */
private fun cover(above: Entry?): Float = when {
    above == null -> 0f
    above.out.value > 0f -> 1f - above.out.value
    else -> above.p.value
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
fun App(nav: Nav, home: @Composable () -> Unit, page: @Composable (Route) -> Unit) {
    nav.scope = rememberCoroutineScope()
    BackHandler { nav.back() }

    Box(
        Modifier.fillMaxSize().background(Bg)
            // While a page closes it still covers the card under it: a tap there opens that card at once (Yash: quick
            // in-and-out without waiting for the zoom). Seen first (Initial pass), before the closing page gets it.
            .pointerInput(nav) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (nav.entries.last().closing) {
                        down.consume()
                        if (nav.tapDuringClose(down.position)) {
                            // Swallow the rest of this touch so the new page doesn't also take it as a tap.
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                ev.changes.forEach { it.consume() }
                                if (ev.changes.none { it.pressed }) break
                            }
                        }
                    }
                }
            },
    ) {
        for ((i, e) in nav.entries.withIndex()) key(e) {
            // A page built ahead covers nothing yet: the level under it keeps its touches (the press in progress).
            Level(nav, e, above = nav.entries.getOrNull(i + 1)?.takeUnless { it.prepared }) {
                val r = e.route
                if (r == null) home() else androidx.compose.animation.Crossfade(r, animationSpec = androidx.compose.animation.core.tween(250), label = "page") { page(it) }
            }
        }
        // The bloom out of the tapped card: a bright core and one light of each of its colours drifting apart.
        // Each is one soft disc drawn once, then only moved, scaled and faded, and added onto the screen (Screen
        // blending) so the colours glow instead of darkening (Yash: brighter, esp. the purple Identity).
        val bloomRect = nav.bloomFrom?.let { nav.cards[it] }
        val bloomColors = nav.bloomFrom?.let { nav.colors[it] }
        if (bloomRect != null && bloomColors != null && !Exp.off("nobloom")) {
            val at = bloomRect.center
            val c = bloomColors
            val p = { nav.bloom.value }
            Orb(at, lift(c.first, .45f), p, dx = 0f, dy = 0f, from = .4f, to = 6f, peak = 1f)
            Orb(at, lift(c.first, .2f), p, dx = -110f, dy = -150f, from = .6f, to = 4.6f, peak = .9f)
            Orb(at, lift(c.second, .2f), p, dx = 120f, dy = 130f, from = .6f, to = 4.6f, peak = .9f)
        }
        val landKey = nav.landKey
        val landRect = landKey?.let { nav.cards[it] }
        val landColors = landKey?.let { nav.colors[it] }
        if (landRect != null && landColors != null && nav.land.value < 1f && !Exp.off("noland")) LandRing(landRect.inflate((nav.ringGaps[landKey] ?: 0f) * LocalDensity.current.density), landColors, nav, shine = landKey.startsWith("streak:"))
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

/** The landing after a close: a ring of the card's colours glows out of its edge and fades. `shine`: the whole card
 *  lights up softly instead (a streak's 30-day map, Yash's N3 feedback 15: no thin line there). */
@Composable
private fun LandRing(r: Rect, c: Pair<Color, Color>, nav: Nav, shine: Boolean = false) {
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
        // 30 dp = a folder's 20 dp corner + FOLDER_RING_GAP, so the ring stays concentric with the folder.
        val rad = CornerRadius(30.dp.toPx())
        val brush = Brush.verticalGradient(listOf(lift(c.second, .5f), lift(c.first, .7f)))
        if (shine) {
            drawRoundRect(brush, cornerRadius = rad, alpha = .45f)
            drawRoundRect(Brush.radialGradient(listOf(Color.White.copy(alpha = .16f), Color.Transparent), center, size.maxDimension * .6f), cornerRadius = rad)
            return@Canvas
        }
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
            // A covered screen, or a page built ahead and not shown yet, takes no touches.
            .then(if (above == null && !e.prepared) Modifier else Modifier.pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
            })
            .then(if (above == null && e.route != null && !e.prepared) Modifier.testTag("top").pinchToClose(nav) else Modifier)
            // A covered screen is hidden from TalkBack too, so it reads only the page on top.
            .then(if (above == null && !e.prepared) Modifier else Modifier.clearAndSetSemantics {})
            .graphicsLayer {
                if (nav.reduced) { clip = false; return@graphicsLayer } // crossfade only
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
                if (e.drawnAt == 0L) e.drawnAt = SystemClock.uptimeMillis()
                if (e.prepared || nav.reduced || e.key?.let { nav.cards[it] } == null) return@drawWithContent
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
                alpha = if (e.prepared) PREP_ALPHA else if (q >= 1f) 0f else own * (1f - .75f * q)
                val s = 1f - .05f * q
                scaleX = s; scaleY = s
            }
        ) {
            val aboveNow by rememberUpdatedState(above)
            val hidden = remember { derivedStateOf { cover(aboveNow) >= 1f } }
            CompositionLocalProvider(LocalHidden provides hidden, LocalEntry provides e) { content() }
        }
    }
}

/**
 * Two fingers closing on the top level shrink it toward its card (Nav.pinch); letting go below 0.88 closes it.
 * One finger is left alone, so lists still scroll. (A custom gesture, not `transformable`: that one reports no
 * release, and the release is what decides close or spring back.)
 */
private fun Modifier.pinchToClose(nav: Nav): Modifier = pointerInput(nav) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var d0 = 0f
        var scale = 1f
        var pinching = false
        while (true) {
            val ev = awaitPointerEvent(PointerEventPass.Initial)
            val down = ev.changes.filter { it.pressed }
            if (down.size >= 2) {
                val d = (down[0].position - down[1].position).getDistance()
                if (!pinching) { pinching = true; d0 = d }
                else if (d0 > 0f) { scale = (d / d0).coerceIn(PINCH_MIN, 1f); nav.pinch(scale) }
                ev.changes.forEach { it.consume() }
            } else if (pinching || down.isEmpty()) break
        }
        if (pinching) nav.pinchEnd(scale)
    }
}

/** The level a card is drawn on (Level provides it), for Nav.tapDuringClose. */
val LocalEntry = staticCompositionLocalOf<Entry?> { null }

private fun Modifier.onLevel(nav: Nav, key: String): Modifier = composed {
    val e = LocalEntry.current
    // Only while the card is on screen: a deleted or moved folder's old place must not catch a tap (N7 review).
    if (e != null) DisposableEffect(nav, key, e) {
        nav.levels[key] = e
        onDispose { if (nav.levels[key] === e) nav.levels.remove(key) }
    }
    Modifier
}

/** How long a finger must rest on a card before its page is built ahead. */
private const val PREP_WAIT_MS = 60L

/** Remembers where a card is and what colours it has, for the zoom and the bloom. */
fun Modifier.track(nav: Nav, key: String, a: Color, b: Color, opens: Route? = null, ringGap: Float = 0f): Modifier = this.onLevel(nav, key).onGloballyPositioned {
    nav.cards[key] = it.boundsInRoot()
    if (ringGap > 0f) nav.ringGaps[key] = ringGap else nav.ringGaps.remove(key)
    nav.colors[key] = a to b
    if (opens != null) nav.routes[key] = opens
}.then(if (opens == null) Modifier else Modifier.prepareOnPress(nav, key, opens))

/**
 * The part of a tracked card that opens `opens`: a press here builds the page ahead, and a tap here during a close
 * opens it. For a card whose tracked picture is bigger than what opens it (a streak card's Check in button).
 */
fun Modifier.opensFrom(nav: Nav, key: String, opens: Route): Modifier = this.onLevel(nav, key).onGloballyPositioned {
    nav.hits[key] = it.boundsInRoot()
    nav.routes[key] = opens
}.prepareOnPress(nav, key, opens)

/**
 * A finger down on a card builds the page it opens (Nav.prepare); when the touch ends without opening it (a scroll,
 * a cancelled press), the page is dropped. Only watches: the card's own click still opens it.
 */
private fun Modifier.prepareOnPress(nav: Nav, key: String, opens: Route): Modifier = pointerInput(nav, key, opens) {
    awaitEachGesture {
        val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // Build only once the finger has stayed put a moment: a scroll moves within it, and building on its first
        // touch made Home's scroll hitch (N5 Task 1). A tap that lets go sooner still opens, just unprepared.
        val slop = viewConfiguration.touchSlop / 2
        val still = withTimeoutOrNull(PREP_WAIT_MS) {
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Final)
                val c = ev.changes.firstOrNull { it.id == first.id } ?: return@withTimeoutOrNull false
                if (!c.pressed || (c.position - first.position).getDistance() > slop) return@withTimeoutOrNull false
            }
            @Suppress("UNREACHABLE_CODE") false
        } ?: true
        if (!still) return@awaitEachGesture
        nav.prepare(opens, key)
        // The Final pass comes after the click (Main pass) has run, so a release that opened the page keeps it.
        while (true) {
            val ev = awaitPointerEvent(PointerEventPass.Final)
            if (ev.changes.none { it.pressed }) break
            // Something else took the touch (the page scrolls): this press won't open the card. (The down itself
            // comes through here too, already consumed by the card's click: that one doesn't count.)
            if (ev.changes.any { it.isConsumed && !it.changedToDownIgnoreConsumed() }) break
        }
        nav.unprepare(key)
    }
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
