package com.yashj.bifrost.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val FAB_HOLD_MS = 650

/**
 * The round + button (web Fab.tsx): a tap is Quick capture; holding it 650 ms is Settings. A ring fills while held.
 */
@Composable
fun Fab(onTap: () -> Unit, onHold: () -> Unit, modifier: Modifier = Modifier) {
    val tap by rememberUpdatedState(onTap)
    val hold by rememberUpdatedState(onHold)
    val scope = rememberCoroutineScope()
    val ring = remember { Animatable(0f) }
    Box(
        modifier.size(60.dp)
            .scale(1f - .08f * ring.value)
            .drawWithContent {
                drawContent()
                if (ring.value > 0f) drawArc(Ink, -90f, 360f * ring.value, false, topLeft = androidx.compose.ui.geometry.Offset(-6.dp.toPx(), -6.dp.toPx()), size = androidx.compose.ui.geometry.Size(size.width + 12.dp.toPx(), size.height + 12.dp.toPx()), style = Stroke(3.dp.toPx()))
            }
            .clip(CircleShape).background(Ink)
            .semantics {
                contentDescription = "Quick capture. Hold for settings"
                role = Role.Button
                onClick { tap(); true }
                onLongClick { hold(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    var held = false
                    val fill = scope.launch { ring.snapTo(0f); ring.animateTo(1f, tween(FAB_HOLD_MS, easing = LinearEasing)) }
                    val timer: Job = scope.launch { delay(FAB_HOLD_MS.toLong()); held = true; hold() }
                    val up = waitForUpOrCancellation()
                    timer.cancel(); fill.cancel()
                    scope.launch { ring.snapTo(0f) }
                    if (up != null && !held) { up.consume(); tap() }
                }
            },
        contentAlignment = Alignment.Center,
    ) { Icon(IconName.Plus, Bg, 24.dp) }
}
