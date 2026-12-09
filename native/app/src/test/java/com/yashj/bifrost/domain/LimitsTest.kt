package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals

// Port of the clampText cases in src/domain/schema.test.ts.
class LimitsTest {
    @Test fun `clampText counts emoji as one`() {
        val r = clampText("😀".repeat(101), 100)
        assertEquals("😀".repeat(100), r.text)
        assertEquals(true, r.cut)
        assertEquals(Clamped("abc", false), clampText("abc", 100))
        assertEquals(listOf(100, 120, 280, 32), listOf(LIMITS.LINE, LIMITS.IAM, LIMITS.CARD, LIMITS.NAME))
    }

    @Test fun `clampText counts and cuts by grapheme (ZWJ emoji, flags, Devanagari)`() {
        val family = "👨‍👩‍👧"
        val r = clampText(family.repeat(101), 100)
        assertEquals(family.repeat(100), r.text)
        assertEquals(true, r.cut)
        assertEquals(100, graphemeCount(r.text))

        val flag = "🇮🇳"
        assertEquals(Clamped(flag.repeat(3), true), clampText(flag.repeat(5), 3))
        assertEquals(Clamped(flag.repeat(3), false), clampText(flag.repeat(3), 3))

        assertEquals(3, graphemeCount("नमस्ते"))
        assertEquals(Clamped("नमस्ते", false), clampText("नमस्ते", 3))
        assertEquals(0, graphemeCount(""))
    }

    @Test fun `emoji with skin tone counts as one grapheme`() = assertEquals(1, graphemeCount("👍🏽"))

    @Test fun `graphemeStartAtOrBefore never splits an emoji`() {
        val s = "a😀b"
        assertEquals(1, graphemeStartAtOrBefore(s, 2)) // index 2 is the low surrogate of 😀
        assertEquals(3, graphemeStartAtOrBefore(s, 3))
        assertEquals(0, graphemeStartAtOrBefore(s, 0))
    }
}
