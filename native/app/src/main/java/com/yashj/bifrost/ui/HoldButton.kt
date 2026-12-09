package com.yashj.bifrost.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Hold to confirm (web useHold + HoldButton): pressing starts `onStart` (the hold swell and ticks; it returns their
 * stop) and a light fill across the button; after `ms` it fires `onDone` once. Letting go early cancels.
 */
@Composable
fun HoldButton(
    label: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = Sky,
    ms: Int = HOLD_MS,
    onStart: () -> (() -> Unit) = { {} },
) {
    val scope = rememberCoroutineScope()
    val fill = remember { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    val start by rememberUpdatedState(onStart)
    val hold = remember { arrayOfNulls<Any>(2) } // [timer Job, stop]

    fun stop() {
        (hold[0] as Job?)?.cancel(); hold[0] = null
        @Suppress("UNCHECKED_CAST") (hold[1] as (() -> Unit)?)?.invoke(); hold[1] = null
        scope.launch { fill.snapTo(0f) }
    }

    fun begin() {
        if (hold[0] != null) return
        hold[1] = start()
        scope.launch { fill.snapTo(0f); fill.animateTo(1f, tween(ms, easing = LinearEasing)) }
        hold[0] = scope.launch {
            delay(ms.toLong())
            hold[0] = null
            stop()
            done()
        }
    }
    DisposableEffect(Unit) { onDispose { stop() } }

    Box(
        modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(29.dp)).background(accent)
            .drawBehind { drawRect(Color(0x45FFFFFF), size = Size(size.width * fill.value, size.height)) }
            .semantics { role = Role.Button }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    begin()
                    waitForUpOrCancellation()
                    stop()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(label, style = txt(16, FontWeight.Bold, Color.White))
            Icon(IconName.Check, Color.White)
        }
    }
}
