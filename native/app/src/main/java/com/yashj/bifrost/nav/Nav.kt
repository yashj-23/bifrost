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
import android.os.SystemClock
import androidx.compose.runtime.withFrameNanos
import com.yashj.bifrost.debug.Exp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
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
class Entry(route: Route?, val key: String?, start: Float = if (key == null) 1f else 0f) {
    /** The page shown; Nav.replace swaps it in place (the level and its card stay). */
    var route by mutableStateOf(route)
        internal set
    val p = Animatable(start)
    /** Close B: 0 = in place, 1 = dropped away. */
    val out = Animatable(0f)
    var closing = false
    /** Built ahead, while the finger is still on its card (Nav.prepare): composed and drawn, but not shown. */
    var prepared by mutableStateOf(false)
    /** When the level was first drawn (uptime ms), 0 = not yet. Set by App's Level. */
    var drawnAt = 0L

    /**
     * Waits until this level has been drawn once and Android has rendered that frame, so the zoom's clock starts
     * after the page's first, heavy frame instead of jumping past its start (on the M13 that frame took 100-170 ms).
     */
    internal suspend fun settle() {
        while (drawnAt == 0L) withFrameNanos {}
        // The next frame waits for the RenderThread to finish the first one, so the clock starts after it.
        if (SystemClock.uptimeMillis() - drawnAt < SETTLED_MS) withFrameNanos {}
    }
}

/** A level drawn this long ago has certainly been rendered. */
private const val SETTLED_MS = 250L

/**
 * The zoom stack (TECH-DESIGN §6). push() grows a level out of the card it was opened from; pop() shrinks the top
 * level back into it. One move at a time. App() renders the levels and hands Nav its coroutine scope.
 */
class Nav {
    val entries = mutableStateListOf(Entry(null, null))
    /** The routes above Home (Home = empty). A page built ahead (prepared) is not on it yet. */
    val stack: List<Route> get() = entries.drop(1).filter { !it.prepared }.mapNotNull { it.route }

    val cards = mutableMapOf<String, Rect>()
    val colors = mutableMapOf<String, Pair<Color, Color>>()
    val ghosts = mutableMapOf<String, GraphicsLayer>()
    /** What each tracked card opens, so a tap during a close can open it (the closing page still covers it). */
    val routes = mutableMapOf<String, Route>()
    /** Where a tap opens each card, when that is only part of the card (Modifier.opensFrom). */
    val hits = mutableMapOf<String, Rect>()
    /** Which level (screen) each card is drawn on, so a tap during a close looks only at the screen it uncovers. */
    val levels = mutableMapOf<String, Entry>()
    /** How far outside a card its landing ring sits, in dp (folders keep a gap; Modifier.track ringGap). */
    val ringGaps = mutableMapOf<String, Float>()
    /** A zoom is running (opening or closing). Moves no longer wait for it: they turn it around. */
    val busy: Boolean get() = moving != null
    /** The running move, cancelled when the next move takes over. */
    private var moving: Job? = null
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
    /** An open's motion starts: the card's key and how long it waited for the page's first frame (ms). */
    var onSettle: (String, Long) -> Unit = { _, _ -> }
    /** Back-button hooks: the store's sheet, and moving the app to the background. */
    var sheetOpen: () -> Boolean = { false }
    var closeSheet: () -> Unit = {}
    var minimise: () -> Unit = {}

    internal var scope: CoroutineScope? = null

    private fun pushMs() = if (reduced) FADE_MS else PUSH_MS
    private fun popMs() = if (reduced) FADE_MS else POP_MS

    /**
     * The finger is down on the card `fromKey`, which opens `r`: build that page now, invisible, so the zoom that
     * starts on the finger's release has nothing new to build (web `prepare(route)` on pointer-down). Its first,
     * heavy frame lands while the finger is still down, with nothing moving.
     */
    fun prepare(r: Route, fromKey: String) {
        if (scope == null || busy || Exp.off("noprep")) return
        val top = entries.last()
        if (top.prepared) { if (top.route == r && top.key == fromKey) return; entries.remove(top) }
        if (!canPush(stack, r)) return
        onMove("prep $fromKey")
        entries.add(Entry(r, fromKey).also { it.prepared = true })
    }

    /** The finger left without opening it (a scroll, a cancelled press): drop the page built for `fromKey`. */
    fun unprepare(fromKey: String) {
        val top = entries.last()
        if (top.prepared && top.key == fromKey) entries.remove(top)
    }

    /** Takes the prepared level off the stack, if there is one, and returns it. */
    private fun takePrepared(): Entry? = entries.last().takeIf { it.prepared }?.also { entries.remove(it) }

