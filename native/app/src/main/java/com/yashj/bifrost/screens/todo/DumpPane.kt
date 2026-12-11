package com.yashj.bifrost.screens.todo

import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.yashj.bifrost.ui.sweepRing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.DUMP_COLORS
import com.yashj.bifrost.domain.DumpType
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.addDump
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.Chip
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt
import java.time.Instant

fun dumpColor(t: DumpType): Color = hex(DUMP_COLORS.getValue(t))

// Yash's N5 pick R2: a short red comet running round a dark track (the stops place its bright head and short tail).
private val RING = listOf(Color(0xFFFB7185), Color(0xFFE11D48), Color(0xFF3A0D16), Color(0xFF1E1F26), Color(0xFF1E1F26), Color(0xFFFB7185))
private val RING_STOPS = listOf(0f, .03f, .16f, .3f, .97f, 1f)
private val ADD = androidx.compose.ui.graphics.SolidColor(Color(0xFF1D1E25))

/**
 * The brain dump's input (web DumpInput.tsx; Yash's N4a picks M3+ and C1). A compact field: while it has focus a
 * pink→violet→blue ring turns slowly round its edge, and the type chips come in under it one after another. The
 * chosen chip is filled with its colour and shows a tick. The chips hide again once the field is left empty.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun DumpInput(store: AppStore, onAdded: () -> Unit = {}) {
    var text by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(DumpType.Task) }
    var focused by remember { mutableStateOf(false) }
    val ring = remember { Animatable(0f) }
    LaunchedEffect(focused) { ring.animateTo(if (focused) 1f else 0f, tween(if (focused) 300 else 200)) }
    // An infinite transition (not a loop of animateTo), so it only runs while focused and tests can still go idle.
    // Closing the keyboard (Back) leaves the field, so the ring stops and the chips go (final review).
    val ime = androidx.compose.foundation.layout.WindowInsets.isImeVisible
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var imeWasUp by remember { mutableStateOf(false) }
    LaunchedEffect(ime) {
        if (leavesOnKeyboard(imeWasUp, ime, focused)) focusManager.clearFocus()
        imeWasUp = ime
    }
    val turn = if (focused) rememberInfiniteTransition(label = "ring").animateFloat(0f, 360f, infiniteRepeatable(tween(3500, easing = LinearEasing)), label = "turn") else null
    fun add() {
        if (text.isBlank()) return
        store.act { addDump(it, text, type, Instant.now()) }
        text = ""
        store.feel.play(Moment.On)
        onAdded()
    }
    // Its own layer, so the turning ring redraws only the field, not the whole page.
    Box(Modifier.graphicsLayer().sweepRing(RING, 22.dp, 1.6.dp, { turn?.value ?: 0f }, { ring.value }, RING_STOPS)) {
        Field(
            text, LIMITS.LINE, { text = it }, store::toastOnce, "What's on your mind?", accent = dumpColor(type), onSubmit = ::add,
            label = "Brain dump", compact = true, onFocusChange = { focused = it }, submitBrush = ADD, submitIconColor = com.yashj.bifrost.ui.RubyLight,
        )
    }
    AnimatedVisibility(focused || text.isNotEmpty(), enter = expandVertically(tween(260)), exit = shrinkVertically(tween(200)) + fadeOut(tween(150))) {
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((i, t) in DumpType.entries.withIndex()) DumpChip(t, i, t == type) { if (t != type) { type = t; store.feel.play(Moment.Tap) } }
        }
    }
}

/** One type chip (C1): rises in after `i` × 45 ms; chosen, it fills with the type's colour and a tick pops in. */
@Composable
private fun DumpChip(t: DumpType, i: Int, on: Boolean, onClick: () -> Unit) {
    val c = dumpColor(t)
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(i * 45L); enter.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
    val fill by animateColorAsState(if (on) c else Color(0xFF1B1C22), tween(220), label = "chip")
    val ink by animateColorAsState(if (on) Color(0xFF0B0B10) else c, tween(220), label = "ink")
    Box(
        Modifier.heightIn(min = 40.dp).graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 10.dp.toPx() }
            .semantics(mergeDescendants = true) { selected = on; role = Role.RadioButton }
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.clip(CircleShape).background(fill).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(on, enter = expandHorizontally(tween(180)) + scaleIn(spring(.45f, 600f)), exit = shrinkHorizontally(tween(150)) + fadeOut(tween(100))) {
                Icon(IconName.Check, Color(0xFF0B0B10), 12.dp, Modifier.padding(end = 4.dp))
            }
            BasicText(t.name, style = txt(12, FontWeight.Bold, ink))
        }
    }
}

