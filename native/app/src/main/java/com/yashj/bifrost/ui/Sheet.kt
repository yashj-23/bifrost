package com.yashj.bifrost.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private const val OPEN_MS = 500
private const val SCRIM_MS = 300

/**
 * A bottom sheet (web Sheet.tsx/.css): slides up over a dimmed screen; back, or a tap on the dim, slides it down and
 * then calls onClose. One at a time: the store holds the open sheet. It rides up above the keyboard.
 */
@Composable
fun Sheet(onClose: () -> Unit, title: String? = null, sub: String? = null, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val y = remember { Animatable(1f) } // 1 = below the screen, 0 = up
    val closing = remember { booleanArrayOf(false) }
    LaunchedEffect(Unit) { y.animateTo(0f, tween(OPEN_MS, easing = E)) }
    fun close() {
        if (closing[0]) return
        closing[0] = true
        scope.launch { y.animateTo(1f, tween(OPEN_MS * 3 / 4, easing = E)); onClose() }
    }
    BackHandler { close() }

    BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
        val most = maxHeight * .75f
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = 1f - y.value }.background(Color(0xAA000000))
                .clickable(remember { MutableInteractionSource() }, indication = null) { close() },
        )
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(10.dp).fillMaxWidth()
                .heightIn(max = most)
                .graphicsLayer { translationY = y.value * size.height * 1.2f }
                .clip(RoundedCornerShape(32.dp)).background(Color(0xF21B1C23))
                // Taps inside stay inside (a gesture catcher, not a click, so TalkBack still reads each part).
                .pointerInput(Unit) { detectTapGestures { } }
                .verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
            if (title != null) BasicText(title, Modifier.padding(bottom = 4.dp), style = txt(20, FontWeight.Bold, align = TextAlign.Start))
            if (sub != null) BasicText(sub, Modifier.padding(bottom = 14.dp), style = txt(13.5f, color = Mut, align = TextAlign.Start))
            content()
        }
    }
}
