package com.yashj.bifrost.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import com.yashj.bifrost.R

// Geist for text, Doto for big numbers (web tokens.css), bundled: no download, works offline.
// Each is one variable font; a weight is a variation of it, not another file.

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, vararg weights: Int) = FontFamily(
    weights.map { w -> Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w))) },
)

val Geist = variable(R.font.geist, 400, 500, 600, 700, 800)
val Doto = variable(R.font.doto, 400, 600, 700, 800, 900)

/** The biggest text size Bifrost follows from Android's font setting (DESIGN.md: bigger breaks the cards). */
const val FONT_CAP = 1.15f

@Composable
fun ProvideFontCap(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(FONT_CAP)), content = content)
}
