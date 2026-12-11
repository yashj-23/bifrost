package com.yashj.bifrost.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Design tokens, copied from src/styles/tokens.css (the prototype's :root), not reinvented.

val Bg = Color(0xFF060608)
val Page = Color(0xFF050507)
val Card = Color(0xFF121217)
val Card2 = Color(0xFF191920)
val Ink = Color(0xFFF4F4F6)
val Ink2 = Color(0xFFECEDF1)
val Mut = Color(0xFF9496A1)
val Line = Color(0x12FFFFFF)
val Off = Color(0x14FFFFFF)
/** The fallback accent (toast actions). */
val Sky = Color(0xFF7DD3FC)
/** Yash's N5 accent (A1): ruby, with a lighter ruby for signs on dark. */
val Ruby = Color(0xFFE11D48)
val RubyLight = Color(0xFFFB7185)

/** --E: the ease every slide and press uses. */
val E = CubicBezierEasing(.22f, 1f, .36f, 1f)

const val HOLD_MS = 650

val CardShape = RoundedCornerShape(30.dp)

/** CSS color-mix(in srgb, a t%, b). */
fun mix(a: Color, b: Color, t: Float): Color =
    Color(b.red + (a.red - b.red) * t, b.green + (a.green - b.green) * t, b.blue + (a.blue - b.blue) * t, 1f)

/** "#3B82F6" → Color. */
fun hex(s: String): Color = Color(0xFF000000 or s.removePrefix("#").toLong(16))

/** Text in Geist. Sizes are the web's px, as sp (capped at 1.15× by ProvideFontCap). */
fun txt(size: Number, weight: FontWeight = FontWeight.Normal, color: Color = Ink, align: TextAlign = TextAlign.Center) =
    TextStyle(fontSize = size.toFloat().sp, fontWeight = weight, color = color, textAlign = align, fontFamily = Geist)

/** Big numbers in Doto. */
fun num(size: Number, weight: FontWeight = FontWeight.Bold, color: Color = Ink) =
    TextStyle(fontSize = size.toFloat().sp, fontWeight = weight, color = color, fontFamily = Doto)
