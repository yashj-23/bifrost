package com.yashj.bifrost.screens.todo

import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import com.yashj.bifrost.ui.HOLD_MS
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.txt

/**
 * One step (or routine) row (web StepRow.tsx): a tap ticks it; a long press opens its menu when `onMenu` is given.
 * `tag` is a small label above the text ("from past you").
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StepRow(text: String, on: Boolean, color: Color, onToggle: () -> Unit, onMenu: (() -> Unit)? = null, tag: String? = null) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(22.dp)).background(Card)
            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(22.dp))
            .semantics { role = Role.Checkbox; stateDescription = if (on) "Done" else "Not done" }
            .combinedClickable(onClick = onToggle, onLongClick = onMenu, onLongClickLabel = if (onMenu != null) "Step menu" else null)
            .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { StepContent(text, on, color, tag) }
}

@Composable
private fun RowScope.StepContent(text: String, on: Boolean, color: Color, tag: String?) {
    Box(
        Modifier.size(28.dp).clip(CircleShape).then(if (on) Modifier.background(color) else Modifier.border(2.dp, Color(0x45FFFFFF), CircleShape)),
        contentAlignment = Alignment.Center,
    ) { if (on) Icon(IconName.Check, Color.White, 16.dp) }
    Column(Modifier.weight(1f)) {
        if (tag != null) BasicText(tag, Modifier.padding(bottom = 2.dp), style = txt(11.5f, FontWeight.Bold, color, align = androidx.compose.ui.text.style.TextAlign.Start))
        BasicText(
            text,
            style = txt(16, color = if (on) Mut else Color.White, align = androidx.compose.ui.text.style.TextAlign.Start)
                .merge(TextStyle(textDecoration = if (on) TextDecoration.LineThrough else null)),
        )
    }
}

/**
 * A routine row (Yash, N3 feedback 16): holding it for HOLD_MS ticks or unticks it, with a light fill running across
 * while held; letting go early does nothing. When the hold completes, a soft glowing line runs around the row's edge
 * and fades. A plain tap only says "Hold to tick"; a double tap opens its menu.
 */
@Composable
fun HoldStepRow(text: String, on: Boolean, color: Color, onToggle: () -> Unit, onHint: () -> Unit, onMenu: () -> Unit, onStart: () -> (() -> Unit) = { {} }) {
    val scope = rememberCoroutineScope()
    val fill = remember { Animatable(0f) }
    val glow = remember { Animatable(1f) }
    val toggle by rememberUpdatedState(onToggle)
    val hint by rememberUpdatedState(onHint)
    val menu by rememberUpdatedState(onMenu)
    val start by rememberUpdatedState(onStart)
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp)
            .drawWithContent {
                drawContent()
                val v = glow.value
                if (v < 1f) {
                    val r = CornerRadius(22.dp.toPx())
                    val a = 1f - v
                    for ((w, k) in listOf(10f to .18f, 5f to .35f)) drawRoundRect(color, cornerRadius = r, style = Stroke(w.dp.toPx()), alpha = a * k)
                    drawRoundRect(color, cornerRadius = r, style = Stroke(2.dp.toPx()), alpha = a)
                }
            }
            .clip(shape).background(Card).border(1.dp, Color(0x14FFFFFF), shape)
            .drawBehind { if (fill.value > 0f) drawRect(color.copy(alpha = .28f), size = Size(size.width * fill.value, size.height)) }
            .semantics {
                role = Role.Checkbox; stateDescription = if (on) "Done" else "Not done"
                onClick("Tick") { toggle(); true }
                customActions = listOf(CustomAccessibilityAction("Routine menu") { menu(); true })
            }
            .pointerInput(Unit) {
                var fired = false
                detectTapGestures(
                    onPress = {
                        fired = false
                        // Wait a beat before the buzz, sound and fill: a scroll or a tap that starts on the row
                        // lets go (or is taken by the scroll) within it, so it feels nothing.
                        if (withTimeoutOrNull(PRESS_WAIT_MS) { tryAwaitRelease() } != null) return@detectTapGestures
                        val stop = start()
                        val run = scope.launch {
                            fill.snapTo(0f)
                            fill.animateTo(1f, tween(HOLD_MS - PRESS_WAIT_MS.toInt(), easing = LinearEasing))
                            fired = true
                            fill.snapTo(0f)
                            toggle()
                            glow.snapTo(0f)
                            glow.animateTo(1f, tween(900))
                        }
                        tryAwaitRelease()
                        stop()
                        if (!fired) { run.cancel(); scope.launch { fill.snapTo(0f) } }
                    },
                    onTap = { if (!fired) hint() },
                    onDoubleTap = { if (!fired) menu() },
                )
            }
            .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { StepContent(text, on, color, null) }
}


/** How long a press waits before it counts as the start of a hold (part of [HOLD_MS]). */
private const val PRESS_WAIT_MS = 120L
