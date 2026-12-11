package com.yashj.bifrost.ui

import androidx.compose.ui.graphics.Color
import com.yashj.bifrost.ui.eclipse.EclipseTiming
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// N8: the eclipse's timing (prototype design/boards/n8/note-4.html, F1).
class EclipseTimingTest {
    @Test fun `backdrop is full strength until the note is half open`() {
        assertEquals(1f, EclipseTiming.backdrop(0f, 3f), 1e-6f)
        assertEquals(1f, EclipseTiming.backdrop(.5f, 3f), 1e-6f)
    }

    @Test fun `backdrop rests near 42 percent behind the open note, breathing a little`() {
        assertEquals(.42f, EclipseTiming.backdrop(1f, 0f), 1e-4f)
        for (t in 0..40) assertTrue(EclipseTiming.backdrop(1f, t / 2f) in 0.359f..0.481f)
        assertTrue(EclipseTiming.backdrop(1f, 2f) != EclipseTiming.backdrop(1f, 0f))
    }

    @Test fun `dim follows the hold, then the note`() {
        assertEquals(0f, EclipseTiming.dim(0f, 0f), 1e-6f)
        assertEquals(.45f, EclipseTiming.dim(1f, 0f), 1e-6f)
        assertEquals(.6f, EclipseTiming.dim(1f, 1f), 1e-6f)
        assertEquals(.27f, EclipseTiming.dim(.2f, .45f), 1e-6f)
    }

    @Test fun `companion colours turn the hue by +42 and -28 degrees`() {
        val (c2, c3) = EclipseTiming.companions(Color(0xFF3B82F6))
        assertEquals((hueOf(Color(0xFF3B82F6)) + 42f) % 360f, hueOf(c2), 1.5f)
        assertEquals((hueOf(Color(0xFF3B82F6)) - 28f + 360f) % 360f, hueOf(c3), 1.5f)
        assertTrue(c3.red + c3.green + c3.blue < c2.red + c2.green + c2.blue) // the -28 one is mixed toward dark
    }

    private fun hueOf(c: Color): Float {
        val mx = maxOf(c.red, c.green, c.blue); val mn = minOf(c.red, c.green, c.blue); val d = mx - mn
        val h = when (mx) { c.red -> ((c.green - c.blue) / d) % 6f; c.green -> (c.blue - c.red) / d + 2f; else -> (c.red - c.green) / d + 4f } * 60f
        return (h + 360f) % 360f
    }
}
