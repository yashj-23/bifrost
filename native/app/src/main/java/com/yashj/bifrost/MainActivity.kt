package com.yashj.bifrost

import android.os.Bundle
import android.util.Log
import com.yashj.bifrost.debug.TAG
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.yashj.bifrost.app.BifrostApp
import com.yashj.bifrost.app.Boot
import com.yashj.bifrost.app.Root
import com.yashj.bifrost.debug.Exp
import com.yashj.bifrost.debug.Probe
import com.yashj.bifrost.debug.demo
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.ui.Bg
import com.yashj.bifrost.ui.Bursts
import com.yashj.bifrost.ui.ProvideFontCap
import com.yashj.bifrost.ui.txt
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.drop

// Bifrost Next. Loads the saved document, then shows Home. Probe extras: --ei demo N (run the move list N times),
// --es set n1 (the N1 pages' move list),
// --es x <flags> (switch effects off), --es close A|B.
class MainActivity : ComponentActivity() {
    private val nav = Nav()
    private val probe = Probe()
    private val bursts = Bursts()
    private var boot by mutableStateOf<Boot?>(null)

    override fun onResume() {
        super.onResume()
        val off = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        nav.reduced = off
        bursts.reduced = off
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Exp.flags = intent.getStringExtra("x") ?: ""
        probe.attach(window)
        nav.minimise = { moveTaskToBack(true) }
        intent.getStringExtra("close")?.let { nav.closeStyle = it }
        val app = application as BifrostApp
        setContent {
            when (val b = boot) {
                is Boot.Ready -> Root(b.store, nav, b.photos, bursts)
                is Boot.Newer -> Plain("This data was saved by a newer Bifrost (version ${b.version}). Update the app to open it.")
                Boot.Broken -> Plain("Bifrost couldn't read its saved data. It is kept safe, untouched. Restoring it comes in a later update.")
                null -> Box(Modifier.fillMaxSize().background(Bg))
            }
        }
        lifecycleScope.launch {
            val b = app.boot()
            if (b is Boot.Ready) {
                nav.onMove = { move ->
                    probe.start(move)
                    // "prep": a finger is down on a card and its page is being built (no sound yet).
                    if (!move.startsWith("prep")) b.store.feel.play(if (move.startsWith("open")) Moment.Open else Moment.Close)
                }
                nav.onSettle = { key, ms -> Log.i(TAG, "settle=$key wait=$ms") }
                lifecycle.addObserver(b.clock)
                // Every change of the document (a tick, an edit) is timed too, as "act".
                launch { b.store.state.drop(1).collect { probe.start("act") } }
            }
            boot = b
            val runs = intent.getIntExtra("demo", 0)
            if (runs > 0 && b is Boot.Ready) demo(nav, runs, intent.getStringExtra("set") ?: "")
        }
    }
}

@androidx.compose.runtime.Composable
private fun Plain(text: String) = ProvideFontCap {
    Box(Modifier.fillMaxSize().background(Bg).padding(32.dp), contentAlignment = Alignment.Center) { BasicText(text, style = txt(16)) }
}
