package com.yashj.bifrost.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A round back button. */
@Composable
fun BackButton(onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF1D1E25)).semantics { contentDescription = "Back" }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(IconName.Back) }
}

/**
 * A page's top bar (web TopBar.tsx): back, a small line over the title, and optional buttons on the right.
 * `edge` is its side padding; a page that already pads its content passes the difference.
 */
@Composable
fun TopBar(small: String, title: String, onBack: () -> Unit, edge: Dp = 18.dp, right: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = edge, end = edge, top = 18.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackButton(onBack)
        Column(Modifier.weight(1f)) {
            BasicText(small, style = txt(13, color = Mut, align = TextAlign.Start))
            BasicText(title, style = txt(28, FontWeight.Bold, align = TextAlign.Start).merge(TextStyle(letterSpacing = (-.03).em, lineHeight = 1.05.em)))
        }
        right()
    }
}
