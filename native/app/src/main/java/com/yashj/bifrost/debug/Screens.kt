package com.yashj.bifrost.debug

// Home, the section pages and a folder page, with the same content as Yash's phone (docs/perf/look-compare).

import com.yashj.bifrost.ui.*
import com.yashj.bifrost.nav.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Sec(val id: String, val title: String, val a: Color, val b: Color, val kicker: String, val sub: String)

val SECTIONS = listOf(
    Sec("overview", "Overview", Color(0xFFCBD5E1), Color(0xFF8B9CFF), "The big picture", "What matters most, and the notes you want to keep."),
    Sec("identity", "Identity", Color(0xFF7C5CFF), Color(0xFFE05CFF), "Who you are becoming", "Each identity, its proof and its photo."),
    Sec("todo", "To-do", Color(0xFF3B82F6), Color(0xFF22D3EE), "Today", "Sorted by your priorities. Each area shows only its next step."),
    Sec("streaks", "Streaks", Color(0xFFF59E0B), Color(0xFFF43F5E), "Showing up", "The last 35 days, one square a day."),
    Sec("playbook", "Playbook", Color(0xFF14B8A6), Color(0xFF84CC16), "Rules and knowledge", "Your rules and what you've learned. A few cards come back each day."),
)

data class Fold(val id: String, val name: String, val a: Color, val count: String, val line: String)

val FOLDERS = mapOf(
    "playbook" to listOf(
        Fold("env", "Environment", Color(0xFF14B8A6), "3 cards", "Work at the desk, never on the bed."),
        Fold("mistakes", "Past mistakes", Color(0xFFFB923C), "2 cards", "I planned 10 tasks and did none. Max 3."),
        Fold("knowledge", "Knowledge", Color(0xFF3B82F6), "3 cards", "Same thoughts lead to the same choices."),
        Fold("rules", "Rules", Color(0xFFD946EF), "6 cards", "If I open my phone in study time, it goes in the other room."),
    ),
    "overview" to listOf(
        Fold("priorities", "Priorities", Color(0xFFF59E0B), "3 areas", "Study · Coding · Gym"),
        Fold("notes", "Notes", Color(0xFFD946EF), "3 notes", "Engineers I admire debug calmly."),
    ),
    "todo" to listOf(
        Fold("study", "Study", Color(0xFF3B82F6), "#1 · 0/3", "Make 5 flash cards"),
        Fold("coding", "Coding", Color(0xFF8B5CF6), "#2 · 0/3", "Fix the login bug"),
        Fold("gym", "Gym", Color(0xFFF97316), "#3 · 0/3", "Leg day: 4 × 10 squats"),
        Fold("friends", "Friends", Color(0xFFEC4899), "0/2", "Call Rahul at 7 pm"),
    ),
)

private val IDS = listOf(Color(0xFF22C55E), Color(0xFFF43F5E), Color(0xFF06B6D4), Color(0xFFA3E635))