    /**
     * Opens `r` out of the card `fromKey`. A tap during a close of the same page turns the close around; a tap on
     * another card during a close lets the close end at once and opens that card; a tap while a page is opening
     * finishes that opening at once. Ignored when the level is wrong.
     */
    fun push(r: Route, fromKey: String) {
        val scope = scope ?: return
        val prep = takePrepared()
        val top = entries.last()
        if (top.route != null && top.closing) {
            if (top.route == r && top.key == fromKey && top.out.value == 0f) {
                // Quick out-and-in: grow the same page back from where it is.
                top.closing = false
                onMove("open $fromKey")
                move(scope) { top.p.animateTo(1f, tween(pushMs(), easing = Ease)) }
                return
            }
            moving?.cancel()
            entries.remove(top)
            moving = null
        } else if (busy) {
            // A tap while a page is still opening (Yash, N3 feedback 4): that opening jumps to its end and this one
            // starts now, instead of the tap being lost.
            if (top.route == null || !canPush(stack, r)) return
            moving?.cancel()
            moving = null
            scope.launch { top.p.snapTo(1f) }
        }
        if (!canPush(stack, r)) return
        onMove("open $fromKey")
        // The page built while the finger was down, if it is this one (same Entry, so Compose keeps what it built).
        val e = prep?.takeIf { it.route == r && it.key == fromKey }?.also { it.prepared = false } ?: Entry(r, fromKey)
        entries.add(e)
        val blooms = !reduced && cards[fromKey] != null && colors[fromKey] != null
        val released = SystemClock.uptimeMillis()
        move(scope) {
            e.settle()
            onSettle(fromKey, SystemClock.uptimeMillis() - released)
            if (blooms) {
                bloomFrom = fromKey
                scope.launch { bloom.snapTo(0f); bloom.animateTo(1f, tween(BLOOM_MS, easing = CubicBezierEasing(.2f, .8f, .3f, 1f))) }
            }
            e.p.animateTo(1f, tween(pushMs(), easing = Ease))
        }
    }

    /** Runs one zoom as the current move; the move ends (busy goes false) however it stops. */
    private fun move(scope: CoroutineScope, block: suspend () -> Unit) {
        moving?.cancel()
        lateinit var job: Job
        job = scope.launch(start = CoroutineStart.LAZY) {
            try { block() } finally { if (moving === job) moving = null }
        }
        moving = job
        job.start()
    }

    /**
     * Swaps the top page for `r` in place (web replace): no zoom, the level and the card it closes into stay. The
     * page slot crossfades. Ignored with nothing open, mid-move, or when `r` cannot sit at that level.
     */
    fun replace(r: Route) {
        val top = entries.last()
        if (top.route == null || top.prepared || busy || top.closing) return
        if (!canPush(stack.dropLast(1), r)) return
        onMove("replace")
        top.route = r
    }

    /** Closes the top level back into its card. Back during the opening zoom turns it around from where it is. */
    fun pop() = popWhile(count = 1) { true }

    /** Closes every top level that matches: the hidden ones go at once, the visible top zooms into the lowest one's card. */
    fun popWhile(pred: (Route) -> Boolean) = popWhile(Int.MAX_VALUE, pred)

    private fun popWhile(count: Int, pred: (Route) -> Boolean) {
        val scope = scope ?: return
        takePrepared()
        val last = entries.last()
        if (last.closing) {
            // Back again while a page is closing (Yash, N3 feedback 4): that close ends now and the next level closes.
            moving?.cancel()
            moving = null
            entries.remove(last)
            if (entries.size == 1) return
        }
        val gone = entries.drop(1).reversed().takeWhile { e -> e.route.let { it != null && pred(it) } }.take(count)
        if (gone.isEmpty()) return
        val top = gone.first()
        val target = gone.last().key
        // The levels between the top and the target vanish without a move.
        entries.removeAll(gone.drop(1).toSet())
        val e = if (target == top.key) top else Entry(top.route, target, start = top.p.value).also { moved ->
            entries[entries.indexOf(top)] = moved
        }
        onMove("close ${e.route}")
        e.closing = true
        // Fully open: the chosen close. Mid-open: fold straight back into the card from where it is.
        val dropAway = closeStyle == "B" && !reduced && e.p.value >= 1f
        move(scope) {
            if (dropAway) e.out.animateTo(1f, tween(popMs(), easing = CloseEase))
            else e.p.animateTo(0f, tween((popMs() * e.p.value).toInt().coerceAtLeast(FADE_MS), easing = CloseEase))
            entries.remove(e)
            // The landing: a ring of the card's colours glows out of its edge.
            if (e.key != null && !reduced) {
                landKey = e.key
                scope.launch {
                    land.snapTo(0f)
                    land.animateTo(1f, tween(LAND_MS, easing = CubicBezierEasing(.2f, .7f, .3f, 1f)))
                }
            }
        }
    }

    /** A tap at `at` (root pixels) while the top page is closing: the card under it, if any, opens now. */
    fun tapDuringClose(at: androidx.compose.ui.geometry.Offset): Boolean {
        val shown = entries.filter { !it.prepared }
        val top = shown.last()
        if (top.route == null || !top.closing) return false
        // Only the screen the close uncovers: the screens under it still hold their cards (Home's big section cards
        // lie under a section's folders), and picking one of those lost the tap (Yash, N7 feedback 1).
        val under = shown.getOrNull(shown.size - 2) ?: return false
        val key = cards.entries.firstOrNull { (k, r) -> levels[k] === under && (hits[k] ?: r).contains(at) && routes[k] != null }?.key ?: return false
        push(routes.getValue(key), key)
        return true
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
        val e = entries.lastOrNull()?.takeIf { it.route != null && !it.prepared } ?: return
        if (busy) return
        val q = ((1f - scale) / (1f - PINCH_MIN)).coerceIn(0f, 1f)
        scope.launch { e.p.snapTo(1f - .35f * q) }
    }

    /** Fingers lifted: below 0.88 it closes, otherwise it springs back. */
    fun pinchEnd(scale: Float) {
        val scope = scope ?: return
        val e = entries.lastOrNull()?.takeIf { it.route != null && !it.prepared } ?: return
        if (busy) return
        if (scale < PINCH_CLOSE_BELOW) pop()
        else scope.launch { e.p.animateTo(1f, tween(SPRING_MS, easing = Ease)) }
    }
}
