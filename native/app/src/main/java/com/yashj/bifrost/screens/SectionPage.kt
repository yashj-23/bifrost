package com.yashj.bifrost.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.ui.Bg
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.TopBar
import com.yashj.bifrost.ui.mix
import com.yashj.bifrost.ui.txt

/** A zoomed-in page: its colour's faint wash at the top, the top bar, an optional intro line, then the content, scrolling. */
@Composable
fun PageFrame(color: Color, small: String, title: String, onBack: () -> Unit, intro: String? = null, right: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(mix(color, Color(0xFF0B0B0E), .06f), Bg)))
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        TopBar(small, title, onBack = onBack, edge = 2.dp, right = right)
        if (intro != null) BasicText(intro, Modifier.padding(top = 2.dp, bottom = 18.dp), style = txt(14, color = Mut, align = TextAlign.Start))
        content()
        Spacer(Modifier.height(80.dp))
    }
}
