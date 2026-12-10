package com.yashj.bifrost.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The .seg switch (Dots / Flowers): one pressed option at a time (web Segmented.tsx). */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, value: T, onChange: (T) -> Unit, label: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Card2).padding(4.dp).semantics { contentDescription = label }) {
        for ((v, text) in options) {
            val on = v == value
            val bg by animateColorAsState(if (on) Ink else Card2, tween(300), label = "seg")
            val fg by animateColorAsState(if (on) Bg else Mut, tween(300), label = "seg")
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(20.dp)).background(bg)
                    .semantics { selected = on }.clickable { onChange(v) },
                contentAlignment = Alignment.Center,
            ) { BasicText(text, style = txt(14, FontWeight.SemiBold, fg)) }
        }
    }
}
