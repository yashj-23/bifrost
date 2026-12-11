package com.yashj.bifrost.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * A switch over pages that also turn by swipe, as Compass folders do (Yash, N8 item 3). The switch and the pages
 * follow each other both ways: a tap scrolls the pages, a swipe that settles on another page calls [onChange]
 * (which saves the choice), and a change of [value] from elsewhere scrolls to it.
 */
@Composable
fun <T> SwipeTabs(options: List<Pair<T, String>>, value: T, onChange: (T) -> Unit, label: String, testTag: String, page: @Composable androidx.compose.foundation.layout.ColumnScope.(T) -> Unit) {
    val index = options.indexOfFirst { it.first == value }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = index) { options.size }
    val change by rememberUpdatedState(onChange)
    val current by rememberUpdatedState(index)
    // The saved value moved (a tap, or Settings): bring the pages there.
    LaunchedEffect(index) { if (pager.currentPage != index) pager.animateScrollToPage(index) }
    // Each time the pages stop: if they rest on another page than the saved one, that is the choice. Checked on every
    // stop, not only when the page changes: a finger that catches a tap's scroll and sends it back leaves the page
    // where it was but the saved choice moved (N8 review).
    LaunchedEffect(pager) {
        snapshotFlow { pager.isScrollInProgress to pager.settledPage }
            .collect { (moving, p) -> if (!moving && p != current) change(options[p].first) }
    }
    Column {
        Segmented(options, value, onChange, label, Modifier.padding(bottom = 12.dp))
        // At least the rest of the screen tall, so a swipe anywhere below the switch turns the page.
        val rest = (LocalConfiguration.current.screenHeightDp - 190).coerceAtLeast(200).dp
        HorizontalPager(pager, Modifier.fillMaxWidth().heightIn(min = rest).testTag(testTag), verticalAlignment = Alignment.Top, pageSpacing = 16.dp) { p ->
            // Pages are columns, so content written for the page's column (AreasGrid, DumpPane) lays out as before.
            // Only the page in view is "active": during a swipe both pages exist, and things that must be registered
            // once (a card's nav key) register from the active one only (N8 review).
            androidx.compose.runtime.CompositionLocalProvider(LocalTabActive provides (p == pager.currentPage)) { Column { page(options[p].first) } }
        }
    }
}

/** False on a SwipeTabs page that is not the one in view (it exists only while a swipe passes it). */
val LocalTabActive = androidx.compose.runtime.compositionLocalOf { true }
