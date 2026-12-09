package com.yashj.bifrost

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.yashj.bifrost.debug.Exp
import com.yashj.bifrost.debug.Probe
import com.yashj.bifrost.debug.demo
import com.yashj.bifrost.nav.App
import com.yashj.bifrost.nav.Nav
import kotlinx.coroutines.launch

// Bifrost Next. Until N0 Task 15 it still shows the approved test app's screens; the probe extras keep working:
// --ei demo N (run the move list N times), --es x <flags> (switch effects off), --es close A|B.
class MainActivity : ComponentActivity() {
    private val nav = Nav()
    private val probe = Probe()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Exp.flags = intent.getStringExtra("x") ?: ""
        probe.attach(window)
        nav.onMove = probe::start
        intent.getStringExtra("close")?.let { nav.closeStyle = it }
        setContent { App(nav) }
        val runs = intent.getIntExtra("demo", 0)
        if (runs > 0) lifecycleScope.launch { demo(nav, runs) }
    }
}
