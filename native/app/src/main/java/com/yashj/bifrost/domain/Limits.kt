package com.yashj.bifrost.domain

import java.text.BreakIterator

/** Max characters as the user sees them (TECH-DESIGN §3.4). Enforced where text enters, never on load. */
object LIMITS {
    const val LINE = 100
    const val IAM = 120
    const val CARD = 280
    const val NAME = 32
    /** N8: an identity's note; generous, but keeps the editor quick. */
    const val NOTE = 5000
}

data class Clamped(val text: String, val cut: Boolean)

/** Indic viramas that join two consonants into one conjunct (Unicode 15.1 InCB=Linker). */
private const val LINKERS = "\u094D\u09CD\u0ACD\u0B4D\u0C4D\u0D4D"

/**
 * True when a break at `i` splits a conjunct: the text before ends with a linker (maybe followed by a ZWJ) and a
 * letter of the same script follows. This is rule GB9c, which the JDK and Android 14's ICU don't have yet, while
 * the web app's Intl.Segmenter does: without it "नमस्ते" would count 4 here and 3 on the web.
 */
private fun joinsConjunct(s: String, i: Int): Boolean {
    var j = i - 1
    if (j >= 0 && s[j] == '\u200D') j--
    if (j < 0 || s[j] !in LINKERS) return false
    val next = s.codePointAt(i)
    return Character.isLetter(next) && Character.UnicodeBlock.of(next) == Character.UnicodeBlock.of(s[j])
}

/** Start index of every grapheme cluster (a ZWJ family, a flag or a Devanagari conjunct counts as one). */
private fun starts(s: String): List<Int> {
    val it = BreakIterator.getCharacterInstance().apply { setText(s) }
    val out = mutableListOf<Int>()
    var i = it.first()
    while (i != BreakIterator.DONE && i < s.length) {
        if (out.isEmpty() || !joinsConjunct(s, i)) out += i
        i = it.next()
    }
    return out
}

fun graphemeCount(s: String): Int = starts(s).size

/** Cuts `s` to `max` characters as the user sees them, never splitting an emoji, flag or conjunct. */
fun clampText(s: String, max: Int): Clamped {
    val st = starts(s)
    return if (st.size <= max) Clamped(s, false) else Clamped(s.substring(0, st[max]), true)
}

/** The largest grapheme start in `s` at or before index `i`, so a cut there never splits an emoji. */
fun graphemeStartAtOrBefore(s: String, i: Int): Int = starts(s).lastOrNull { it <= i } ?: 0
