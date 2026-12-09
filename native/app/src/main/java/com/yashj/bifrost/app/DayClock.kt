package com.yashj.bifrost.app

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.yashj.bifrost.data.SaveSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val DAY_CHECK_MS = 60_000L

/**
 * App lifecycle (TECH-DESIGN §4.3, §5), port of src/store/lifecycle.ts: on start it checks the day and then every
 * minute while started; on stop it saves at once. `scope` must outlive the activity (the app scope).
 */
class DayClock(private val store: AppStore, private val saver: SaveSink, private val scope: CoroutineScope) : DefaultLifecycleObserver {
    private var ticker: Job? = null

    fun start() {
        store.onDayCheck()
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                delay(DAY_CHECK_MS)
                store.onDayCheck()
            }
        }
    }

    fun stop() {
        ticker?.cancel()
        ticker = null
        scope.launch { saver.flush() }
    }

    override fun onStart(owner: LifecycleOwner) = start()
    override fun onStop(owner: LifecycleOwner) = stop()
}
