package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.DumpItem
import com.yashj.bifrost.domain.DumpType
import com.yashj.bifrost.domain.at
import com.yashj.bifrost.domain.iso
import com.yashj.bifrost.domain.seedAt
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Port of src/store/saver.test.ts (TECH-DESIGN §4.3).
@OptIn(ExperimentalCoroutinesApi::class)
class SaverTest {
    private val now = at(2026, 12, 7, 9)
    private val seed = seedAt(now)
    private fun stateWith(n: Int): AppState = seed.copy(dump = listOf(DumpItem("d$n", "item $n", DumpType.Note, iso(now))))
    private fun json(n: Int) = encodeState(stateWith(n))

    /** Records every write; can fail the next n writes or hold the next one open. */
    private class FakeWriter(val scope: TestScope) {
        val writes = mutableListOf<String>()
        val attemptsAt = mutableListOf<Long>()
        var failNext = 0
        private var gate: CompletableDeferred<Unit>? = null
        fun hold(): () -> Unit = CompletableDeferred<Unit>().also { gate = it }.let { g -> { g.complete(Unit) } }
        suspend fun write(s: AppState) {
            attemptsAt += scope.testScheduler.currentTime
            if (failNext > 0) { failNext--; error("disk full") }
            gate?.also { gate = null }?.await()
            writes += encodeState(s)
        }
    }

    private fun TestScope.saver(f: FakeWriter, latest: () -> AppState, fails: MutableList<Int> = mutableListOf()) =
        Saver(this, latest, f::write, onFail = { fails += it }, onOk = { fails += 0 })

    @Test fun `debounces normal saves`() = runTest {
        val f = FakeWriter(this)
        var state = stateWith(0)
        val saver = saver(f, { state })
        for (i in 1..5) { state = stateWith(i); saver.schedule(); advanceTimeBy(20) }
        assertEquals(0, f.writes.size)
        assertTrue(saver.pending)
        // The last schedule was at 80 ms, so the write is due at 330 ms, not 250 ms.
        advanceTimeBy(200); runCurrent()
        assertEquals(0, f.writes.size)
        advanceTimeBy(51); runCurrent()
        assertEquals(listOf(json(5)), f.writes)
        assertFalse(saver.pending)
        advanceTimeBy(5000)
        assertEquals(1, f.writes.size)
    }

    @Test fun `important writes after 700 ms, not before`() = runTest {
        val f = FakeWriter(this)
        val saver = saver(f, { stateWith(1) })
        saver.important()
        advanceTimeBy(699); runCurrent()
        assertEquals(0, f.writes.size)
        advanceTimeBy(1); runCurrent()
        assertEquals(listOf(json(1)), f.writes)
    }

    @Test fun `single flight`() = runTest {
        val f = FakeWriter(this)
        var state = stateWith(1)
        val saver = saver(f, { state })
        val release = f.hold()
        saver.schedule()
        advanceTimeBy(251); runCurrent()
        assertEquals(1, f.attemptsAt.size) // the first write started and is held open
        state = stateWith(2); saver.schedule(); advanceTimeBy(251)
        state = stateWith(3); saver.schedule(); advanceTimeBy(1000); runCurrent()
        assertEquals(1, f.attemptsAt.size) // nothing starts while the first write runs
        release(); runCurrent()
        assertEquals(listOf(json(1), json(3)), f.writes)
        advanceTimeBy(5000)
        assertEquals(2, f.attemptsAt.size)
        assertFalse(saver.pending)
    }

    @Test fun `write during write saves latest`() = runTest {
        val f = FakeWriter(this)
        var state = stateWith(1)
        val saver = saver(f, { state })
        val release = f.hold()
        saver.important(); advanceTimeBy(701); runCurrent()
        state = stateWith(2); saver.schedule(); runCurrent()
        state = stateWith(3); saver.schedule(); runCurrent()
        release(); advanceTimeBy(1000); runCurrent()
        assertEquals(listOf(json(1), json(3)), f.writes)
    }

    @Test fun `retry never writes stale state`() = runTest {
        val f = FakeWriter(this)
        var state = stateWith(1)
        val fails = mutableListOf<Int>()
        val saver = saver(f, { state }, fails)
        f.failNext = 1
        saver.schedule(); advanceTimeBy(251); runCurrent()
        assertEquals(listOf(1), fails)
        state = stateWith(2)
        advanceTimeBy(1000); runCurrent()
        assertEquals(listOf(json(2)), f.writes)
    }

    @Test fun `failures back off 1, 2, 4 s and are counted`() = runTest {
        val f = FakeWriter(this)
        val fails = mutableListOf<Int>()
        val saver = saver(f, { stateWith(1) }, fails)
        f.failNext = Int.MAX_VALUE
        saver.schedule()
        advanceTimeBy(250 + 1000 + 2000 + 4000 + 1); runCurrent()
        val t0 = f.attemptsAt[0]
        assertEquals(listOf(0L, 1000, 3000, 7000), f.attemptsAt.take(4).map { it - t0 })
        assertEquals(listOf(1, 2, 3, 4), fails)
        assertEquals(0, f.writes.size)
        assertTrue(saver.pending)
        f.failNext = 0
        saver.flush() // stop the retry loop so runTest can end
    }

    @Test fun `reports ok after a good write that follows failures`() = runTest {
        val f = FakeWriter(this)
        val fails = mutableListOf<Int>()
        val saver = saver(f, { stateWith(1) }, fails)
        f.failNext = 3
        saver.schedule()
        advanceTimeBy(250 + 1000 + 2000 + 4000 + 1); runCurrent()
        assertEquals(listOf(1, 2, 3, 0), fails)
        assertEquals(listOf(json(1)), f.writes)
    }

    @Test fun `flush writes immediately when dirty, no-op when clean`() = runTest {
        val writes = mutableListOf<String>()
        val store = object : DocStore {
            override fun read(): String? = writes.lastOrNull()
            override fun write(json: String) { writes += json }
        }
        val saver = Saver(this, { stateWith(7) }, store, onFail = {}, onOk = {}, io = StandardTestDispatcher(testScheduler))
        saver.flush()
        assertEquals(0, writes.size)
        saver.schedule()
        assertTrue(saver.pending)
        saver.flush()
        assertEquals(listOf(json(7)), writes)
        assertFalse(saver.pending)
        saver.flush()
        assertEquals(1, writes.size)
    }
}
