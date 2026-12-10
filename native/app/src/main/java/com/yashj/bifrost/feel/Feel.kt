package com.yashj.bifrost.feel

/** The moments that get a sound and a haptic (TECH-DESIGN §7). N0 Task 12 adds the Android player. */
enum class Moment { Tap, Open, Close, On, Off, Done, HoldStart }

/** The Settings switches (DESIGN §1.8): sound on/off, its volume (0–1) and vibration on/off. */
data class FeelPrefs(val sound: Boolean = true, val volume: Float = 1f, val vibration: Boolean = true)

interface Feel {
    fun play(m: Moment)
    /** Starts the rising hold sound; call the result to stop it early. */
    fun hold(): () -> Unit
    /** Takes the Settings switches; they apply from the next sound. */
    fun prefs(p: FeelPrefs) {}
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
    fun play(name: SoundName, volume: Float)
    /** Starts the hold swell; the result fades it out. */
    fun swell(volume: Float): () -> Unit
}

interface Haptics {
    /** Plays an on/off pattern; the result cancels it. */
    fun pattern(ms: LongArray): () -> Unit
}

/**
 * One call per moment: sound + haptic pattern, as the Settings switches allow (DESIGN §1.8 brings back the sound,
 * volume and vibration settings the web dropped in v0.2.1). Sound never crashes a tap.
 */
class FeelCore(private val player: SoundPlayer, private val haptics: Haptics) : Feel {
    @Volatile private var p = FeelPrefs()

    override fun prefs(p: FeelPrefs) { this.p = p }

    override fun play(m: Moment) {
        val p = p
        // HoldStart has no one-shot sound: the swell needs a stop, so it lives in hold().
        if (m != Moment.HoldStart && p.sound) runCatching { player.play(SoundName.valueOf(m.name), p.volume) }
        if (p.vibration) runCatching { haptics.pattern(HAPTICS.getValue(m)) }
    }

    override fun hold(): () -> Unit {
        val p = p
        val stopSwell = if (p.sound) runCatching { player.swell(p.volume) }.getOrDefault {} else ({})
        val stopBuzz = if (p.vibration) runCatching { haptics.pattern(HAPTICS.getValue(Moment.HoldStart)) }.getOrDefault {} else ({})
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
