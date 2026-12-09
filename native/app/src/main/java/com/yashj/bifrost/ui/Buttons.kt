package com.yashj.bifrost.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Shape = RoundedCornerShape(26.dp)

/** The sheet's main button (web .solid): white, dark text; faded and inert when not ready. */
@Composable
fun SolidButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Color.White) {
    Box(
        modifier.alpha(if (enabled) 1f else .4f).heightIn(min = 52.dp).clip(Shape).background(color)
            .semantics { if (!enabled) disabled() }.clickable(enabled = enabled, onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(label, style = txt(16, FontWeight.Bold, Color(0xFF0B0B0F))) }
}

/** The quiet button beside it (web .ghost). */
@Composable
fun GhostButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Ink) {
    Box(
        modifier.heightIn(min = 52.dp).clip(Shape).background(Color(0x14FFFFFF)).clickable(onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(label, style = txt(16, FontWeight.SemiBold, color)) }
}

/** A small grey label over a field (web .lab / h4). */
@Composable
fun Label(text: String, modifier: Modifier = Modifier) =
    BasicText(text, modifier.padding(top = 14.dp, bottom = 6.dp), style = txt(13, FontWeight.Bold, Mut, androidx.compose.ui.text.style.TextAlign.Start))
