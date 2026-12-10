package com.yashj.bifrost.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** After 3 failed saves in a row (web SaveBanner.tsx): says so and offers Export backup. Hides after a good save. */
@Composable
fun SaveBanner(visible: Boolean, onExport: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible, modifier,
        enter = slideInVertically(tween(250)) { -it } + fadeIn(tween(250)),
        exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(150)),
    ) {
        Row(
            Modifier.statusBarsPadding().padding(10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF7F1D1D))
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Assertive }.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("Your changes couldn't be saved.", Modifier.weight(1f), style = txt(14, FontWeight.SemiBold, align = TextAlign.Start))
            BasicText(
                "Export backup",
                Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x33FFFFFF)).clickable(onClick = onExport).padding(horizontal = 14.dp, vertical = 11.dp),
                style = txt(13, FontWeight.SemiBold),
            )
        }
    }
}
