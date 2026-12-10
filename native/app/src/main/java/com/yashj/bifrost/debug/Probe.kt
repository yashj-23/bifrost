package com.yashj.bifrost.debug

import com.yashj.bifrost.nav.*
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import android.view.FrameMetrics
import android.view.Window
import kotlinx.coroutines.delay

/**
 * The phone probe: the same moves as tests/phone/motion.phone.ts, `runs` times, each logged by the Probe.
 * `set` "n1": Compass, Identity and its first identity page, Streaks and its first big streak (N1 pages).
 */
suspend fun demo(nav: Nav, runs: Int, set: String = "") {
    delay(2500)
    suspend fun step(go: () -> Unit) { go(); delay(2200) }
    /** A finger tap: down (the page is built ahead), held as long as a quick real tap, then released (the zoom). */
    suspend fun tap(r: Route, key: String) {
        mark("demo prepare $key") { nav.prepare(r, key) }
        delay(TAP_MS)
        step { mark("demo push $key") { nav.push(r, key) } }
    }
    /** Opens the first card on the top level whose key starts with `prefix`. */
    suspend fun openFirst(prefix: String) {
        val key = nav.routes.keys.filter { it.startsWith(prefix) }.minOrNull() ?: run { Log.i(TAG, "no card $prefix"); return }
        tap(nav.routes.getValue(key), key)
    }
    repeat(runs) {
        if (set == "n1") {
            tap(Section(SectionId.Overview), "overview")
            step { nav.pop() }
            tap(Section(SectionId.Identity), "identity")
            openFirst("identity:")
            step { nav.pop() }
            step { nav.pop() }
            tap(Section(SectionId.Streaks), "streaks")
            openFirst("streak:")
            step { nav.pop() }
            step { nav.pop() }
            return@repeat
        }
        step { nav.push(Section(SectionId.Overview), "overview") }
        step { nav.pop() }
        step { nav.push(Section(SectionId.Identity), "identity") }
        step { nav.pop() }
        step { nav.push(Section(SectionId.Playbook), "playbook") }
        step { nav.pop() }
    }
    Log.i(TAG, "DONE")
}

const val TAG = "SPIKE"

/** A named slice in a system trace (atrace -a com.yashj.bifrost.next), to find a move's frames. */
private inline fun mark(name: String, block: () -> Unit) { android.os.Trace.beginSection(name); try { block() } finally { android.os.Trace.endSection() } }
/** How long the demo's finger stays down on a card (a quick real tap is about 80-120 ms). */
private const val TAP_MS = 100L

/** TEMP EXPERIMENT: switch effects off from adb (--es x noblur,nopool,noshadow,noface,nobloom,noprep). */
object Exp { var flags = ""; fun off(f: String) = flags.contains(f) }

/**
 * Times every frame for 1.8 s after a move starts (Android's FrameMetrics: how long the frame took against its
 * deadline). "lost" = the sum of each frame's time past its deadline, like the web probe's lost ms. Each frame
 * counts for the move it began in: a page built while the finger is down ("prep") keeps its slow frame even when
 * that frame finishes after the release.
 */
class Probe {
    private class Span(val name: String, val from: Long, var until: Long) {
        val frames = mutableListOf<Pair<Long, Long>>() // total, deadline (ns)
    }

    private val thread = HandlerThread("probe").apply { start() }
    private val windows = ArrayDeque<Span>() // touched only on the probe thread
    private val handler = Handler(thread.looper)

    fun attach(window: Window) {
        window.addOnFrameMetricsAvailableListener({ _, m, _ ->
            val began = m.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP) / 1_000_000
            windows.lastOrNull { it.from <= began }?.takeIf { began <= it.until }
                ?.frames?.add(m.getMetric(FrameMetrics.TOTAL_DURATION) to m.getMetric(FrameMetrics.DEADLINE))
            // Frames come in order: once one began after a window, that window has all its frames.
            while (windows.isNotEmpty() && windows.first().until < began) report(windows.removeFirst())
        }, handler)
    }

    fun start(move: String) {
        val now = SystemClock.uptimeMillis()
        handler.post {
            windows.lastOrNull()?.let { it.until = minOf(it.until, now) }
            windows.addLast(Span(move, now, now + 1800))
        }
        // An idle screen sends no more frames: report what is over once its frames are surely in.
        handler.postDelayed({
            val t = SystemClock.uptimeMillis() - 300
            while (windows.isNotEmpty() && windows.first().until < t) report(windows.removeFirst())
        }, 2200)
    }

    private fun report(w: Span) {
        val list = w.frames
        if (list.isEmpty()) return
        val over = list.map { (t, d) -> ((t - d).coerceAtLeast(0)) / 1e6 }
        val ms = list.map { it.first / 1e6 }
        Log.i(
            TAG,
            "move=%s frames=%d lost=%.0f worst=%.0f over25=%d over50=%d".format(
                w.name, list.size, over.sum(), ms.max(), ms.count { it > 25 }, ms.count { it > 50 },
            ),
        )
    }
}

/**
 * `--es bench data`: times the 3-year file (pushed to getExternalFilesDir("bench")/backup-3year.json) on this build:
 * the restore preview (readBackup), a load (parse + migrate + decode) and a save (encode + atomic write to a scratch
 * file in cacheDir). Never touches the app's own data.
 */
suspend fun bench(context: android.content.Context) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val f = java.io.File(context.getExternalFilesDir("bench"), "backup-3year.json")
    if (!f.exists()) { Log.i(TAG, "bench: no ${f.path}"); return@withContext }
    val text = f.readText()
    val ok = com.yashj.bifrost.data.readBackup(text, f.length(), java.time.Instant.now()) as com.yashj.bifrost.data.ReadResult.Ok
    val stateJson = com.yashj.bifrost.data.encodeState(ok.state)
    val scratch = com.yashj.bifrost.data.FileDocStore(java.io.File(context.cacheDir, "bench").apply { mkdirs() })
    fun ms(t0: Long) = (System.nanoTime() - t0) / 1_000_000
    repeat(3) { run ->
        var t = System.nanoTime()
        com.yashj.bifrost.data.readBackup(text, f.length(), java.time.Instant.now()); val restore = ms(t)
        t = System.nanoTime()
        com.yashj.bifrost.domain.decodeValid(com.yashj.bifrost.domain.migrate(com.yashj.bifrost.domain.AppJson.parseToJsonElement(stateJson)).doc)!!; val load = ms(t)
        t = System.nanoTime()
        val enc = com.yashj.bifrost.data.encodeState(ok.state); val encode = ms(t)
        t = System.nanoTime()
        scratch.write(enc); val write = ms(t)
        Log.i(TAG, "bench run=$run restore=$restore load=$load save=${encode + write} (encode=$encode write=$write) bytes=${stateJson.length}")
    }
    java.io.File(context.cacheDir, "bench").deleteRecursively()
}
