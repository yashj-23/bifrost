package com.yashj.bifrost.feel

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * N7 Round 2: sound styles that differ in gesture, not only in instrument. Each style writes its own six sounds from
 * small building blocks (a tone with overtones, pitch glide, vibrato or FM; a band of noise that can sweep), then goes
 * through the same master bus (room echo + soft compressor) as the marimba.
 */
class Style(val id: String, val name: String, val room: Kit, val gain: Double, val sounds: Map<SoundName, (Bus) -> Unit>)

/** A dry buffer to add voices to. Noise is seeded, so a style always renders the same. */
class Bus(val rate: Int, seconds: Double) {
    val out = DoubleArray((seconds * rate).roundToInt())
    /** Scales every voice added; lets a style borrow another style's sound at that style's level. */
    var level = 1.0
    private val rnd = java.util.Random(7)

    /** A tone. `from` starts the pitch at f × from and settles in `glide` s; `fm` is a bell/EP index that fades. */
    fun tone(
        at: Double, f: Double, dur: Double, vol: Double, attack: Double = 0.004, overtones: List<Pair<Double, Double>> = emptyList(),
        from: Double = 1.0, glide: Double = 0.03, vibrato: Double = 0.0, fm: Double = 0.0, lowpass: Double = 8000.0,
    ) {
        val start = (at * rate).roundToInt()
        val end = minOf(out.size, ((at + dur + 0.03) * rate).roundToInt())
        val lp = Lp(lowpass, rate)
        var phase = 0.0
        for (i in start until end) {
            val t = (i - start).toDouble() / rate
            val fNow = f * (1 + (from - 1) * exp(-t / glide)) * (1 + vibrato * sin(2 * PI * 5.0 * t))
            phase += fNow / rate
            val mod = if (fm > 0) fm * exp(-t / (dur * 0.25)) * sin(2 * PI * phase) else 0.0
            var x = sin(2 * PI * phase + mod)
            for ((m, g) in overtones) x += g * exp(-t / (dur * 0.3 / m)) * sin(2 * PI * phase * m)
            val env = if (t < attack) t / attack else exp(-6.9 * (t - attack) / dur)
            out[i] += lp.step(x) * env * vol * level
        }
    }

    /** A band of noise around `f0` sweeping to `f1` (Hz), `q` wide; a click when short, a swoosh when long. */
    fun noise(at: Double, dur: Double, vol: Double, f0: Double, f1: Double = f0, q: Double = 2.0, attack: Double = 0.002, swell: Boolean = false) {
        val start = (at * rate).roundToInt()
        val end = minOf(out.size, ((at + dur + 0.02) * rate).roundToInt())
        val bp = Bp(rate)
        for (i in start until end) {
            val t = (i - start).toDouble() / rate
            if ((i - start) % 32 == 0) bp.set(f0 * (f1 / f0).pow(minOf(1.0, t / dur)), q)
            // A swoosh rises and falls; a click starts at once and dies.
            val env = if (swell) sin(PI * minOf(1.0, t / dur)).pow(1.5) else if (t < attack) t / attack else exp(-6.9 * (t - attack) / dur)
            out[i] += bp.step(rnd.nextGaussian() * 0.5) * env * vol * level
        }
    }

    private class Lp(cut: Double, rate: Int) {
        private val a = 1 - exp(-2 * PI * minOf(cut, rate * 0.45) / rate)
        private var y = 0.0
        fun step(x: Double): Double { y += a * (x - y); return y }
    }

    private class Bp(val rate: Int) {
        private var b0 = 0.0; private var b2 = 0.0; private var a1 = 0.0; private var a2 = 0.0
        private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0
        fun set(f: Double, q: Double) {
            val w = 2 * PI * minOf(f, rate * 0.45) / rate
            val alpha = sin(w) / (2 * q)
            val a0 = 1 + alpha
            b0 = alpha / a0; b2 = -alpha / a0; a1 = -2 * cos(w) / a0; a2 = (1 - alpha) / a0
        }
        fun step(x: Double): Double {
            val y = b0 * x + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            return y
        }
    }
}

object Styles {
    private const val C5 = 523.25; private const val D5 = 587.33; private const val E5 = 659.25
    private const val G5 = 783.99; private const val A5 = 880.0; private const val C6 = 1046.5
    private const val B4 = 493.88; private const val F5 = 698.46

