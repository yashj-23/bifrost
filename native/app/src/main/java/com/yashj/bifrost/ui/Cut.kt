package com.yashj.bifrost.ui

import com.yashj.bifrost.domain.clampText
import com.yashj.bifrost.domain.graphemeCount
import com.yashj.bifrost.domain.graphemeStartAtOrBefore

/** The counter shows in the last 20 characters (web Field.tsx COUNTER_FROM). */
const val COUNTER_FROM = 20

fun showCounter(text: String, max: Int) = graphemeCount(text) > max - COUNTER_FROM

data class Cut(val text: String, val cut: Boolean, val caret: Int)

/**
 * Over the limit, cut only what was just inserted: the text before and after it is the user's own and stays whole
 * (port of web Field.tsx cutInserted). prev = before + replaced + after, next = before + inserted + after, with the
 * caret at the end of `inserted`.
 */
fun cutInserted(prev: String, next: String, caretEnd: Int, max: Int): Cut {
    if (graphemeCount(next) <= max) return Cut(next, false, caretEnd)
    val end = caretEnd.coerceIn(0, next.length)
    val after = next.substring(end)
    if (!prev.endsWith(after)) {
        // Not a plain insert at the caret (unexpected): fall back to cutting the end.
        val text = clampText(next, max).text
        return Cut(text, true, text.length)
    }
    var start = 0
    val startLimit = minOf(end, prev.length - after.length)
    while (start < startLimit && prev[start] == next[start]) start++
    // The common prefix is found in UTF-16 units; step back to a whole character so an emoji is never split.
    start = graphemeStartAtOrBefore(next, start)
    val before = next.substring(0, start)
    val room = maxOf(0, max - graphemeCount(before + after))
    val inserted = clampText(next.substring(start, end), room).text
    val text = before + inserted + after
    // The existing text was already over the limit (it is never cut on load): keep it as it was.
    if (graphemeCount(text) > max) return Cut(prev, true, minOf(start, prev.length))
    return Cut(text, true, start + inserted.length)
}
