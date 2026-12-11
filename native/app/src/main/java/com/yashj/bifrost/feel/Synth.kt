package com.yashj.bifrost.feel

import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SoundName { Tap, Open, Close, On, Off, Done, NoteOpen }

/**
 * The marimba kit of src/feedback/sound.ts, rendered to PCM ahead of time (SoundPool plays it with little delay).
 * Same maths: C-major pentatonic, partials [1,1,sine] [4,.16,sine] [2,.1,triangle], per-note lowpass 2600 × bright,
 * a 0.19 s echo (feedback .28, lowpass 1700, wet .22), then a soft compressor (−20 dB, 3:1) with make-up gain.
 */
object Synth {
    private val PENTA = doubleArrayOf(261.63, 293.66, 329.63, 392.0, 440.0)

    /** The nearest C-pentatonic note to f, over octaves −2..+3 (prototype `snap`). */
    fun snap(f: Double): Double {
        var best = f
        var dm = 9.0
        for (o in -2..3) for (p in PENTA) {
            val n = p * 2.0.pow(o)
            val d = abs(ln(n / f))
            if (d < dm) { dm = d; best = n }
        }
        return best
    }

    private class Note(val f: Double, val at: Double = 0.0, val dur: Double = 0.45, val vol: Double = 0.13, val bright: Double = 1.0)

    private val NOTES: Map<SoundName, List<Note>> = mapOf(
        SoundName.Tap to listOf(Note(880.0, dur = 0.25, vol = 0.07, bright = 0.7)),
        SoundName.Open to listOf(Note(523.25, dur = 0.55, vol = 0.09), Note(783.99, at = 0.07, dur = 0.65, vol = 0.08)),
        SoundName.Close to listOf(Note(659.25, dur = 0.45, vol = 0.08), Note(392.0, at = 0.06, dur = 0.55, vol = 0.08)),
        SoundName.On to listOf(Note(783.99, dur = 0.6, vol = 0.12), Note(1174.66, at = 0.06, dur = 0.5, vol = 0.05)),
        SoundName.Off to listOf(Note(329.63, dur = 0.35, vol = 0.09, bright = 0.45)),
        // N8: the note opening, a deep chime an octave under Open: C4 then G4, ringing longer.
        SoundName.NoteOpen to listOf(Note(261.63, dur = 0.9, vol = 0.11), Note(392.0, at = 0.08, dur = 0.9, vol = 0.09)),
        SoundName.Done to listOf(523.25, 659.25, 783.99, 1046.5, 1318.5).mapIndexed { i, f -> Note(f, at = i * 0.09, dur = 1.2, vol = 0.1) },
    )

    private enum class Wave { Sine, Triangle }
    private class Partial(val mult: Double, val gain: Double, val wave: Wave)
    private val PARTIALS = listOf(Partial(1.0, 1.0, Wave.Sine), Partial(4.0, 0.16, Wave.Sine), Partial(2.0, 0.1, Wave.Triangle))

    private fun osc(wave: Wave, phase: Double) = when (wave) {
        Wave.Sine -> sin(2 * PI * phase)
        Wave.Triangle -> 2 / PI * asin(sin(2 * PI * phase))
    }

    /** Web Audio exponentialRampToValueAtTime from v0 at t0 to v1 at t1, held at v1 after. */
    private fun expRamp(v0: Double, v1: Double, t0: Double, t1: Double, t: Double) =
        if (t >= t1) v1 else v0 * (v1 / v0).pow((t - t0) / (t1 - t0))

    /** RBJ biquad lowpass; Q 1.122 is Web Audio's default 1 dB. */
    private class Lowpass(cutoff: Double, rate: Int, q: Double = 1.122) {
        private val b0: Double; private val b1: Double; private val b2: Double; private val a1: Double; private val a2: Double
        private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0
        init {
            val w = 2 * PI * minOf(cutoff, rate * 0.45) / rate
            val alpha = sin(w) / (2 * q)
            val a0 = 1 + alpha
            b0 = (1 - cos(w)) / 2 / a0; b1 = (1 - cos(w)) / a0; b2 = b0
            a1 = -2 * cos(w) / a0; a2 = (1 - alpha) / a0
        }
        fun process(x: Double): Double {
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            return y
        }
    }

