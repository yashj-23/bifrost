package com.yashj.bifrost.ui

import androidx.compose.runtime.Composable
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

// N8 leftover: a page leaving must clear only its own overlay, never the next page's (two identity pages can overlap
// during a zoom, and the old one's cleanup runs last).
class TopLayerTest {
    private val a = Any()
    private val b = Any()
    private val contentA: @Composable () -> Unit = {}
    private val contentB: @Composable () -> Unit = {}

    @Test fun clearByOldOwnerKeepsNewContent() {
        val top = TopLayer()
        top.show(a, contentA)
        top.show(b, contentB)
        top.clear(a)
        assertSame(contentB, top.content)
        assertSame(b, top.owner)
        top.clear(b)
        assertNull(top.content)
        assertNull(top.owner)
    }
}
