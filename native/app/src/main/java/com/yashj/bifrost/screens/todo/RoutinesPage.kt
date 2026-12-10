package com.yashj.bifrost.screens.todo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.addRoutine
import com.yashj.bifrost.domain.isTicked
import com.yashj.bifrost.domain.routinesForToday
import com.yashj.bifrost.domain.toggleRoutine
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.screens.PageFrame
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt
import java.time.Instant

/**
 * Routines, level 3 (web RoutinesPage.tsx): today's routines, hold to tick (they reset each morning), add at the
 * bottom. A long press opens the routine's sheet: name, colour, days of the week, archive.
 */
@Composable
fun RoutinesPage(store: AppStore, nav: Nav) {
    val s by store.state.collectShown()
    val today by store.today.collectShown()
    val list = remember(s, today) { routinesForToday(s, today).map { it to isTicked(s, it.id, today) } }
    var draft by remember { mutableStateOf("") }
    val green = hex(ROUTINES_COLOR)

    fun add() {
        if (draft.isBlank()) return
        store.act { addRoutine(it, draft, null, Instant.now()) }
        draft = ""
        store.feel.play(Moment.On)
    }

    Box(Modifier.imePadding()) {
        PageFrame(green, "Every day", "Routines", onBack = { nav.pop() }) {
            for ((r, ticked) in list) key(r.id) {
                HoldStepRow(r.name, ticked, hex(r.color), onToggle = {
                    val day = store.today.value
                    store.act { toggleRoutine(it, r.id, day) }
                    store.feel.play(if (ticked) Moment.Off else Moment.On)
                }, onHint = { store.toast("Hold to tick") }, onMenu = { store.feel.play(Moment.Open); store.openSheet(RoutineEdit(r.id)) },
                    onStart = { store.feel.hold() })
            }
            if (list.isEmpty()) BasicText("Nothing today. Add a routine below.", Modifier.padding(vertical = 18.dp), style = txt(14, color = Mut, align = TextAlign.Start))
            BasicText("Add a routine", Modifier.padding(top = 22.dp, bottom = 10.dp), style = txt(12.5f, FontWeight.SemiBold, Mut, TextAlign.Start))
            Field(draft, LIMITS.NAME, { draft = it }, store::toastOnce, "e.g. Water 2 L", accent = green, onSubmit = ::add, submitLabel = "Add routine", label = "New routine")
        }
    }
}
