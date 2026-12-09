package com.yashj.bifrost.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The cut cases of src/ui/Field.test.tsx: over the limit, only what was just inserted is cut.
class CutTest {
    private fun insert(prev: String, at: Int, until: Int, text: String) = prev.substring(0, at) + text + prev.substring(until)

    @Test fun `under the limit nothing is cut`() {
        val r = cutInserted("abc", "abcd", 4, 100)
        assertEquals(Cut("abcd", false, 4), r)
    }

    @Test fun `paste cuts at the limit by grapheme count`() {
        val next = "👍🏽".repeat(150)
        val r = cutInserted("", next, next.length, 100)
        assertEquals("👍🏽".repeat(100), r.text)
        assertTrue(r.cut)
    }

    @Test fun `cut keeps the text after the caret`() {
        val prev = "a".repeat(90)
        val r = cutInserted(prev, insert(prev, 10, 10, "b".repeat(20)), 30, 100)
        assertEquals("a".repeat(10) + "b".repeat(10) + "a".repeat(80), r.text)
        assertEquals(20, r.caret)
    }

    @Test fun `typing in the middle at the limit keeps the existing text`() {
        val prev = "x".repeat(50) + "y".repeat(50)
        val r = cutInserted(prev, insert(prev, 50, 50, "z"), 51, 100)
        assertEquals(prev, r.text)
        assertEquals(50, r.caret)
        assertTrue(r.cut)
    }

    @Test fun `a selection is replaced with as much of the paste as fits`() {
        val prev = "a".repeat(95) + "c".repeat(5)
        val r = cutInserted(prev, insert(prev, 90, 95, "b".repeat(20)), 110, 100)
        assertEquals("a".repeat(90) + "b".repeat(5) + "c".repeat(5), r.text)
        assertEquals(95, r.caret)
    }

    @Test fun `never splits an emoji when a paste replaces a selection`() {
        val r = cutInserted("ab😀", insert("ab😀", 2, 4, "😁😂"), 6, 3)
        assertEquals("ab😁", r.text)
    }

    @Test fun `never splits a ZWJ emoji cluster`() {
        val family = "👨‍👩‍👧"
        val prev = "ab$family"
        val paste = "👨‍👩‍👦👍"
        val r = cutInserted(prev, insert(prev, 2, 2 + family.length, paste), 2 + paste.length, 3)
        assertEquals("ab👨‍👩‍👦", r.text)
    }

    @Test fun `the counter shows only in the last 20`() {
        assertFalse(showCounter("a".repeat(79), 100))
        assertFalse(showCounter("a".repeat(80), 100))
        assertTrue(showCounter("a".repeat(81), 100))
    }
}
