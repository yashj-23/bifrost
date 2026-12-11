package com.yashj.bifrost.feel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of src/feedback/feedback.test.ts: one call per moment, sound + haptic pattern.
class FeelTest {
    private class FakePlayer : SoundPlayer {
        val played = mutableListOf<SoundName>()
        val volumes = mutableListOf<Float>()
        var swells = 0; var swellStops = 0
        override fun play(name: SoundName, volume: Float) { played += name; volumes += volume }
        override fun swell(volume: Float): () -> Unit { swells++; volumes += volume; return { swellStops++ } }
    }
    private class FakeHaptics : Haptics {
        val patterns = mutableListOf<List<Long>>()
        var cancels = 0
        override fun pattern(ms: LongArray): () -> Unit { patterns += ms.toList(); return { cancels++ } }
        val beatRuns = mutableListOf<List<Beat>>()
        var thuds = 0
        override fun beats(b: List<Beat>): () -> Unit { beatRuns += b; return { cancels++ } }
        override fun thud() { thuds++ }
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
            override fun play(name: SoundName, volume: Float) = error("no audio")
            override fun swell(volume: Float): () -> Unit = error("no audio")
        }, haptics)
        f.play(Moment.Done)
        f.hold()()
        assertEquals(2, haptics.patterns.size)
    }

    // Settings (DESIGN §1.8): sound, volume and vibration.
    @Test fun `sound off plays nothing but still buzzes`() {
        feel.prefs(FeelPrefs(sound = false, volume = 1f, vibration = true))
        feel.play(Moment.Done); feel.hold()()
        assertEquals(emptyList(), player.played)
        assertEquals(0, player.swells)
        assertEquals(2, haptics.patterns.size)
    }

    @Test fun `volume reaches the player`() {
        feel.prefs(FeelPrefs(sound = true, volume = .4f, vibration = true))
        feel.play(Moment.Tap); feel.hold()
        assertEquals(listOf(.4f, .4f), player.volumes)
    }

    @Test fun `vibration off plays the sound but no buzz`() {
        feel.prefs(FeelPrefs(sound = true, volume = 1f, vibration = false))
        feel.play(Moment.Done); feel.hold()()
        assertEquals(listOf(SoundName.Done), player.played)
        assertEquals(emptyList(), haptics.patterns)
    }

    // N8: the note hold (Yash's feel B): heartbeat ticks that speed up and grow, no sound; a thud and low chime at open.
    @Test fun `heartbeat speeds up and gets stronger within the hold`() {
        val b = heartbeat(4000)
        assertEquals(0L, b.first().atMs)
        assertTrue(b.all { it.atMs < 4000 })
        val gaps = b.zipWithNext { x, y -> y.atMs - x.atMs }
        assertTrue(gaps.zipWithNext().all { (x, y) -> y < x || y == 180L }, "gaps $gaps")
        assertTrue(gaps.last() >= 180L)
        assertTrue(b.zipWithNext().all { (x, y) -> y.strength >= x.strength })
        assertEquals(0.35f, b.first().strength, 0.01f)
        assertTrue(b.last().strength <= 0.8f)
    }

    @Test fun `noteHold plays the heartbeat and no sound, and stops once`() {
        val stop = feel.noteHold()
        assertEquals(listOf(heartbeat(4000)), haptics.beatRuns)
        assertEquals(emptyList(), player.played); assertEquals(0, player.swells)
        stop(); stop()
        assertEquals(1, haptics.cancels)
    }

    @Test fun `noteHold respects vibration off`() {
        feel.prefs(FeelPrefs(vibration = false))
        feel.noteHold()()
        assertEquals(emptyList(), haptics.beatRuns)
    }

    @Test fun `NoteOpen plays the low chime and a thud`() {
        feel.play(Moment.NoteOpen)
        assertEquals(listOf(SoundName.NoteOpen), player.played)
        assertEquals(1, haptics.thuds)
        assertEquals(emptyList(), haptics.patterns)
    }
}
