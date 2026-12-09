package com.yashj.bifrost.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.ui.DotGrid
import com.yashj.bifrost.ui.Geist
import com.yashj.bifrost.ui.Ink
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.Off
import com.yashj.bifrost.ui.PhotoRing
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.num
import com.yashj.bifrost.ui.txt

// The insides of the 5 Home cards (web Home.tsx + PageCard.css). They only preview; a tap zooms into the section.

@Composable
fun OverviewBody(m: HomeModel) {
    BasicText(
        lookOf(SectionId.Overview).title,
        style = TextStyle(fontFamily = Geist, fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp, brush = Brush.verticalGradient(listOf(Color.White, Color.White, Color(0xFF9AA3B2)))),
    )
    Row(Modifier.padding(top = 11.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in m.home) Box(Modifier.size(5.dp).clip(CircleShape).background(hex(i.color).copy(alpha = .85f)))
    }
}

@Composable
private fun Title(t: String) = BasicText(t, style = txt(17, FontWeight.SemiBold))

/**
 * A row that shows 4 at a time and swipes on to the rest, snapping to whole items; when there are more than 4,
 * the edges fade so the cut-off ones read as "more this way".
 */
@Composable
private fun <T> FourRow(items: List<T>, key: (T) -> Any, gap: Dp, modifier: Modifier = Modifier, item: @Composable (T, Dp) -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val w = (maxWidth - gap * 3) / 4
        val state = rememberLazyListState()
        val fade = items.size > 4
        LazyRow(
            Modifier.fillMaxWidth().then(
                if (!fade) Modifier else Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
                    drawContent()
                    drawRect(Brush.horizontalGradient(0f to Color.Transparent, .06f to Color.Black, .94f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                },
            ),
            state = state,
            horizontalArrangement = Arrangement.spacedBy(gap),
            flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Start),
            userScrollEnabled = fade,
        ) { rowItems(items, key) { item(it, w) } }
    }
}

private fun <T> LazyListScope.rowItems(list: List<T>, key: (T) -> Any, content: @Composable (T) -> Unit) = items(list, key) { content(it) }

@Composable
fun IdentityBody(m: HomeModel, photos: Photos?) {
    Title("Identity")
    FourRow(m.row, { it.identity.id }, 10.dp, Modifier.padding(top = 14.dp)) { r, w ->
        PhotoRing(r.ticks, hex(r.identity.color), r.identity.photoId, photos, Modifier.width(w).aspectRatio(1f), width = 7f, inset = w * .11f)
    }
    Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.Bottom) {
        BasicText("Day", style = txt(14, FontWeight.Medium, Mut))
        BasicText("${m.dayN}", Modifier.padding(start = 4.dp), style = num(22, color = Ink))
    }
}

@Composable
fun TodoBody(m: HomeModel) {
    Title("To-do")
    BasicText(m.todoLine, Modifier.padding(top = 14.dp), style = txt(21, FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
    FourRow(m.boxes, { it.area.id }, 6.dp, Modifier.padding(top = 12.dp)) { b, w ->
        val size = when { b.area.name.length > 10 -> 10.5f; b.area.name.length > 7 -> 11.5f; else -> 13f }
        Column(
            Modifier.width(w).clip(RoundedCornerShape(14.dp)).background(Color(0x0DFFFFFF)).padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(b.area.name, style = txt(size, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText("${b.done}/${b.total}", style = txt(12, color = Mut))
            Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Off)) {
                Box(Modifier.fillMaxWidth(if (b.total > 0) b.done.toFloat() / b.total else 0f).height(3.dp).background(hex(b.area.color)))
            }
        }
    }
}

@Composable
fun StreaksBody(m: HomeModel) {
    Title("Streaks")
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (g in m.grids) DotGrid(g.days, hex(g.identity.color), m.minTicks, Modifier.weight(1f))
        repeat(4 - m.grids.size) { Box(Modifier.weight(1f)) }
    }
    BasicText("${m.counted} of last 35 days", Modifier.padding(top = 12.dp), style = txt(12, FontWeight.Medium, Mut))
}

@Composable
fun PlaybookBody(m: HomeModel) {
    Title("Playbook")
    BasicText("Today's reminder", Modifier.padding(top = 14.dp), style = txt(11, FontWeight.Medium, Mut))
    BasicText(m.reminder, Modifier.padding(top = 6.dp), style = txt(17, FontWeight.Bold), maxLines = 3, overflow = TextOverflow.Ellipsis)
}