@Composable
fun HomeScreen(nav: Nav) {
    Column(
        Modifier.fillMaxSize()
            .then(if (Exp.off("nobg")) Modifier else Modifier.background(Brush.verticalGradient(listOf(Color(0xFF0D0B16), Bg, Color(0xFF0B0A08)))))
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(Modifier.padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("Wednesday, 9 December", style = txt(12, color = Mut))
            BasicText(
                "Bifrost",
                style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, brush = Brush.horizontalGradient(listOf(Color(0xFFB4A0FF), Color(0xFF7DD3FC), Color(0xFF86EFAC)))),
            )
        }
        for (s in SECTIONS) {
            val key = "card-${s.id}"
            GlowCard(
                s.a, s.b,
                minHeight = when (s.id) { "overview" -> 128.dp; "playbook" -> 150.dp; else -> 176.dp },
                onClick = { nav.open(Screen.Section(s.id), key) },
                face = Modifier.track(nav, key, s.a, s.b).ghost(nav, key),
            ) { CardBody(s) }
        }
        // Test switch: which close animation to try.
        BasicText(
            "Close animation: ${nav.closeStyle}  (tap to switch)",
            Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF1D1E25))
                .clickable { nav.closeStyle = if (nav.closeStyle == "A") "B" else "A" }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            style = txt(13, FontWeight.Medium, Ink2),
        )
        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun CardBody(s: Sec) {
    when (s.id) {
        "overview" -> {
            BasicText("Overview", style = TextStyle(fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp, brush = Brush.verticalGradient(listOf(Color.White, Color.White, Color(0xFF9AA3B2)))))
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in IDS) Box(Modifier.size(5.dp).clip(CircleShape).background(c))
            }
        }
        "identity" -> {
            BasicText("Identity", style = txt(17, FontWeight.SemiBold))
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (c in IDS) Box(
                    Modifier.weight(1f).aspectRatio(1f).border(6.dp, Color(0xFF2A2B33), CircleShape).padding(9.dp).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(c.copy(alpha = .95f), mix(c, Color.Black, .25f), Color(0xFF111114))))
                )
            }
            BasicText("Day 2", Modifier.padding(top = 14.dp), style = txt(14, FontWeight.Medium, Mut))
        }
        "todo" -> {
            BasicText("To-do", style = txt(17, FontWeight.SemiBold))
            BasicText("Make 5 flash cards", Modifier.padding(top = 14.dp), style = txt(21, FontWeight.Bold))
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (n in listOf("Study", "Coding", "Gym", "Friends")) Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0x0DFFFFFF)).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BasicText(n, style = txt(13, FontWeight.SemiBold))
                    BasicText("0/3", style = txt(12, color = Mut))
                }
            }
        }
        "streaks" -> {
            BasicText("Streaks", style = txt(17, FontWeight.SemiBold))
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for ((i, c) in IDS.withIndex()) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    for (r in 0 until 5) Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                        for (d in 0 until 7) Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(2.5.dp))
                                .background(if (r == 4 && d in 3..4 && i >= 0) c else Color(0xFF24252C))
                        )
                    }
                }
            }
            BasicText("2 of last 35 days", Modifier.padding(top = 12.dp), style = txt(12, FontWeight.Medium, Mut))
        }
        else -> {
            BasicText("Playbook", style = txt(17, FontWeight.SemiBold))
            BasicText("Today's reminder", Modifier.padding(top = 14.dp), style = txt(11, FontWeight.Medium, Mut))
            BasicText("Work at the desk, never on the bed.", Modifier.padding(top = 3.dp), style = txt(15, FontWeight.Medium, Ink2))
        }
    }
}

@Composable
private fun Header(kicker: String, title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        BackButton(onBack)
        Column(Modifier.padding(start = 14.dp)) {
            BasicText(kicker, style = txt(13, color = Mut, align = TextAlign.Start))
            BasicText(title, style = txt(28, FontWeight.Bold, align = TextAlign.Start))
        }
    }
}

@Composable
fun SectionScreen(nav: Nav, id: String) {
    val s = SECTIONS.first { it.id == id }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(mix(s.a, Color(0xFF0B0B0E), .06f), Bg)))
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Header(s.kicker, s.title) { nav.back() }
        BasicText(s.sub, Modifier.padding(top = 14.dp, bottom = 22.dp), style = txt(14, color = Mut, align = TextAlign.Start))
        val folders = FOLDERS[id]
        if (folders == null) {
            for (i in 1..6) Box(Modifier.fillMaxWidth().padding(bottom = 10.dp).height(64.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF15161B)))
            return@Column
        }
        for (row in folders.chunked(2)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (f in row) {
                    val key = "folder-${f.id}"
                    GlassFolder(
                        f.a, f.count, f.name, f.line,
                        onClick = { nav.open(Screen.Folder(id, f.id), key) },
                        modifier = Modifier.weight(1f),
                        body = Modifier.track(nav, key, f.a, mix(f.a, Color.White, .4f)).ghost(nav, key).cached(),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun FolderScreen(nav: Nav, screen: Screen.Folder) {
    val f = FOLDERS.getValue(screen.section).first { it.id == screen.id }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(mix(f.a, Color(0xFF0B0B0E), .06f), Bg)))
            .statusBarsPadding()
            .padding(horizontal = 12.dp),
    ) {
        Header("Playbook folder", f.name) { nav.back() }
        Box(
            Modifier.padding(top = 16.dp, bottom = 16.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFF1D1E25)).padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) { BasicText("Write a new card…", style = txt(15, color = Mut, align = TextAlign.Start)) }
        for (t in listOf(f.line, "Phone in another room while studying.", "Water bottle filled before I sit down.")) {
            Box(
                Modifier.padding(bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF16171C))
                    .border(1.dp, Color(0x12FFFFFF), RoundedCornerShape(20.dp)).padding(14.dp)
            ) { BasicText(t, style = txt(15, align = TextAlign.Start)) }
        }
    }
}

@Suppress("unused") private val keepWidth = Modifier.width(1.dp)
