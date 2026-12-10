package com.yashj.bifrost.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.domain.previewRuleChange
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.Segmented
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.txt

/**
 * The streak rule (web StreakRule.tsx): how many of the 4 ticks make a day count. Picking a new rule first lists
 * the streaks that would change; nothing is saved until Apply.
 */
@Composable
fun StreakRule(store: AppStore) {
    val s by store.state.collectShown()
    val today by store.today.collectShown()
    val min = s.settings.streakMinTicks
    var picked by remember { mutableStateOf<Int?>(null) }
    Segmented(
        (1..4).map { it to if (it == 1) "1 tick" else "$it ticks" }, picked ?: min,
        { v -> picked = if (v == min) null else v; store.feel.play(Moment.Tap) }, "A day counts with at least",
    )
    val p = picked ?: return
    val changes = remember(s, today, p) { previewRuleChange(s, p, today, store.zone()) }
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (changes.isEmpty()) BasicText("No streak changes.", style = txt(13.5f, color = Mut, align = TextAlign.Start))
        for (c in changes) BasicText("${c.name}: ${c.from} → ${c.to} days", style = txt(13.5f, align = TextAlign.Start))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", { picked = null }, Modifier.weight(1f))
            SolidButton("Apply", {
                store.act(important = true) { it.copy(settings = it.settings.copy(streakMinTicks = p)) }
                store.feel.play(Moment.On)
                picked = null
            }, Modifier.weight(1f))
        }
    }
}