/** The Brain dump side of To-do (web DumpPane.tsx): get it out fast, then Sort it one item at a time. */
@Composable
internal fun DumpPane(store: AppStore, s: AppState) {
    val n = s.dump.size
    Spacer(Modifier.height(14.dp))
    DumpInput(store)
    if (n > 0) {
        Row(
            Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF3B82F6))
                .clickable { store.feel.play(Moment.Open); store.openSheet(SortIt) }.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(IconName.Arrow, Color.White)
            Column {
                BasicText("Sort it", style = txt(16, FontWeight.Bold, Color.White, TextAlign.Start))
                val hop = remember { Animatable(0f) }
                val first = remember { booleanArrayOf(true) }
                LaunchedEffect(n) {
                    if (first[0]) { first[0] = false; return@LaunchedEffect }
                    hop.snapTo(1f); hop.animateTo(0f, tween(350, easing = FastOutSlowInEasing))
                }
                BasicText(
                    "$n ${if (n == 1) "item" else "items"} · about ${(n + 1) / 2} min",
                    Modifier.graphicsLayer { translationY = -hop.value * 4.dp.toPx() },
                    style = txt(13, color = Color(0xCCFFFFFF), align = TextAlign.Start).merge(TextStyle(fontFeatureSettings = "tnum")),
                )
            }
        }
    }
    // Items already here when the pane opened just sit; one added now drops in and a ring of its colour sweeps once.
    val seen = remember { s.dump.map { it.id }.toHashSet() }
    Column(Modifier.padding(top = 14.dp)) {
        for (d in s.dump) key(d.id) {
            val fresh = remember { d.id !in seen }
            val land = remember { Animatable(if (fresh) 0f else 1f) }
            val sweep = remember { Animatable(if (fresh) 0f else 1f) }
            LaunchedEffect(Unit) {
                seen += d.id
                if (fresh) {
                    launch { land.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
                    sweep.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing))
                }
            }
            val c = dumpColor(d.type)
            Row(
                Modifier.padding(bottom = 8.dp).fillMaxWidth()
                    .graphicsLayer { alpha = land.value; translationY = (1f - land.value) * -14.dp.toPx() }
                    .sweepRing(listOf(c, Color.Transparent, c, Color.Transparent, c), 18.dp, 1.5.dp, { sweep.value * 300f }, { 1f - sweep.value })
                    .clip(RoundedCornerShape(18.dp)).background(Card).padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TypeBadge(d.type)
                BasicText(d.text, Modifier.weight(1f), style = txt(15, align = TextAlign.Start))
            }
        }
        if (n == 0) BasicText("Empty. Your head is clear.", Modifier.fillMaxWidth().padding(30.dp), style = txt(14, color = Mut))
    }
}

@Composable
internal fun TypeBadge(t: DumpType) {
    val c = dumpColor(t)
    Row(Modifier.clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = .16f)).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(end = 5.dp).size(6.dp).clip(CircleShape).background(c))
        BasicText(t.name, style = txt(11.5f, FontWeight.Bold, c))
    }
}


/** The brain-dump field is left when the keyboard goes down while it is focused (Back closes the keyboard). */
internal fun leavesOnKeyboard(wasUp: Boolean, up: Boolean, focused: Boolean): Boolean = wasUp && !up && focused
