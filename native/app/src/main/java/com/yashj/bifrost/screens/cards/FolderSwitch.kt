package com.yashj.bifrost.screens.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.txt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Yash's N5 pick A1: a ruby knob with white text (was teal to sky).
private val Knob = com.yashj.bifrost.ui.Ruby
private val KnobDeep = Color(0xFFBE123C)
private val OnKnob = Color.White
private val TAB = 84.dp
private const val PAD = 2f // dp

/**
 * The small centred Folders | Cards switch on a folder page (Yash's pick, N4a round 4: A2 + A3's glow). A teal→sky
 * knob sits under the chosen side. On a change its front edge leaves first and its back edge catches up (a short
 * stretch), and a soft glow is left behind it and fades. 30 dp to look at, 40 dp to touch.
 */
@Composable
fun FolderSwitch(side: Int, folders: Int, cards: Int, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val d = LocalDensity.current
    val tabPx = with(d) { TAB.toPx() }
    val padPx = with(d) { PAD.dp.toPx() }
    fun leftOf(i: Int) = padPx + i * tabPx
    val left = remember { Animatable(leftOf(side)) }
    val right = remember { Animatable(leftOf(side) + tabPx) }
    val trail = remember { Animatable(1f) }
    val from = remember { floatArrayOf(leftOf(side)) }

    LaunchedEffect(side) {
        val l = leftOf(side)
        if (left.targetValue == l) return@LaunchedEffect
        from[0] = left.value
        val toRight = l > left.value
        val lead = tween<Float>(240, easing = FastOutSlowInEasing)
        val follow = tween<Float>(300, delayMillis = 110, easing = FastOutSlowInEasing)
        coroutineScope {
            launch { left.animateTo(l, if (toRight) follow else lead) }
            launch { right.animateTo(l + tabPx, if (toRight) lead else follow) }
            launch { trail.snapTo(0f); delay(60); trail.animateTo(1f, tween(620)) }
        }
    }

    Box(modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.width(TAB * 2 + (PAD * 2).dp).height(30.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF121318))
                .border(1.dp, Color(0x10FFFFFF), RoundedCornerShape(10.dp))
                .drawBehind {
                    val h = size.height - 2 * padPx
                    val r = CornerRadius(8.dp.toPx())
                    // The glow left behind, from where the knob was to where it is going.
                    val t = trail.value
                    if (t < 1f) {
                        val a = from[0]; val b = left.targetValue
                        val x0 = minOf(a, b); val x1 = maxOf(a, b) + tabPx
                        val fade = if (b > a) listOf(Knob.copy(alpha = 0f), Knob.copy(alpha = .45f)) else listOf(Knob.copy(alpha = .45f), Knob.copy(alpha = 0f))
                        drawRoundRect(Brush.horizontalGradient(fade, x0, x1), Offset(x0, padPx), Size(x1 - x0, h), r, alpha = 1f - t)
                    }
                    drawRoundRect(Brush.verticalGradient(listOf(Knob, KnobDeep), padPx, padPx + h), Offset(left.value, padPx), Size(right.value - left.value, h), r)
                },
        )
        Row {
            for ((i, label) in listOf("Folders" to folders, "Cards" to cards).withIndex()) {
                val on = i == side
                Box(
                    Modifier.width(TAB).height(40.dp)
                        .clearAndSetSemantics { contentDescription = "${label.first}, ${label.second}"; role = Role.Tab; selected = on; onClick { onPick(i); true } }
                        .clickable(remember { MutableInteractionSource() }, null) { onPick(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("${label.first} ${label.second}", Modifier.padding(top = 1.dp), style = txt(12, FontWeight.SemiBold, if (on) OnKnob else Mut))
                }
            }
        }
    }
}
