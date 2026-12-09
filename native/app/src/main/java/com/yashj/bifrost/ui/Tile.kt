package com.yashj.bifrost.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Two taps closer than this are a double-tap; a press longer than TAP_MS is a hold, not a tap (web IdentityPage). */
private const val DOUBLE_MS = 350L
private const val TAP_MS = 300L

/**
 * A check-in tile (web TickTile, .tick): hold 650 ms to tick or untick, a fill sweeping across while held; a quick
 * double-tap reads the whole list. Moving the finger (a scroll) or lifting early cancels the hold and its sound.
 * `more`: how many more lines the list has after the one shown ("+N").
 */
@Composable
fun TickTile(
    name: String, line: String, more: Int, on: Boolean, color: Color,
    hold: () -> (() -> Unit), onHold: () -> Unit, onDoubleTap: () -> Unit, modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val done by rememberUpdatedState(onHold)
    val twice by rememberUpdatedState(onDoubleTap)
    val startSound by rememberUpdatedState(hold)
    val fill = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }
    // The current press: its timer and its sound's stop.
    val press = remember { arrayOfNulls<Any>(2) }
    fun cancel() {
        (press[0] as Job?)?.cancel(); press[0] = null
        @Suppress("UNCHECKED_CAST") (press[1] as (() -> Unit)?)?.invoke(); press[1] = null
        holding = false
    }
    DisposableEffect(Unit) { onDispose { cancel() } }
    LaunchedEffect(holding) { if (holding) fill.animateTo(1f, tween(HOLD_MS, easing = LinearEasing)) else fill.snapTo(0f) }
    var lastTap by remember { mutableStateOf(0L) }

    val tk by animateColorAsState(if (on) color else Color.Transparent, tween(250), label = "tk")
    val tkScale by animateFloatAsState(if (on) 1.08f else 1f, tween(350, easing = E), label = "tk")
    Row(
        // Its own layer, so the fill's sweep redraws only this tile, not the page.
        modifier.graphicsLayer().heightIn(min = 64.dp).clip(RoundedCornerShape(22.dp)).background(Card).border(1.dp, Line, RoundedCornerShape(22.dp))
            .drawBehind { drawRect(color.copy(alpha = .3f), size = Size(size.width * fill.value, size.height)) }
            .semantics {
                role = Role.Button
                contentDescription = "$name: $line. Hold to ${if (on) "untick" else "tick"}"
                stateDescription = if (on) "Ticked" else "Not ticked"
                onClick(if (on) "Untick" else "Tick") { done(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val at = System.currentTimeMillis()
                    holding = true
                    press[1] = startSound()
                    press[0] = scope.launch { delay(HOLD_MS.toLong()); press[0] = null; cancel(); done() }
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) { cancel(); break } // a scroll
                        if (!c.pressed) {
                            val wasTap = press[0] != null && System.currentTimeMillis() - at <= TAP_MS
                            cancel()
                            if (wasTap) {
                                val now = System.currentTimeMillis()
                                if (now - lastTap < DOUBLE_MS) { lastTap = 0; twice() } else lastTap = now
                            }
                            break
                        }
                    }
                    if (press[0] != null) cancel() // the gesture was taken by a parent
                }
            }
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).scale(tkScale).clip(CircleShape).background(tk).then(if (on) Modifier else Modifier.border(2.dp, Color(0x45FFFFFF), CircleShape)),
            contentAlignment = Alignment.Center,
        ) { if (on) Icon(IconName.Check, Color.White, 16.dp) }
        Column {
            BasicText(name, style = txt(14.5f, FontWeight.Bold, align = TextAlign.Start))
            BasicText(
                buildAnnotatedString {
                    append(line)
                    if (more > 0) withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(" +$more") }
                },
                style = txt(12, color = Mut, align = TextAlign.Start),
            )
        }
    }
}