    private fun room(delay: Double, fb: Double, wet: Double, lp: Double = 1800.0) =
        Kit("room", "room", emptyList(), echoDelay = delay, echoFeedback = fb, echoWet = wet, echoLowpass = lp)

    /** Short band-passed clicks with a tiny body, like a good phone keyboard; Done blooms into a soft chord. */
    val CLICK = Style("t1", "Tactile click", room(0.07, 0.08, 0.05), 0.55, mapOf(
        SoundName.Tap to { b -> b.noise(0.0, 0.012, 0.9, 3200.0, q = 1.4); b.tone(0.0, 190.0, 0.03, 0.25) },
        SoundName.Open to { b -> b.noise(0.0, 0.012, 0.8, 2600.0, q = 1.4); b.noise(0.055, 0.014, 0.9, 4200.0, q = 1.4); b.tone(0.055, 1318.5, 0.12, 0.05) },
        SoundName.Close to { b -> b.noise(0.0, 0.012, 0.9, 4000.0, q = 1.4); b.noise(0.05, 0.016, 0.8, 2200.0, q = 1.4); b.tone(0.05, 170.0, 0.04, 0.22) },
        SoundName.On to { b -> b.noise(0.0, 0.01, 0.9, 3600.0, q = 1.6); b.tone(0.008, G5 * 2, 0.22, 0.09); b.tone(0.008, C6 * 2, 0.15, 0.03) },
        SoundName.Off to { b -> b.noise(0.0, 0.014, 0.8, 1500.0, q = 1.2); b.tone(0.0, 160.0, 0.05, 0.25) },
        SoundName.Done to { b -> b.noise(0.0, 0.01, 0.9, 3600.0, q = 1.6); for ((i, f) in listOf(C5, E5, G5, C6).withIndex()) b.tone(0.02 + i * 0.03, f, 0.9, 0.05, attack = 0.03) },
    ))

    /** Round water drops: a sine that leaps up in pitch and dies fast; Done is a little run of drops. */
    val DROP = Style("t2", "Water drop", room(0.11, 0.18, 0.12, 2400.0), 0.62, mapOf(
        SoundName.Tap to { b -> b.tone(0.0, 900.0, 0.07, 0.3, attack = 0.002, from = 0.45, glide = 0.012) },
        SoundName.Open to { b -> b.tone(0.0, 700.0, 0.08, 0.26, attack = 0.002, from = 0.5, glide = 0.012); b.tone(0.07, 1050.0, 0.1, 0.24, attack = 0.002, from = 0.5, glide = 0.012) },
        SoundName.Close to { b -> b.tone(0.0, 1000.0, 0.08, 0.24, attack = 0.002, from = 0.5, glide = 0.012); b.tone(0.07, 620.0, 0.1, 0.26, attack = 0.002, from = 0.5, glide = 0.014) },
        SoundName.On to { b -> b.tone(0.0, 1180.0, 0.12, 0.3, attack = 0.002, from = 0.45, glide = 0.01); b.tone(0.0, 2360.0, 0.05, 0.05) },
        SoundName.Off to { b -> b.tone(0.0, 420.0, 0.09, 0.3, attack = 0.002, from = 1.6, glide = 0.02) },
        SoundName.Done to { b -> for ((i, f) in listOf(700.0, 880.0, 1050.0, 1400.0).withIndex()) b.tone(i * 0.075, f, 0.12, 0.25, attack = 0.002, from = 0.5, glide = 0.012); b.tone(0.3, C6, 0.8, 0.05, attack = 0.05) },
    ))

