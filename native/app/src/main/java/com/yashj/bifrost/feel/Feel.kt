package com.yashj.bifrost.feel

/** The moments that get a sound and a haptic (TECH-DESIGN §7). N0 Task 12 adds the Android player. */
enum class Moment { Tap, Open, Close, On, Off, Done, HoldStart }

interface Feel {
    fun play(m: Moment)
    /** Starts the rising hold sound; call the result to stop it early. */
    fun hold(): () -> Unit
}

/** Vibration patterns from the prototype's buzz() calls (on, off, on… in ms), as in src/feedback/feedback.ts. */
val HAPTICS: Map<Moment, LongArray> = mapOf(
    Moment.Tap to longArrayOf(5),
    Moment.Open to longArrayOf(7),
    Moment.Close to longArrayOf(5),
    Moment.On to longArrayOf(10, 40, 14),
    Moment.Off to longArrayOf(7),
    Moment.Done to longArrayOf(12, 60, 12, 60, 30),
    Moment.HoldStart to longArrayOf(4, 140, 4, 140, 4, 140, 4),
)

interface SoundPlayer {
    fun play(name: SoundName)
    /** Starts the hold swell; the result fades it out. */
    fun swell(): () -> Unit
}

interface Haptics {
    /** Plays an on/off pattern; the result cancels it. */
    fun pattern(ms: LongArray): () -> Unit
}

/**
 * One call per moment: sound + haptic pattern. Since web v0.2.1 (Yash, 2026-12-07) there are no Sound or Vibration
 * settings: sound always plays at full volume and vibration is always on. Sound never crashes a tap.
 */
class FeelCore(private val player: SoundPlayer, private val haptics: Haptics) : Feel {
    override fun play(m: Moment) {
        // HoldStart has no one-shot sound: the swell needs a stop, so it lives in hold().
        if (m != Moment.HoldStart) runCatching { player.play(SoundName.valueOf(m.name)) }
        runCatching { haptics.pattern(HAPTICS.getValue(m)) }
    }

    override fun hold(): () -> Unit {
        val stopSwell = runCatching { player.swell() }.getOrDefault {}
        val stopBuzz = runCatching { haptics.pattern(HAPTICS.getValue(Moment.HoldStart)) }.getOrDefault {}
        var done = false
        return {
            if (!done) {
                done = true
                runCatching(stopSwell)
                runCatching(stopBuzz)
            }
        }
    }
}

/** Records what was played (tests). */
class FakeFeel : Feel {
    val played = mutableListOf<Moment>()
    var holds = 0
    var stops = 0
    override fun play(m: Moment) { played += m }
    override fun hold(): () -> Unit { holds++; return { stops++ } }
}
