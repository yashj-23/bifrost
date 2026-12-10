package com.yashj.bifrost.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** True while the level a composable sits in is fully covered by the one above (App's Level provides it). */
val LocalHidden = compositionLocalOf<State<Boolean>> { mutableStateOf(false) }

/** A hidden level catches up with the document after this long without changes. */
const val CATCH_UP_MS = 1500L

/**
 * `collectAsState` for a screen in the zoom stack. While the screen is covered it keeps what it showed, and catches
 * up once the document has been still for CATCH_UP_MS, or at once when it is uncovered.
 *
 * Why: a covered level is still drawn (alpha 0), so Android keeps its cached layers for the close. But a level whose
 * content changes is rendered again on the GPU, unseen. Every tick on an identity page re-rendered Home and the
 * Identity section behind it: 40-75 ms lost a tick on the M13, 0-7 ms without (2026-12-10).
 */
@Composable
fun <T> StateFlow<T>.collectShown(): State<T> {
    val hidden = LocalHidden.current
    val shown = remember(this) { mutableStateOf(value) }
    LaunchedEffect(this, hidden) {
        collectLatest { v ->
            if (hidden.value) withTimeoutOrNull(CATCH_UP_MS) { snapshotFlow { hidden.value }.first { !it } }
            shown.value = v
        }
    }
    return shown
}