    /** Wood blocks and paper: a hollow knock with a woody overtone; open and close are paper slides. */
    val WOOD = Style("t3", "Wood & paper", room(0.09, 0.12, 0.08, 1500.0), 0.61, mapOf(
        SoundName.Tap to { b -> b.tone(0.0, 820.0, 0.06, 0.28, attack = 0.001, overtones = listOf(2.7 to 0.3, 4.1 to 0.12)); b.noise(0.0, 0.006, 0.4, 2500.0) },
        SoundName.Open to { b -> b.noise(0.0, 0.17, 0.5, 900.0, 3800.0, q = 0.9, swell = true); b.tone(0.15, 980.0, 0.07, 0.2, attack = 0.001, overtones = listOf(2.7 to 0.3)) },
        SoundName.Close to { b -> b.noise(0.0, 0.17, 0.5, 3600.0, 800.0, q = 0.9, swell = true); b.tone(0.15, 640.0, 0.08, 0.22, attack = 0.001, overtones = listOf(2.7 to 0.3)) },
        SoundName.On to { b -> b.tone(0.0, 980.0, 0.07, 0.25, attack = 0.001, overtones = listOf(2.7 to 0.3)); b.tone(0.06, 1310.0, 0.09, 0.25, attack = 0.001, overtones = listOf(2.7 to 0.3)) },
        SoundName.Off to { b -> b.tone(0.0, 520.0, 0.07, 0.28, attack = 0.001, overtones = listOf(2.7 to 0.25)) },
        SoundName.Done to { b -> for ((i, f) in listOf(660.0, 820.0, 980.0, 1310.0).withIndex()) b.tone(i * 0.08, f, 0.09, 0.24, attack = 0.001, overtones = listOf(2.7 to 0.3)); b.noise(0.34, 0.3, 0.25, 2000.0, 6000.0, q = 0.8, swell = true) },
    ))

    /** Air: soft breaths and swooshes that rise to open and fall to close, with a faint chime on ticks. */
    val AIR = Style("t4", "Airy swoosh", room(0.16, 0.25, 0.2, 2600.0), 0.69, mapOf(
        SoundName.Tap to { b -> b.noise(0.0, 0.06, 0.45, 2400.0, 3200.0, q = 1.2, swell = true) },
        SoundName.Open to { b -> b.noise(0.0, 0.28, 0.55, 500.0, 4500.0, q = 1.1, swell = true) },
        SoundName.Close to { b -> b.noise(0.0, 0.26, 0.55, 4500.0, 500.0, q = 1.1, swell = true) },
        SoundName.On to { b -> b.noise(0.0, 0.12, 0.4, 1800.0, 5000.0, q = 1.2, swell = true); b.tone(0.06, A5 * 2, 0.5, 0.06, attack = 0.01) },
        SoundName.Off to { b -> b.noise(0.0, 0.12, 0.4, 3000.0, 900.0, q = 1.2, swell = true) },
        SoundName.Done to { b -> b.noise(0.0, 0.5, 0.45, 600.0, 7000.0, q = 1.0, swell = true); for ((i, f) in listOf(G5, C6, E5 * 2).withIndex()) b.tone(0.25 + i * 0.06, f, 1.2, 0.045, attack = 0.04) },
    ))

    /** Warm lo-fi keys: slow, round sine-and-triangle notes with a little tape wobble, jazz chords. */
    val LOFI = Style("t5", "Warm lo-fi", room(0.2, 0.22, 0.2, 1100.0), 0.61, mapOf(
        SoundName.Tap to { b -> b.tone(0.0, E5, 0.25, 0.14, attack = 0.012, overtones = listOf(2.0 to 0.15), vibrato = 0.003, lowpass = 1500.0) },
        SoundName.Open to { b -> b.tone(0.0, D5, 0.6, 0.12, attack = 0.02, overtones = listOf(2.0 to 0.15), vibrato = 0.003, lowpass = 1500.0); b.tone(0.08, A5, 0.6, 0.1, attack = 0.02, vibrato = 0.003, lowpass = 1500.0) },
        SoundName.Close to { b -> b.tone(0.0, A5, 0.5, 0.1, attack = 0.02, vibrato = 0.003, lowpass = 1500.0); b.tone(0.08, D5, 0.6, 0.12, attack = 0.02, overtones = listOf(2.0 to 0.15), vibrato = 0.003, lowpass = 1500.0) },
        SoundName.On to { b -> for ((i, f) in listOf(F5, A5, C6, E5 * 2).withIndex()) b.tone(i * 0.025, f, 0.7, 0.07, attack = 0.015, vibrato = 0.003, lowpass = 1700.0) },
        SoundName.Off to { b -> b.tone(0.0, B4, 0.35, 0.14, attack = 0.015, overtones = listOf(2.0 to 0.15), vibrato = 0.004, lowpass = 1100.0) },
        SoundName.Done to { b -> for ((i, f) in listOf(F5 / 2, C5, E5, G5, A5, E5 * 2).withIndex()) b.tone(i * 0.06, f, 1.6, 0.065, attack = 0.02, vibrato = 0.003, lowpass = 1700.0) },
    ))

