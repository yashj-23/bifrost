package com.yashj.bifrost.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/** A how-to line that shows for a few seconds each time its page opens, then fades away (web Hint.css). */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    val a = remember { Animatable(1f) }
    LaunchedEffect(Unit) { delay(3500); a.animateTo(0f, tween(700)) }
    BasicText(text, modifier.graphicsLayer { alpha = a.value }, style = txt(13.5f, color = Mut))
}
