package com.yashj.bifrost.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * One thing drawn over the whole app, outside the pages' own layers. A page lives in an off-screen layer (nav/Zoom),
 * which Android paints again in full whenever anything inside it changes: an animation drawn there every frame cost
 * the M13 ~37 ms a frame. The identity note's eclipse and card (N8) are drawn here instead.
 */
class TopLayer {
    var content: (@Composable () -> Unit)? by mutableStateOf(null)
}

val LocalTopLayer = staticCompositionLocalOf { TopLayer() }