    /** Electric piano (FM, Rhodes-like): bell-bright at the start, warm after; the "polished app" feel. */
    val KEYS = Style("t6", "Electric piano", room(0.18, 0.2, 0.16, 2200.0), 0.76, mapOf(
        SoundName.Tap to { b -> b.tone(0.0, G5, 0.3, 0.12, attack = 0.003, fm = 1.6) },
        SoundName.Open to { b -> b.tone(0.0, C5, 0.6, 0.11, attack = 0.003, fm = 1.8); b.tone(0.07, G5, 0.6, 0.1, attack = 0.003, fm = 1.8) },
        SoundName.Close to { b -> b.tone(0.0, G5, 0.5, 0.1, attack = 0.003, fm = 1.8); b.tone(0.07, C5, 0.6, 0.11, attack = 0.003, fm = 1.8) },
        SoundName.On to { b -> b.tone(0.0, E5, 0.7, 0.1, attack = 0.003, fm = 2.0); b.tone(0.0, B4 * 2, 0.7, 0.07, attack = 0.003, fm = 2.0) },
        SoundName.Off to { b -> b.tone(0.0, D5 / 2 * 1.0, 0.4, 0.13, attack = 0.003, fm = 1.2) },
        SoundName.Done to { b -> for ((i, f) in listOf(C5, E5, G5, B4 * 2, D5 * 2).withIndex()) b.tone(i * 0.07, f, 1.6, 0.08, attack = 0.003, fm = 2.0) },
    ))

    /** Deep, soft thocks, like a premium keyboard or a phone's best haptic: low, short, with a pitch drop. */
    val THOCK = Style("t7", "Soft thock", room(0.06, 0.05, 0.04, 1200.0), 0.45, mapOf(
        SoundName.Tap to { b -> b.tone(0.0, 220.0, 0.05, 0.5, attack = 0.001, from = 1.8, glide = 0.008); b.noise(0.0, 0.006, 0.25, 1800.0) },
        SoundName.Open to { b -> b.tone(0.0, 200.0, 0.05, 0.45, attack = 0.001, from = 1.8, glide = 0.008); b.tone(0.06, 300.0, 0.06, 0.45, attack = 0.001, from = 1.8, glide = 0.008) },
        SoundName.Close to { b -> b.tone(0.0, 300.0, 0.05, 0.45, attack = 0.001, from = 1.8, glide = 0.008); b.tone(0.06, 190.0, 0.07, 0.5, attack = 0.001, from = 1.8, glide = 0.008) },
        SoundName.On to { b -> b.tone(0.0, 330.0, 0.07, 0.45, attack = 0.001, from = 1.8, glide = 0.008); b.tone(0.01, 1320.0, 0.12, 0.05) },
        SoundName.Off to { b -> b.tone(0.0, 150.0, 0.07, 0.55, attack = 0.001, from = 1.6, glide = 0.01) },
        SoundName.Done to { b -> for ((i, f) in listOf(196.0, 262.0, 330.0, 392.0).withIndex()) b.tone(i * 0.07, f, 0.09, 0.42, attack = 0.001, from = 1.8, glide = 0.008); b.tone(0.28, G5, 0.8, 0.05, attack = 0.03) },
    ))

    val ALL = listOf(CLICK, DROP, WOOD, AIR, LOFI, KEYS, THOCK)

    // Round 3 (Yash's picks): T7's thock for tap and tick off, T6's electric piano for tick on and all done;
    // only open and close change. Rich sounds pitched low and cut short, as game UI designers do.
    private fun at(level: Double, f: (Bus) -> Unit): (Bus) -> Unit = { b -> b.level = level; f(b); b.level = 1.0 }
    private fun from(s: Style, n: SoundName) = at(s.gain, s.sounds.getValue(n))
    private fun picks(id: String, name: String, room: Kit, gain: Double, open: (Bus) -> Unit, close: (Bus) -> Unit) =
        Style(id, name, room, 1.0, mapOf(
            SoundName.Tap to from(THOCK, SoundName.Tap), SoundName.Off to from(THOCK, SoundName.Off),
            SoundName.On to from(KEYS, SoundName.On), SoundName.Done to from(KEYS, SoundName.Done),
            SoundName.Open to at(gain, open), SoundName.Close to at(gain, close),
        ))

    private val felt = listOf(2.0 to 0.35, 3.0 to 0.12)
    private const val D3 = 146.83; private const val G3 = 196.0; private const val A3 = 220.0; private const val C3 = 130.81

