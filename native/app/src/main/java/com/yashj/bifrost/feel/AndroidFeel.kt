package com.yashj.bifrost.feel

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Bump when Synth changes, so the cached WAVs are made again. */
private const val SOUND_VERSION = 2
private const val RATE = 44100
private const val SWELL_MS = 900

/**
 * SoundPool playing the kit from `cacheDir/sounds`. The WAVs are rendered once, in the background, on first start;
 * a sound asked for before it is loaded is skipped (never waited for).
 */
class SoundPoolPlayer(context: Context, scope: CoroutineScope) : SoundPlayer {
    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val ready = ConcurrentHashMap<String, Int>()
    private val loading = ConcurrentHashMap<Int, String>()
    private val main = Handler(Looper.getMainLooper())

    init {
        pool.setOnLoadCompleteListener { _, id, status -> loading.remove(id)?.let { if (status == 0) ready[it] = id } }
        val dir = File(context.cacheDir, "sounds")
        scope.launch(Dispatchers.IO) {
            dir.mkdirs()
            val wanted = SoundName.entries.map { it.name } + "Swell"
            for (name in wanted) {
                val file = File(dir, "$name-v$SOUND_VERSION.wav")
                if (!file.exists()) {
                    val pcm = if (name == "Swell") Synth.swell(SWELL_MS, RATE) else Synth.render(SoundName.valueOf(name), RATE)
                    val tmp = File(dir, "${file.name}.tmp")
                    tmp.writeBytes(Synth.wav(pcm, RATE))
                    tmp.renameTo(file)
                }
                loading[pool.load(file.path, 1)] = name
            }
            dir.listFiles { f -> !f.name.endsWith("-v$SOUND_VERSION.wav") }?.forEach { it.delete() }
        }
    }

    override fun play(name: SoundName, volume: Float) {
        ready[name.name]?.let { pool.play(it, volume, volume, 1, 0, 1f) }
    }

    override fun swell(volume: Float): () -> Unit {
        val id = ready["Swell"] ?: return {}
        val stream = pool.play(id, volume, volume, 2, 0, 1f)
        if (stream == 0) return {}
        return {
            // A 120 ms fade, as the web's linearRamp to 0, so letting go never clicks.
            for (step in 1..4) main.postDelayed({ val v = volume * (1f - step / 4f); pool.setVolume(stream, v, v) }, step * 30L)
            main.postDelayed({ pool.stop(stream) }, 130)
        }
    }
}

class VibratorHaptics(context: Context) : Haptics {
    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator

    override fun pattern(ms: LongArray): () -> Unit {
        // Android's waveform starts with a wait: 0, then the web's on/off pattern.
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0) + ms, -1))
        return { vibrator.cancel() }
    }

    /** Low ticks as a composition where the phone has them, else the base class's short pulses. */
    override fun beats(b: List<Beat>): () -> Unit {
        if (b.isEmpty()) return {}
        if (!vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) return super.beats(b)
        val c = VibrationEffect.startComposition()
        var last = 0L
        for (x in b) { c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, x.strength, (x.atMs - last).toInt()); last = x.atMs }
        vibrator.vibrate(c.compose())
        return { vibrator.cancel() }
    }

    override fun thud() {
        if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD))
            vibrator.vibrate(VibrationEffect.startComposition().addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.8f).compose())
        else super.thud()
    }
}

/**
 * Runs every sound and buzz on its own thread, in order. SoundPool.play and Vibrator.vibrate are calls into the
 * system that took 7-28 ms on the M13's main thread, at the start of every zoom and on every tick.
 */
private class OffMainFeel(private val core: Feel) : Feel {
    private val handler = Handler(android.os.HandlerThread("feel").apply { start() }.looper)

    override fun play(m: Moment) { handler.post { core.play(m) } }

    override fun prefs(p: FeelPrefs) = core.prefs(p)

    override fun hold(): () -> Unit {
        var stop: (() -> Unit)? = null
        handler.post { stop = core.hold() }
        return { handler.post { stop?.invoke() } }
    }

    override fun noteHold(): () -> Unit {
        var stop: (() -> Unit)? = null
        handler.post { stop = core.noteHold() }
        return { handler.post { stop?.invoke() } }
    }
}

fun androidFeel(context: Context, scope: CoroutineScope): Feel =
    OffMainFeel(FeelCore(SoundPoolPlayer(context.applicationContext, scope), VibratorHaptics(context.applicationContext)))
