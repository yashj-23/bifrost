package com.yashj.bifrost.feel

/** The moments that get a sound and a haptic (TECH-DESIGN §7). N0 Task 12 adds the Android player. */
enum class Moment { Tap, Open, Close, On, Off, Done, HoldStart, NoteOpen }

/** N8: how long the photo ring must be held to open an identity's note. */
const val NOTE_HOLD_MS = 4000L

/** One tick of the note hold's heartbeat: when (ms from the start of the hold) and how strong (0–1). */
data class Beat(val atMs: Long, val strength: Float)

/**
 * The note hold's heartbeat (Yash's feel B): slow at first, then closer and a little stronger. Gaps start at 700 ms
 * and shrink by ×0.82 to a 180 ms floor; strength rises 0.35 → 0.8 over the hold. Only beats inside the hold.
 */
fun heartbeat(totalMs: Long = NOTE_HOLD_MS): List<Beat> {
    val out = mutableListOf<Beat>()
    var at = 0.0
    var gap = 700.0
    while (at < totalMs) {
        out += Beat(at.toLong(), 0.35f + 0.45f * (at / totalMs).toFloat())
        at += gap
        gap = maxOf(180.0, gap * 0.82)
    }
    return out
}

/** The Settings switches (DESIGN §1.8): sound on/off, its volume (0–1) and vibration on/off. */
data class FeelPrefs(val sound: Boolean = true, val volume: Float = 1f, val vibration: Boolean = true)

interface Feel {
    fun play(m: Moment)
    /** Starts the rising hold sound; call the result to stop it early. */
    fun hold(): () -> Unit
    /** N8: starts the note hold's heartbeat (no sound); call the result to stop it. */
    fun noteHold(): () -> Unit = {}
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
    // Used only where the phone has no thud primitive (Haptics.thud's fallback).
    Moment.NoteOpen to longArrayOf(28),
)

interface SoundPlayer {
    fun play(name: SoundName, volume: Float)
    /** Starts the hold swell; the result fades it out. */
    fun swell(volume: Float): () -> Unit
}

interface Haptics {
    /** Plays an on/off pattern; the result cancels it. */
    fun pattern(ms: LongArray): () -> Unit
    /** N8: plays soft ticks at the given times and strengths; the result cancels them. */
    fun beats(b: List<Beat>): () -> Unit {
        if (b.isEmpty()) return {}
        // An 8 ms pulse per beat, the gaps between them as pauses (the heartbeat starts at 0).
        val ms = b.indices.flatMap { i -> if (i < b.lastIndex) listOf(8L, b[i + 1].atMs - b[i].atMs - 8) else listOf(8L) }
        return pattern(ms.toLongArray())
    }
    /** N8: one soft deep thud. */
    fun thud() { pattern(HAPTICS.getValue(Moment.NoteOpen)) }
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
        if (p.vibration) runCatching { if (m == Moment.NoteOpen) haptics.thud() else haptics.pattern(HAPTICS.getValue(m)) }
    }

    override fun noteHold(): () -> Unit {
        val stop = if (p.vibration) runCatching { haptics.beats(heartbeat()) }.getOrDefault {} else ({})
        var done = false
        return { if (!done) { done = true; runCatching(stop) } }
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
    var noteHolds = 0
    var noteStops = 0
    override fun noteHold(): () -> Unit { noteHolds++; return { noteStops++ } }
    override fun play(m: Moment) { played += m }
    override fun hold(): () -> Unit { holds++; return { stops++ } }
}
