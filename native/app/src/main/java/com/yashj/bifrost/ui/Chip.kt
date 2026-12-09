package com.yashj.bifrost.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * A toggle chip (web Chip.tsx). With a colour it leads with the identity's small round picture; the photo itself
 * arrives with identities (N1), until then its gradient.
 */
@Composable
fun Chip(label: String, pressed: Boolean, onClick: () -> Unit, color: Color? = null, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(if (pressed) Color.White else Card2, tween(300), label = "chip")
    val fg by animateColorAsState(if (pressed) Color(0xFF0B0B0F) else Mut, tween(300), label = "chip")
    Row(
        modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(bg).semantics { selected = pressed }.clickable(onClick = onClick)
            .padding(start = if (color != null) 5.dp else 14.dp, end = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (color != null) Box(Modifier.size(30.dp).clip(CircleShape).background(Brush.linearGradient(listOf(color, mix(color, Color.White, .55f)))))
        BasicText(label, style = txt(13.5f, FontWeight.SemiBold, fg))
    }
}
