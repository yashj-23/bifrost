package com.yashj.bifrost.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

val Ease = CubicBezierEasing(.3f, .9f, .3f, 1f)
/** Yash: 900/780 was "too smooth, too slow" (2026-12-09), then 700/560 "a bit faster" (2026-12-10). Web v0.7.x: 780 / 680. */
const val PUSH_MS = 600
const val POP_MS = 480
const val BLOOM_MS = 780
/** Reduced motion (animations off in Android settings): a plain crossfade. */
const val FADE_MS = 150
/** Close A eases in and out (the open's ease-out, run backwards, jumped at the start). */
val CloseEase = CubicBezierEasing(.4f, 0f, .2f, 1f)
/** The landing glow after a close. */
const val LAND_MS = 480
/** Pinch: the page follows the fingers down to 0.7 and closes if let go below 0.88 (web usePinch). */
const val PINCH_MIN = .7f
const val PINCH_CLOSE_BELOW = .88f
private const val SPRING_MS = 300

/** One level of the stack: its route (null = Home), the card it grew from, and how far it has grown (0 = card, 1 = full). */
class Entry(val route: Route?, val key: String?) {
    val p = Animatable(if (key == null) 1f else 0f)
    /** Close B: 0 = in place, 1 = dropped away. */
    val out = Animatable(0f)
    var closing = false
}

/**
 * The zoom stack (TECH-DESIGN §6). push() grows a level out of the card it was opened from; pop() shrinks the top
 * level back into it. One move at a time. App() renders the levels and hands Nav its coroutine scope.
 */
class Nav {
    val entries = mutableStateListOf(Entry(null, null))
    /** The routes above Home (Home = empty). */
    val stack: List<Route> get() = entries.drop(1).mapNotNull { it.route }

    val cards = mutableMapOf<String, Rect>()
    val colors = mutableMapOf<String, Pair<Color, Color>>()
    val ghosts = mutableMapOf<String, GraphicsLayer>()
    var busy = false
        private set
    /** The card the last close landed on, and how far its landing (glow ring) has run. */
    var landKey by mutableStateOf<String?>(null)
    val land = Animatable(1f)
    /** The bloom out of the last opened card. */
    var bloomFrom by mutableStateOf<String?>(null)
    val bloom = Animatable(0f)
    /** Which close: "A" folds back into the card, "B" drops the page away. */
    var closeStyle by mutableStateOf("A")
    /** Animations are off in Android settings: crossfade instead of zoom. */
    var reduced by mutableStateOf(false)

    var onMove: (String) -> Unit = {}
    /** Back-button hooks: the store's sheet, and moving the app to the background. */
    var sheetOpen: () -> Boolean = { false }
    var closeSheet: () -> Unit = {}
    var minimise: () -> Unit = {}

    internal var scope: CoroutineScope? = null

    private fun pushMs() = if (reduced) FADE_MS else PUSH_MS
    private fun popMs() = if (reduced) FADE_MS else POP_MS

    /** Opens `r` out of the card `fromKey`. Ignored while moving, or when the level is wrong. */
    fun push(r: Route, fromKey: String) {
        val scope = scope ?: return
        if (busy || !canPush(stack, r)) return
        busy = true
        if (!reduced && cards[fromKey] != null && colors[fromKey] != null) {
            bloomFrom = fromKey
            scope.launch { bloom.snapTo(0f); bloom.animateTo(1f, tween(BLOOM_MS, easing = CubicBezierEasing(.2f, .8f, .3f, 1f))) }
        }
        onMove("open $fromKey")
        val e = Entry(r, fromKey)
        entries.add(e)
        scope.launch { e.p.animateTo(1f, tween(pushMs(), easing = Ease)); busy = false }
    }

    /** Closes the top level back into its card. Ignored while moving or at Home. */
    fun pop() = popWhile(count = 1) { true }

    /** Closes every top level that matches: the hidden ones go at once, the visible top zooms into the lowest one's card. */
    fun popWhile(pred: (Route) -> Boolean) = popWhile(Int.MAX_VALUE, pred)

    private fun popWhile(count: Int, pred: (Route) -> Boolean) {
        val scope = scope ?: return
        if (busy) return
        val gone = entries.drop(1).reversed().takeWhile { it.route != null && pred(it.route) }.take(count)
        if (gone.isEmpty()) return
        busy = true
        val top = gone.first()
        val target = gone.last().key
        // The levels between the top and the target vanish without a move.
        entries.removeAll(gone.drop(1).toSet())
        val e = if (target == top.key) top else Entry(top.route, target).also { moved ->
            scope.launch { moved.p.snapTo(top.p.value) }
            entries[entries.indexOf(top)] = moved
        }
        onMove("close ${e.route}")
        e.closing = true
        scope.launch {
            if (closeStyle == "B" && !reduced) e.out.animateTo(1f, tween(popMs(), easing = CloseEase))
            else e.p.animateTo(0f, tween(popMs(), easing = CloseEase))
            entries.remove(e)
            busy = false
            // The landing: a ring of the card's colours glows out of its edge.
            if (e.key != null && !reduced) {
                landKey = e.key
                land.snapTo(0f)
                land.animateTo(1f, tween(LAND_MS, easing = CubicBezierEasing(.2f, .7f, .3f, 1f)))
            }
        }
    }

    /** The Android back button. */
    fun back() = when (backAction(sheetOpen(), stack.size)) {
        BackAction.CloseSheet -> closeSheet()
        BackAction.Pop -> pop()
        BackAction.Minimise -> minimise()
    }

    /** Two fingers closing on the top level: `scale` 1 → 0.7 shrinks it toward its card. */
    fun pinch(scale: Float) {
        val scope = scope ?: return
        val e = entries.lastOrNull()?.takeIf { it.route != null } ?: return
        if (busy) return
        val q = ((1f - scale) / (1f - PINCH_MIN)).coerceIn(0f, 1f)
        scope.launch { e.p.snapTo(1f - .35f * q) }
    }

    /** Fingers lifted: below 0.88 it closes, otherwise it springs back. */
    fun pinchEnd(scale: Float) {
        val scope = scope ?: return
        val e = entries.lastOrNull()?.takeIf { it.route != null } ?: return
        if (busy) return
        if (scale < PINCH_CLOSE_BELOW) pop()
        else scope.launch { e.p.animateTo(1f, tween(SPRING_MS, easing = Ease)) }
    }
}
