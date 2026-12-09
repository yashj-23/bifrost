package com.yashj.bifrost.spike

import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import android.view.FrameMetrics
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val nav = Nav()
    private val probe = Probe()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Exp.flags = intent.getStringExtra("x") ?: "" // TEMP EXPERIMENT (phone probe)
        probe.attach(window)
        nav.onMove = probe::start
        intent.getStringExtra("close")?.let { nav.closeStyle = it }
        setContent { App(nav) }
        val runs = intent.getIntExtra("demo", 0)
        if (runs > 0) lifecycleScope.launch { demo(runs) }
    }

    /** The phone probe: the same five moves as tests/phone/motion.phone.ts, `runs` times, each logged by the Probe. */
    private suspend fun demo(runs: Int) {
        delay(2500)
        repeat(runs) {
            suspend fun step(go: () -> Unit) { go(); delay(2200) }
            step { nav.open(Screen.Section("overview"), "card-overview") }
            step { nav.back() }
            step { nav.open(Screen.Section("playbook"), "card-playbook") }
            step { nav.open(Screen.Folder("playbook", "env"), "folder-env") }
            step { nav.back() }
            step { nav.back() }
        }
        Log.i(TAG, "DONE")
    }
}

const val TAG = "SPIKE"

/** TEMP EXPERIMENT: switch effects off from adb (--es x noblur,nopool,noshadow,noface,nobloom). */
object Exp { var flags = ""; fun off(f: String) = flags.contains(f) }

/**
 * Times every frame for 1.8 s after a move starts (Android's FrameMetrics: how long the frame took against its
 * deadline). "lost" = the sum of each frame's time past its deadline, like the web probe's lost ms.
 */
class Probe {
    private val thread = HandlerThread("probe").apply { start() }
    @Volatile private var name: String? = null
    @Volatile private var until = 0L
    private val frames = mutableListOf<Pair<Long, Long>>() // total, deadline (ns)

    fun attach(window: Window) {
        window.addOnFrameMetricsAvailableListener({ _, m, _ ->
            val n = name ?: return@addOnFrameMetricsAvailableListener
            synchronized(frames) { frames += m.getMetric(FrameMetrics.TOTAL_DURATION) to m.getMetric(FrameMetrics.DEADLINE) }
            if (SystemClock.uptimeMillis() > until) report(n)
        }, Handler(thread.looper))
    }

    fun start(move: String) {
        name?.let { report(it) }
        synchronized(frames) { frames.clear() }
        until = SystemClock.uptimeMillis() + 1800
        name = move
    }

    private fun report(n: String) {
        name = null
        val list = synchronized(frames) { frames.toList().also { frames.clear() } }
        if (list.isEmpty()) return
        val over = list.map { (t, d) -> ((t - d).coerceAtLeast(0)) / 1e6 }
        val ms = list.map { it.first / 1e6 }
        Log.i(
            TAG,
            "move=%s frames=%d lost=%.0f worst=%.0f over25=%d over50=%d".format(
                n, list.size, over.sum(), ms.max(), ms.count { it > 25 }, ms.count { it > 50 },
            ),
        )
    }
}