    private fun renderNote(n: Note, out: DoubleArray, rate: Int) {
        val start = (n.at * rate).roundToInt()
        val end = minOf(out.size, ((n.at + n.dur + 0.05) * rate).roundToInt())
        val lp = Lowpass(2600 * n.bright, rate)
        for (i in start until end) {
            val t = (i - start).toDouble() / rate
            var x = 0.0
            for (p in PARTIALS) {
                val decayTo = if (p.mult > 1) n.dur * 0.35 else n.dur
                x += osc(p.wave, n.f * p.mult * t) * expRamp(p.gain, 0.0005, 0.0, decayTo, t)
            }
            val env = if (t < 0.01) n.vol * t / 0.01 else expRamp(n.vol, 0.0008, 0.01, n.dur, t)
            out[i] += lp.process(x) * env
        }
    }

    /** The master bus: echo, then the compressor with make-up gain, then 16-bit PCM with a 5 ms fade-out. */
    private fun master(dry: DoubleArray, rate: Int): ShortArray {
        val delay = DoubleArray((0.19 * rate).roundToInt())
        val echoLp = Lowpass(1700.0, rate)
        var di = 0
        val attack = 1 - kotlin.math.exp(-1.0 / (0.003 * rate))
        val release = 1 - kotlin.math.exp(-1.0 / (0.25 * rate))
        var env = 0.0
        val makeup = 2.5 // what Web Audio's compressor adds back for −20 dB, 3:1, knee 30
        val fade = (0.005 * rate).roundToInt()
        return ShortArray(dry.size) { i ->
            val l = echoLp.process(delay[di])
            delay[di] = dry[i] + 0.28 * l
            di = (di + 1) % delay.size
            val x = dry[i] + 0.22 * l
            val a = abs(x)
            env += (a - env) * if (a > env) attack else release
            val db = 20 * log10(maxOf(env, 1e-9))
            val gain = if (db > -20) 10.0.pow(((-20 + (db + 20) / 3) - db) / 20) else 1.0
            val tail = if (i >= dry.size - fade) (dry.size - 1 - i).toDouble() / fade else 1.0
            (x * gain * makeup * tail).coerceIn(-1.0, 1.0).times(32767).roundToInt().toShort()
        }
    }

    fun render(name: SoundName, rate: Int = 44100): ShortArray {
        val notes = NOTES.getValue(name)
        val dry = DoubleArray((notes.maxOf { it.at + it.dur + 0.05 } * rate).roundToInt())
        for (n in notes) renderNote(n, dry, rate)
        return master(dry, rate)
    }

    /** The hold's rising tone: triangle 261.63 → 523.25 Hz over 0.65 s, lowpass 900, fading in to 0.05 over 0.6 s. */
    fun swell(ms: Int, rate: Int = 44100): ShortArray {
        val dry = DoubleArray(ms * rate / 1000)
        val lp = Lowpass(900.0, rate)
        var phase = 0.0
        for (i in dry.indices) {
            val t = i.toDouble() / rate
            phase += expRamp(261.63, 523.25, 0.0, 0.65, t) / rate
            val g = 0.05 * minOf(1.0, t / 0.6)
            dry[i] = lp.process(osc(Wave.Triangle, phase)) * g
        }
        return master(dry, rate)
    }

    /** 16-bit mono PCM as a WAV file. */
    fun wav(pcm: ShortArray, rate: Int = 44100): ByteArray {
        val out = ByteArrayOutputStream(44 + pcm.size * 2)
        fun int(v: Int) = repeat(4) { out.write(v shr (8 * it) and 0xff) }
        fun short(v: Int) = repeat(2) { out.write(v shr (8 * it) and 0xff) }
        out.write("RIFF".toByteArray()); int(36 + pcm.size * 2); out.write("WAVE".toByteArray())
        out.write("fmt ".toByteArray()); int(16); short(1); short(1); int(rate); int(rate * 2); short(2); short(16)
        out.write("data".toByteArray()); int(pcm.size * 2)
        for (s in pcm) short(s.toInt())
        return out.toByteArray()
    }
}
