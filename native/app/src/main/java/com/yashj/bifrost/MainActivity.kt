package com.yashj.bifrost

import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.yashj.bifrost.app.BifrostApp
import com.yashj.bifrost.debug.Exp
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.feel.androidFeel
import com.yashj.bifrost.debug.Probe
import com.yashj.bifrost.debug.TAG
import com.yashj.bifrost.data.MediaStoreBackupDir
import com.yashj.bifrost.data.runDailyBackup
import com.yashj.bifrost.domain.createSeed
import com.yashj.bifrost.domain.dayKey
import com.yashj.bifrost.debug.demo
import com.yashj.bifrost.nav.App
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.ui.ProvideFontCap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId

// Bifrost Next. Until N0 Task 15 it still shows the approved test app's screens; the probe extras keep working:
// --ei demo N (run the move list N times), --es x <flags> (switch effects off), --es close A|B,
// --ez backup true (write today's backup of a seed state to Documents/Bifrost; N0 Task 10 phone check).
class MainActivity : ComponentActivity() {
    private val nav = Nav()
    private val probe = Probe()

    override fun onResume() {
        super.onResume()
        nav.reduced = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Exp.flags = intent.getStringExtra("x") ?: ""
        probe.attach(window)
        val feel = androidFeel(this, (application as BifrostApp).scope)
        nav.onMove = { move ->
            probe.start(move)
            feel.play(if (move.startsWith("open")) Moment.Open else Moment.Close)
        }
        lifecycleScope.launch {
            delay(3000)
            Log.i(TAG, "sounds ${File(cacheDir, "sounds").list()?.sorted()}")
        }
        nav.minimise = { moveTaskToBack(true) }
        intent.getStringExtra("close")?.let { nav.closeStyle = it }
        setContent { ProvideFontCap { App(nav) } }
        val runs = intent.getIntExtra("demo", 0)
        if (runs > 0) lifecycleScope.launch { demo(nav, runs) }
        if (intent.getBooleanExtra("backup", false)) lifecycleScope.launch(Dispatchers.IO) {
            val now = Instant.now()
            val zone = ZoneId.systemDefault()
            val dir = MediaStoreBackupDir(this@MainActivity)
            val today = dayKey(now, zone, 4)
            val run = runDailyBackup(dir, createSeed(now, zone), emptyMap(), today, now, zone, "0.8.0-next")
            Log.i(TAG, "backup $run ${dir.list()}")
        }
    }
}
