package com.yashj.bifrost.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Review N6: the photo balls in a folder stay inside it (the folder's cached layer clips anything past its edge).
class PhotoPlaceTest {
    private val w = 133f
    private val d = 62f

    @Test fun oneOrTwoKeepTheirPlaces() {
        assertEquals(w * .16f, picX(0, 1, w, d), .01f)
        assertEquals(w * .16f, picX(0, 2, w, d), .01f)
        assertEquals(w * .46f, picX(1, 2, w, d), .01f)
    }

    @Test fun threeStayInsideAndEvenlySpaced() {
        val xs = (0..2).map { picX(it, 3, w, d) }
        assertTrue(xs.first() >= 0f && xs.last() + d <= w)
        assertEquals(xs[1] - xs[0], xs[2] - xs[1], .01f)
    }
}