    val R1 = picks("r1", "Low felt piano", room(0.14, 0.15, 0.12, 1000.0), 0.22,
        { b -> b.tone(0.0, C3, 0.55, 0.32, attack = 0.006, overtones = felt, lowpass = 900.0); b.tone(0.06, G3, 0.6, 0.3, attack = 0.006, overtones = felt, lowpass = 900.0) },
        { b -> b.tone(0.0, G3, 0.5, 0.3, attack = 0.006, overtones = felt, lowpass = 900.0); b.tone(0.06, C3, 0.65, 0.32, attack = 0.006, overtones = felt, lowpass = 900.0) })
    val R2 = picks("r2", "Deep swell", room(0.12, 0.12, 0.1, 900.0), 0.25,
        { b -> b.tone(0.0, 110.0, 0.28, 0.5, attack = 0.03, from = 0.7, glide = 0.07); b.noise(0.0, 0.22, 0.3, 250.0, 1100.0, q = 0.8, swell = true) },
        { b -> b.tone(0.0, 98.0, 0.28, 0.5, attack = 0.03, from = 1.4, glide = 0.07); b.noise(0.0, 0.22, 0.3, 1100.0, 250.0, q = 0.8, swell = true) })
    val R3 = picks("r3", "Low electric piano", room(0.18, 0.2, 0.16, 1600.0), 0.4,
        { b -> b.tone(0.0, D3, 0.6, 0.22, attack = 0.004, fm = 1.4, lowpass = 1800.0); b.tone(0.05, A3, 0.6, 0.2, attack = 0.004, fm = 1.4, lowpass = 1800.0) },
        { b -> b.tone(0.0, A3, 0.5, 0.2, attack = 0.004, fm = 1.4, lowpass = 1800.0); b.tone(0.05, D3, 0.65, 0.22, attack = 0.004, fm = 1.4, lowpass = 1800.0) })
    val R4 = picks("r4", "Muted wood & air", room(0.09, 0.1, 0.07, 1200.0), 0.63,
        { b -> b.noise(0.0, 0.16, 0.35, 300.0, 1600.0, q = 0.8, swell = true); b.tone(0.12, 300.0, 0.09, 0.4, attack = 0.001, overtones = listOf(2.7 to 0.2), lowpass = 1300.0) },
        { b -> b.noise(0.0, 0.16, 0.35, 1600.0, 300.0, q = 0.8, swell = true); b.tone(0.12, 220.0, 0.1, 0.42, attack = 0.001, overtones = listOf(2.7 to 0.2), lowpass = 1100.0) })
    val R5 = picks("r5", "Tape glide", room(0.08, 0.08, 0.06, 1200.0), 0.42,
        { b -> b.tone(0.0, 200.0, 0.14, 0.5, attack = 0.002, from = 0.6, glide = 0.04); b.tone(0.03, 400.0, 0.3, 0.08, attack = 0.01, fm = 0.8) },
        { b -> b.tone(0.0, 150.0, 0.16, 0.5, attack = 0.002, from = 1.6, glide = 0.04); b.tone(0.03, 300.0, 0.3, 0.08, attack = 0.01, fm = 0.8) })
    val R6 = picks("r6", "Thock + soft tone", room(0.12, 0.12, 0.1, 1500.0), 0.62,
        { b -> b.tone(0.0, 200.0, 0.05, 0.45, attack = 0.001, from = 1.8, glide = 0.008); b.tone(0.04, G3 * 2, 0.45, 0.1, attack = 0.008, fm = 0.6, lowpass = 2000.0) },
        { b -> b.tone(0.0, 250.0, 0.05, 0.45, attack = 0.001, from = 1.8, glide = 0.008); b.tone(0.04, G3, 0.5, 0.12, attack = 0.008, fm = 0.6, lowpass = 1500.0) })
    val ROUND3 = listOf(R1, R2, R3, R4, R5, R6)

    fun render(s: Style, name: SoundName, rate: Int = 44100): ShortArray {
        val b = Bus(rate, 2.4)
        s.sounds.getValue(name)(b)
        var last = b.out.size
        while (last > 1 && kotlin.math.abs(b.out[last - 1]) < 1e-5) last--
        val dry = b.out.copyOf(minOf(b.out.size, last + (s.room.echoDelay * rate * 3).roundToInt()))
        for (i in dry.indices) dry[i] *= s.gain
        return Synth.master(dry, rate, s.room)
    }
}
