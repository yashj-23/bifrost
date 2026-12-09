package com.yashj.bifrost.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.domain.PALETTE

/** The colour picker (web Swatches.tsx): the 20 palette colours, 10 to a row; the chosen one is ringed and larger. */
@Composable
fun Swatches(value: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 2.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in PALETTE.chunked(10)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (c in row) {
                val on = c.equals(value, ignoreCase = true)
                val s by animateFloatAsState(if (on) 1.1f else 1f, tween(250, easing = E), label = "swatch")
                Box(
                    Modifier.weight(1f).aspectRatio(1f).graphicsLayer { scaleX = s; scaleY = s }
                        .then(if (on) Modifier.border(2.5.dp, Color.White, CircleShape).padding(4.5.dp) else Modifier)
                        .clip(CircleShape).background(hex(c))
                        .semantics { contentDescription = "Colour $c"; selected = on }
                        .clickable { onPick(c) },
                )
            }
        }
    }
}
