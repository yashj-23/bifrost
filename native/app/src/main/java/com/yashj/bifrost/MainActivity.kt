package com.yashj.bifrost

import com.yashj.bifrost.data.buildNewerBackup
import com.yashj.bifrost.data.shareRaw
import com.yashj.bifrost.data.shareBackup
import java.time.ZoneId
import java.time.Instant
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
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
    /** N9: the one-time "Allow notifications?" (the answer needs no handling: Settings shows when they are off). */
    private val askNotifications = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}

    override fun onResume() {
        super.onResume()
        val off = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        nav.reduced = off
        bursts.reduced = off
    }

    /** Hooks a ready store to this screen: sounds on zooms, the day clock, the speed probe. */
    private fun wire(b: Boot.Ready) {
        nav.onMove = { move ->
            probe.start(move)
            // "prep": a finger is down on a card and its page is being built (no sound yet).
            if (!move.startsWith("prep")) b.store.feel.play(if (move.startsWith("open")) Moment.Open else Moment.Close)
        }
        nav.onSettle = { key, ms -> Log.i(TAG, "settle=$key wait=$ms") }
        lifecycle.addObserver(b.clock)
        // Every change of the document (a tick, an edit) is timed too, as "act".
        lifecycleScope.launch { b.store.state.drop(1).collect { probe.start("act") } }
    }

    /** Recovery picked a copy (or a fresh start): the app runs with it from here, in this process too. */
    private fun started(app: BifrostApp, b: Boot.Ready) {
        app.adopted(b)
        wire(b)
        boot = b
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
                is Boot.Newer -> com.yashj.bifrost.screens.recovery.NewerScreen(b.version) {
                    lifecycleScope.launch {
                        runCatching { withContext(Dispatchers.IO) { shareBackup(this@MainActivity, buildNewerBackup(b.raw, b.version, Instant.now(), versionName()), dayKeyNow()) } }
                    }
                }
                is Boot.Broken -> com.yashj.bifrost.screens.recovery.RecoveryScreen(
                    b.snaps, ZoneId.systemDefault(),
                    onAdopt = { id -> started(app, b.adopt(id)) },
                    onFresh = { started(app, b.fresh()) },
                    onExportRaw = { lifecycleScope.launch { runCatching { withContext(Dispatchers.IO) { shareRaw(this@MainActivity, b.raw) } } } },
                )
                null -> Box(Modifier.fillMaxSize().background(Bg))
            }
        }
        lifecycleScope.launch {
            val b = app.boot()
            if (b is Boot.Ready) {
                wire(b)
                if (com.yashj.bifrost.app.takeNotificationAsk(this@MainActivity)) askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            boot = b
            if (intent.getStringExtra("bench") == "data") launch { com.yashj.bifrost.debug.bench(this@MainActivity) }
            val runs = intent.getIntExtra("demo", 0)
            if (runs > 0 && b is Boot.Ready) demo(nav, runs, intent.getStringExtra("set") ?: "")
        }
    }
}

private fun MainActivity.versionName() = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: ""
private fun dayKeyNow() = java.time.LocalDate.now().toString()

@androidx.compose.runtime.Composable
private fun Plain(text: String) = ProvideFontCap {
    Box(Modifier.fillMaxSize().background(Bg).padding(32.dp), contentAlignment = Alignment.Center) { BasicText(text, style = txt(16)) }
}
