package com.yashj.bifrost.feel

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The pure parts of src/feedback/sound.test.ts: the same notes, rendered to PCM ahead of time.
class SynthTest {
    private fun seconds(pcm: ShortArray, rate: Int = 44100) = pcm.size.toDouble() / rate
    private fun peak(pcm: ShortArray) = pcm.maxOf { abs(it.toInt()) } / 32767.0
    private fun crossings(pcm: ShortArray, from: Int, to: Int) = (from + 1 until to).count { (pcm[it - 1] < 0) != (pcm[it] < 0) }

    @Test fun `snaps to the nearest C-pentatonic note`() {
        assertEquals(293.66, Synth.snap(300.0), 1e-9)
        assertEquals(440.0, Synth.snap(445.0), 1e-9)
    }

    @Test fun `covers octaves -2 to +3 like the prototype`() {
        assertEquals(261.63 / 4, Synth.snap(20.0), 1e-9)
        assertEquals(440.0 * 8, Synth.snap(10000.0), 1e-9)
    }

    @Test fun `done lasts as long as its 5 notes, within 10 ms`() {
        // The last note starts at 4 × 0.09 s and rings 1.2 s, and the oscillators stop 0.05 s after.
        assertEquals(0.36 + 1.2 + 0.05, seconds(Synth.render(SoundName.Done)), 0.010)
    }

    @Test fun `every sound is audible and peaks at most 1 after the compressor`() {
        for (n in SoundName.entries) {
            val pcm = Synth.render(n)
            assertTrue(pcm.isNotEmpty(), "$n is empty")
            assertTrue(peak(pcm) in 0.05..1.0, "$n peak ${peak(pcm)}")
        }
    }

    @Test fun `each sound is as long as its notes`() {
        val want = mapOf(
            SoundName.Tap to 0.30, SoundName.Open to 0.07 + 0.65 + 0.05, SoundName.Close to 0.06 + 0.55 + 0.05,
            SoundName.On to 0.65, SoundName.Off to 0.40,
        )
        for ((n, s) in want) assertEquals(s, seconds(Synth.render(n)), 0.010, "$n")
    }

    @Test fun `ends silent, so it never clicks`() {
        for (n in SoundName.entries) assertTrue(abs(Synth.render(n).last().toInt()) < 100, "$n")
    }

    @Test fun `the swell rises from C4 to C5`() {
        val rate = 44100
        val pcm = Synth.swell(800)
        assertEquals(0.8, seconds(pcm), 0.002)
        val early = crossings(pcm, rate / 10, rate / 10 * 2)
        val late = crossings(pcm, rate * 6 / 10, rate * 7 / 10)
        assertTrue(late > early * 1.6, "early $early late $late")
    }

    @Test fun `a lower rate renders fewer samples`() {
        assertEquals(Synth.render(SoundName.Tap, 22050).size * 2, Synth.render(SoundName.Tap, 44100).size, 2)
    }

    @Test fun `wav has a RIFF header with the rate`() {
        val wav = Synth.wav(shortArrayOf(1, 2, 3), 22050)
        assertEquals("RIFF", String(wav, 0, 4))
        assertEquals("WAVE", String(wav, 8, 4))
        assertEquals(22050, (wav[24].toInt() and 0xff) or ((wav[25].toInt() and 0xff) shl 8) or ((wav[26].toInt() and 0xff) shl 16))
        assertEquals(44 + 6, wav.size)
    }

    // N7: sound options for Yash to pick from. Every kit must be as safe as the marimba.
    @Test fun `every kit is audible, never clips and ends silent`() {
        for (k in Kits.ALL) for (n in SoundName.entries) {
            val pcm = Synth.render(n, kit = k)
            assertTrue(peak(pcm) in 0.05..1.0, "${k.name} $n peak ${peak(pcm)}")
            assertTrue(abs(pcm.last().toInt()) < 100, "${k.name} $n")
        }
    }

    @Test fun `the marimba kit is the sound the app has now`() {
        for (n in SoundName.entries) assertTrue(Synth.render(n).contentEquals(Synth.render(n, kit = Kits.MARIMBA)), "$n")
    }

    @Test fun `every round-2 style is audible, never clips and ends silent`() {
        for (s in Styles.ALL + Styles.ROUND3) for (n in SoundName.entries) {
            val pcm = Styles.render(s, n)
            assertTrue(peak(pcm) in 0.05..1.0, "${s.name} $n peak ${peak(pcm)}")
            assertTrue(abs(pcm.last().toInt()) < 100, "${s.name} $n")
            assertTrue(seconds(pcm) < 2.6, "${s.name} $n is ${seconds(pcm)} s")
        }
    }

    /** Writes every kit's sounds as WAV files for the options board, only when SOUND_BOARD names a folder. */
    @Test fun `sound board files`() {
        val dir = System.getenv("SOUND_BOARD") ?: return
        java.io.File(dir).mkdirs()
        for (k in Kits.ALL) {
            for (n in SoundName.entries) java.io.File(dir, "${k.id}-${n.name}.wav").writeBytes(Synth.wav(Synth.render(n, kit = k)))
            java.io.File(dir, "${k.id}-Hold.wav").writeBytes(Synth.wav(Synth.swell(800, kit = k)))
        }
        for (s in Styles.ALL + Styles.ROUND3) for (n in SoundName.entries) java.io.File(dir, "${s.id}-${n.name}.wav").writeBytes(Synth.wav(Styles.render(s, n)))
    }
}

private fun assertEquals(expected: Int, actual: Int, tolerance: Int) = assertTrue(abs(expected - actual) <= tolerance, "$expected vs $actual")
