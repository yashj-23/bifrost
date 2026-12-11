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

enum class SoundName { Tap, Open, Close, On, Off, Done }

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
        SoundName.Done to listOf(523.25, 659.25, 783.99, 1046.5, 1318.5).mapIndexed { i, f -> Note(f, at = i * 0.09, dur = 1.2, vol = 0.1) },
    )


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

    private fun renderNote(n: Note, out: DoubleArray, rate: Int, k: Kit) {
        val f = n.f * k.pitch
        val dur = n.dur * k.dur
        val vol = n.vol * k.vol
        val start = (n.at * rate).roundToInt()
        val end = minOf(out.size, ((n.at + dur + 0.05) * rate).roundToInt())
        val lp = Lowpass(k.lowpass * n.bright, rate)
        for (i in start until end) {
            val t = (i - start).toDouble() / rate
            // A glide starts the pitch a little high and settles (a soft "pop"); the phase is its exact integral.
            val tt = if (k.glide == 1.0) t else t + (k.glide - 1) * k.glideTime * (1 - kotlin.math.exp(-t / k.glideTime))
            var x = 0.0
            for (p in k.partials) x += osc(p.wave, f * p.mult * tt) * expRamp(p.gain, 0.0005, 0.0, dur * p.decay, t)
            val env = if (t < k.attack) vol * t / k.attack else expRamp(vol, 0.0008, k.attack, dur, t)
            out[i] += lp.process(x) * env
        }
    }

    /** The master bus: echo, then the compressor with make-up gain, then 16-bit PCM with a 5 ms fade-out. */
    internal fun master(dry: DoubleArray, rate: Int, k: Kit): ShortArray {
        val delay = DoubleArray((k.echoDelay * rate).roundToInt())
        val echoLp = Lowpass(k.echoLowpass, rate)
        var di = 0
        val attack = 1 - kotlin.math.exp(-1.0 / (0.003 * rate))
        val release = 1 - kotlin.math.exp(-1.0 / (0.25 * rate))
        var env = 0.0
        val makeup = 2.5 // what Web Audio's compressor adds back for −20 dB, 3:1, knee 30
        val fade = (0.005 * rate).roundToInt()
        return ShortArray(dry.size) { i ->
            val l = echoLp.process(delay[di])
            delay[di] = dry[i] + k.echoFeedback * l
            di = (di + 1) % delay.size
            val x = dry[i] + k.echoWet * l
            val a = abs(x)
            env += (a - env) * if (a > env) attack else release
            val db = 20 * log10(maxOf(env, 1e-9))
            val gain = if (db > -20) 10.0.pow(((-20 + (db + 20) / 3) - db) / 20) else 1.0
            val tail = if (i >= dry.size - fade) (dry.size - 1 - i).toDouble() / fade else 1.0
            (x * gain * makeup * tail).coerceIn(-1.0, 1.0).times(32767).roundToInt().toShort()
        }
    }

    fun render(name: SoundName, rate: Int = 44100, kit: Kit = Kits.MARIMBA): ShortArray {
        val notes = NOTES.getValue(name)
        val dry = DoubleArray((notes.maxOf { it.at + it.dur * kit.dur + 0.05 } * rate).roundToInt())
        for (n in notes) renderNote(n, dry, rate, kit)
        return master(dry, rate, kit)
    }

    /** The hold's rising tone: triangle 261.63 → 523.25 Hz over 0.65 s, lowpass 900, fading in to 0.05 over 0.6 s. */
    fun swell(ms: Int, rate: Int = 44100, kit: Kit = Kits.MARIMBA): ShortArray {
        val dry = DoubleArray(ms * rate / 1000)
        val lp = Lowpass(900.0, rate)
        var phase = 0.0
        for (i in dry.indices) {
            val t = i.toDouble() / rate
            phase += expRamp(261.63, 523.25, 0.0, 0.65, t) * kit.pitch / rate
            val g = 0.05 * minOf(1.0, t / 0.6)
            dry[i] = lp.process(osc(Wave.Triangle, phase)) * g
        }
        return master(dry, rate, kit)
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

enum class Wave { Sine, Triangle }

/** One overtone: its pitch × the note, its level, and how soon it dies away (× the note's length). */
class Partial(val mult: Double, val gain: Double, val wave: Wave = Wave.Sine, val decay: Double = 1.0)

/** A sound kit: the instrument (overtones, attack, tone) and its room (echo); the notes stay the same. */
class Kit(
    val id: String, val name: String, val partials: List<Partial>,
    val attack: Double = 0.01, val lowpass: Double = 2600.0,
    val echoDelay: Double = 0.19, val echoFeedback: Double = 0.28, val echoLowpass: Double = 1700.0, val echoWet: Double = 0.22,
    val pitch: Double = 1.0, val dur: Double = 1.0, val vol: Double = 1.0,
    val glide: Double = 1.0, val glideTime: Double = 0.02,
)

/** The kits for Yash to pick from (N7). MARIMBA is the sound the app has always had. */
object Kits {
    val MARIMBA = Kit("s0", "Marimba (now)", listOf(Partial(1.0, 1.0), Partial(4.0, 0.16, decay = 0.35), Partial(2.0, 0.1, Wave.Triangle, 0.35)))
    val GLASS = Kit(
        "s1", "Soft glass", listOf(Partial(1.0, 1.0), Partial(1.004, 0.45), Partial(2.0, 0.07, decay = 0.3), Partial(3.0, 0.025, decay = 0.2)),
        attack = 0.006, lowpass = 3200.0, echoDelay = 0.13, echoFeedback = 0.18, echoLowpass = 2000.0, echoWet = 0.14, vol = 0.7,
    )
    val FELT = Kit(
        "s2", "Warm felt", listOf(Partial(1.0, 1.0), Partial(2.0, 0.3, Wave.Triangle, 0.5), Partial(3.0, 0.1, decay = 0.3), Partial(4.0, 0.04, decay = 0.2)),
        attack = 0.012, lowpass = 1300.0, echoDelay = 0.17, echoFeedback = 0.2, echoLowpass = 1200.0, echoWet = 0.16, pitch = 0.5, dur = 1.1, vol = 0.95,
    )
    val KALIMBA = Kit(
        "s3", "Kalimba", listOf(Partial(1.0, 1.0), Partial(5.4, 0.18, decay = 0.08), Partial(2.0, 0.06, decay = 0.3)),
        attack = 0.002, lowpass = 3600.0, echoDelay = 0.15, echoFeedback = 0.22, echoLowpass = 1800.0, echoWet = 0.18, dur = 0.9,
    )
    val BELL = Kit(
        "s4", "Airy bell", listOf(Partial(1.0, 1.0), Partial(2.76, 0.22, decay = 0.55), Partial(5.4, 0.08, decay = 0.3), Partial(8.93, 0.03, decay = 0.15)),
        attack = 0.004, lowpass = 4200.0, echoDelay = 0.23, echoFeedback = 0.32, echoLowpass = 2200.0, echoWet = 0.26, dur = 1.4, vol = 0.85,
    )
    val PEBBLE = Kit(
        "s5", "Pebble", listOf(Partial(1.0, 1.0), Partial(2.0, 0.05, decay = 0.3)),
        attack = 0.003, lowpass = 2400.0, echoDelay = 0.08, echoFeedback = 0.1, echoLowpass = 1500.0, echoWet = 0.06, dur = 0.45, vol = 1.35,
        glide = 1.18, glideTime = 0.02,
    )
    val ALL = listOf(MARIMBA, GLASS, FELT, KALIMBA, BELL, PEBBLE)
}
