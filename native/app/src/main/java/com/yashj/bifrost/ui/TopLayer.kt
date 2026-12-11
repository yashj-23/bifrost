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
        private set

    /** Who drew [content]: only they can take it away. */
    var owner: Any? by mutableStateOf(null)
        private set

    fun show(owner: Any, content: @Composable () -> Unit) {
        this.owner = owner
        this.content = content
    }

    /** Takes the overlay away if [owner] still owns it; a page that left late can't clear the page that came next. */
    fun clear(owner: Any) {
        if (this.owner !== owner) return
        this.owner = null
        content = null
    }
}

val LocalTopLayer = staticCompositionLocalOf { TopLayer() }
