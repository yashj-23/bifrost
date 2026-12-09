package com.yashj.bifrost.feel

import kotlin.test.Test
import kotlin.test.assertEquals

// Port of src/feedback/feedback.test.ts: one call per moment, sound + haptic pattern.
class FeelTest {
    private class FakePlayer : SoundPlayer {
        val played = mutableListOf<SoundName>()
        var swells = 0; var swellStops = 0
        override fun play(name: SoundName) { played += name }
        override fun swell(): () -> Unit { swells++; return { swellStops++ } }
    }
    private class FakeHaptics : Haptics {
        val patterns = mutableListOf<List<Long>>()
        var cancels = 0
        override fun pattern(ms: LongArray): () -> Unit { patterns += ms.toList(); return { cancels++ } }
    }
    private val player = FakePlayer()
    private val haptics = FakeHaptics()
    private val feel = FeelCore(player, haptics)

    @Test fun `maps each moment to its haptic pattern`() {
        for (m in listOf(Moment.Tap, Moment.Open, Moment.Close, Moment.On, Moment.Off, Moment.Done)) feel.play(m)
        assertEquals(listOf(listOf(5L), listOf(7L), listOf(5L), listOf(10L, 40, 14), listOf(7L), listOf(12L, 60, 12, 60, 30)), haptics.patterns)
    }

    @Test fun `each moment plays its sound`() {
        for (m in listOf(Moment.Tap, Moment.Open, Moment.Close, Moment.On, Moment.Off, Moment.Done)) feel.play(m)
        assertEquals(listOf(SoundName.Tap, SoundName.Open, SoundName.Close, SoundName.On, SoundName.Off, SoundName.Done), player.played)
    }

    @Test fun `play HoldStart gives the hold ticks but no swell that could never be stopped`() {
        feel.play(Moment.HoldStart)
        assertEquals(listOf(listOf(4L, 140, 4, 140, 4, 140, 4)), haptics.patterns)
        assertEquals(0, player.swells)
        assertEquals(emptyList(), player.played)
    }

    @Test fun `hold returns a cancel that stops the swell and the haptics once`() {
        val cancel = feel.hold()
        assertEquals(1, player.swells)
        assertEquals(listOf(listOf(4L, 140, 4, 140, 4, 140, 4)), haptics.patterns)
        assertEquals(0 to 0, player.swellStops to haptics.cancels)
        cancel()
        assertEquals(1 to 1, player.swellStops to haptics.cancels)
        cancel() // a second cancel is harmless
        assertEquals(1 to 1, player.swellStops to haptics.cancels)
    }

    @Test fun `a player that throws never crashes a tap`() {
        val f = FeelCore(object : SoundPlayer {
            override fun play(name: SoundName) = error("no audio")
            override fun swell(): () -> Unit = error("no audio")
        }, haptics)
        f.play(Moment.Done)
        f.hold()()
        assertEquals(2, haptics.patterns.size)
    }
}
