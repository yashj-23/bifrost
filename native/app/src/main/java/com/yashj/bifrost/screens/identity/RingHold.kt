package com.yashj.bifrost.screens.identity

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.feel.NOTE_HOLD_MS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The note hold's progress, 0 (not held) → 1 (the note opens). Drives the ring's light and the eclipse (N8). */
@Stable
class RingHoldState {
    internal val anim = Animatable(0f)
    val progress: Float get() = anim.value
}

/**
 * Hold the photo ring [NOTE_HOLD_MS] to open the note (Yash, N8). A press must start inside the circle ([radius]
 * from the centre, so not on the corner tick labels) and only while [enabled] (after the photo buttons fade).
 * Drift up to [slop] is allowed (a 4 s hold drifts) and is kept from the page's scroll; moving further cancels, and
 * the page may scroll. Letting go early eases the progress back to 0.
 */
fun Modifier.ringHold(
    state: RingHoldState,
    enabled: Boolean,
    scope: CoroutineScope,
    radius: Dp = 105.dp,
    slop: Dp = 24.dp,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onOpen: () -> Unit,
): Modifier = if (!enabled) this else pointerInput(state) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val c = Offset(size.width / 2f, size.height / 2f)
        if ((down.position - c).getDistance() > radius.toPx()) return@awaitEachGesture
        onStart()
        var opened = false
        val run: Job = scope.launch {
            state.anim.animateTo(1f, tween(NOTE_HOLD_MS.toInt(), easing = LinearEasing))
            opened = true
            onOpen()
            state.anim.snapTo(0f)
        }
        val slopPx = slop.toPx()
        while (!opened) {
            val ev = awaitPointerEvent()
            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
            if (!ch.pressed || ch.isConsumed) break
            if ((ch.position - down.position).getDistance() > slopPx) break
            // Within the slop the finger is ours: the page does not start scrolling under a steady hold.
            if (ch.position != ch.previousPosition) ch.consume()
        }
        if (!opened) {
            run.cancel()
            onCancel()
            scope.launch { state.anim.animateTo(0f, tween(400)) }
        }
    }
}
