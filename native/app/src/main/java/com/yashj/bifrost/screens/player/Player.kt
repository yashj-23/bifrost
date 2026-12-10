package com.yashj.bifrost.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Play
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.ui.Bg
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.mix
import com.yashj.bifrost.ui.txt
import kotlin.math.abs

private const val SWIPE_DP = 50
private const val MAX_DOTS = 12

/**
 * Play cards (web Player.tsx): a folder's cards (and its sub-folders', depth first) one at a time, full screen over
 * everything. Next / swipe left moves on, swipe right goes back; Close or Android back ends it.
 */
@Composable
fun Player(store: AppStore, play: Play) {
    val s = store.state.value
    val folder = s.folders.firstOrNull { it.id == play.folderId }
    // The run is fixed when it opens; a card deleted meanwhile still shows what it said then.
    val cards = remember(play) { play.cardIds.mapNotNull { id -> s.cards.firstOrNull { it.id == id } } }
    var i by remember(play) { mutableIntStateOf(0) }
    var dir by remember(play) { mutableIntStateOf(1) }
    if (folder == null || cards.isEmpty()) return
    val color = hex(folder.color)
    val last = i == cards.lastIndex

    fun go(d: Int) {
        val n = i + d
        if (n < 0) return
        if (n >= cards.size) { store.feel.play(Moment.Done); store.closePlayer(); return }
        store.feel.play(Moment.Tap)
        dir = d
        i = n
    }
    val goNow by rememberUpdatedState(::go)

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(mix(color, Bg, .35f), Bg, Bg)))
            .testTag("player").semantics { paneTitle = folder.name }
            .pointerInput(Unit) {
                var dx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dx = 0f },
                    onDragEnd = { if (dx <= -SWIPE_DP.dp.toPx()) goNow(1) else if (dx >= SWIPE_DP.dp.toPx()) goNow(-1) },
                ) { _, d -> dx += d }
            }
            .statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 20.dp),
    ) {
        BasicText("${i + 1} of ${cards.size}", style = txt(13, FontWeight.SemiBold, Mut))
        BasicText(folder.name, Modifier.fillMaxWidth().padding(top = 4.dp), style = txt(24, FontWeight.Bold))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AnimatedContent(i, transitionSpec = {
                (slideInHorizontally(tween(320)) { w -> w / 6 * dir } + fadeIn(tween(320))) togetherWith fadeOut(tween(160))
            }, label = "card") { n ->
                Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                    BasicText(cards[n].text, style = txt(23, FontWeight.SemiBold).merge(TextStyle(lineHeight = 1.3.em)))
                }
            }
        }
        if (cards.size <= MAX_DOTS) {
            Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                for (n in cards.indices) Box(Modifier.size(if (n == i) 8.dp else 6.dp).clip(CircleShape).background(if (n == i) color else Color(0x33FFFFFF)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Close", { store.feel.play(Moment.Close); store.closePlayer() }, Modifier.weight(1f))
            SolidButton(if (last) "Done" else "Next", { go(1) }, Modifier.weight(1f))
        }
    }
}
