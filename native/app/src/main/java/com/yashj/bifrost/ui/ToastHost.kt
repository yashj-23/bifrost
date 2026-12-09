package com.yashj.bifrost.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.Toast
import kotlinx.coroutines.delay

/** A plain toast stays 1.7 s; one with an action (Undo) 5 s (web Toast.tsx). */
const val SHOW_MS = 1700L
const val ACTION_MS = 5000L

/**
 * The toast pill at the bottom (web Toast.tsx/.css): one at a time, the head of the store's queue. It slides up,
 * leaves after its time, and its action runs once and dismisses it.
 */
@Composable
fun ToastHost(toast: Toast?, onDismiss: (Long) -> Unit) {
    // Keep the last toast drawn while it slides away.
    val last = remember { arrayOfNulls<Toast>(1) }
    if (toast != null) last[0] = toast
    val shown = last[0]
    val y by animateFloatAsState(if (toast != null) 0f else 1f, tween(450, easing = E), label = "toast")

    if (toast != null) LaunchedEffect(toast.id) {
        delay(if (toast.action != null) ACTION_MS else SHOW_MS)
        onDismiss(toast.id)
    }
    if (shown == null || y >= 1f) return
    Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.padding(bottom = 36.dp).graphicsLayer { translationY = y * 120.dp.toPx() }
                .clip(RoundedCornerShape(20.dp)).background(Color(0xFF2A2A2E))
                .heightIn(min = 40.dp).padding(horizontal = 16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(shown.text, Modifier.padding(vertical = 10.dp), style = txt(13.5f, FontWeight.SemiBold))
            shown.action?.let { a ->
                BasicText(
                    a.label,
                    Modifier.padding(start = 12.dp).heightIn(min = 44.dp).clickable {
                        a.run()
                        onDismiss(shown.id)
                    }.padding(horizontal = 6.dp, vertical = 12.dp),
                    style = txt(13.5f, FontWeight.Bold, Sky),
                )
            }
        }
    }
}
