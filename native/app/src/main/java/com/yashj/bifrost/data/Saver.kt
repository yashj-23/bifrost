package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// The single-flight saver (TECH-DESIGN §4.3), port of src/store/saver.ts. Only one write runs at a time, every write
// reads the newest state when it starts, and a failed write retries after 1 s, 2 s, 4 s, 4 s...
// All bookkeeping runs on `scope` (the main thread in the app); only the write itself leaves it.

const val DEBOUNCE_MS = 250L
const val IDLE_MS = 700L
private val BACKOFF_MS = longArrayOf(1000, 2000, 4000)

/** What the store needs from a saver. */
interface SaveSink {
    val pending: Boolean
    fun schedule()
    fun important()
    suspend fun flush()
}

class Saver(
    private val scope: CoroutineScope,
    private val latest: () -> AppState,
    /** Encodes and stores one state. */
    private val write: suspend (AppState) -> Unit,
    /** Called with the failure count after every failed write: 1, 2, 3... The banner shows at 3. */
    private val onFail: (Int) -> Unit,
    /** Called after the first good write that follows failures. */
    private val onOk: () -> Unit,
) : SaveSink {
    /** The app's form: encodes and writes to `store` on the IO threads, so a big document never stalls the UI. */
    constructor(
        scope: CoroutineScope,
        latest: () -> AppState,
        store: DocStore,
        onFail: (Int) -> Unit,
        onOk: () -> Unit,
        io: CoroutineDispatcher = Dispatchers.IO,
    ) : this(scope, latest, { s -> withContext(io) { store.write(encodeState(s)) } }, onFail, onOk)

    private var dirty = false
    private var failures = 0
    private var inFlight: Job? = null
    private var debounce: Job? = null
    private var retry: Job? = null

    override val pending: Boolean get() = dirty || inFlight != null

    /** A normal change: writes 250 ms after the last one. */
    override fun schedule() {
        dirty = true
        debounce?.cancel()
        debounce = scope.launch {
            delay(DEBOUNCE_MS)
            debounce = null
            runUnlessBackingOff()
        }
    }

    /** An important change (tick, done, import): writes 700 ms later, after the reward animation. */
    override fun important() {
        dirty = true
        scope.launch { delay(IDLE_MS); runUnlessBackingOff() }
    }

    /** Writes now if anything is unsaved (app to background). Skips any pending backoff. */
    override suspend fun flush() {
        debounce?.cancel(); debounce = null
        retry?.cancel(); retry = null
        inFlight?.join()
        run()?.join()
    }

    /** A timer-driven write waits for a pending retry instead of jumping its backoff. */
    private fun runUnlessBackingOff() {
        if (retry == null) run()
    }

    private fun run(): Job? {
        inFlight?.let { return it }
        if (!dirty) return null
        val job = scope.launch {
            try {
                while (dirty) {
                    dirty = false
                    val state = latest() // the newest state, read when this write starts
                    try {
                        write(state)
                    } catch (e: CancellationException) {
                        dirty = true
                        throw e
                    } catch (e: Exception) {
                        dirty = true
                        failures++
                        onFail(failures)
                        val wait = BACKOFF_MS[minOf(failures, BACKOFF_MS.size) - 1]
                        retry = scope.launch { delay(wait); retry = null; run() }
                        return@launch
                    }
                    if (failures > 0) { failures = 0; onOk() }
                }
            } finally {
                inFlight = null
            }
        }
        if (job.isActive) inFlight = job
        return job
    }
}
