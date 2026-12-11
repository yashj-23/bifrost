package com.yashj.bifrost.screens.home

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.nav.ghost
import com.yashj.bifrost.nav.navKey
import com.yashj.bifrost.nav.track
import com.yashj.bifrost.ui.Bg
import com.yashj.bifrost.ui.Geist
import com.yashj.bifrost.ui.GlowCard
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.TopBar
import com.yashj.bifrost.ui.mix
import com.yashj.bifrost.ui.txt

/** Home, level 1 (web Home.tsx): the date and the title, then the 5 cards. Each card zooms into its section. */
@Composable
fun HomeScreen(m: HomeModel, nav: Nav, photos: Photos?, introT: () -> Float = { INTRO_MS.toFloat() }, onCapture: () -> Unit = {}, onSettings: () -> Unit = {}) {
  androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0D0B16), Bg, Color(0xFF0B0A08))))
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(Modifier.padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(m.date, style = txt(12, color = Mut))
            BasicText(
                "Bifrost",
                // Hidden while the intro's own word flies here, so the two never show at once.
                Modifier.graphicsLayer { alpha = if (introT() >= INTRO_MS) 1f else 0f },
                style = TextStyle(fontFamily = Geist, fontSize = 26.sp, fontWeight = FontWeight.Bold, brush = Brush.horizontalGradient(listOf(Color(0xFFB4A0FF), Color(0xFF7DD3FC), Color(0xFF86EFAC)))),
            )
        }
        SECTION_LOOKS.forEachIndexed { i, look ->
            val route = Section(look.id)
            val key = navKey(route)
            // Cards rise into place as the intro's dark lifts; read in the layer, so no frame recomposes.
            androidx.compose.foundation.layout.Box(Modifier.graphicsLayer {
                val e = cardIn(introT(), i)
                translationY = 26.dp.toPx() * (1f - e)
                val s = .97f + .03f * e
                scaleX = s; scaleY = s
                alpha = e
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
            }) {
            GlowCard(
                look.a, look.b,
                minHeight = look.minHeight.dp,
                onClick = { nav.push(route, key) },
                face = Modifier.testTag("card-$key").track(nav, key, look.a, look.b, opens = route).ghost(nav, key),
            ) {
                when (look.id) {
                    SectionId.Overview -> OverviewBody(m)
                    SectionId.Identity -> IdentityBody(m, photos)
                    SectionId.Todo -> TodoBody(m)
                    SectionId.Streaks -> StreaksBody(m)
                    SectionId.Playbook -> PlaybookBody(m)
                }
            }
            }
        }
        Spacer(Modifier.height(80.dp))
    }
    com.yashj.bifrost.ui.Fab(onCapture, onSettings, Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 24.dp))
  }
}

/** A section's page until its slice lands (N1–N3): its top bar and a line saying so. */
@Composable
fun SectionPlaceholder(id: SectionId, nav: Nav) {
    val look = lookOf(id)
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(mix(look.a, Color(0xFF0B0B0E), .06f), Bg))).padding(horizontal = 16.dp),
    ) {
        TopBar(look.kicker, look.title, onBack = { nav.pop() }, edge = 2.dp)
        BasicText("This page comes in the next part.", Modifier.padding(top = 14.dp), style = txt(14, color = Mut))
    }
}
