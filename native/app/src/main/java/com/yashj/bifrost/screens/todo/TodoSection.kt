package com.yashj.bifrost.screens.todo

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.TodoTab
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.screens.PageFrame
import com.yashj.bifrost.screens.home.lookOf
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.SwipeTabs
import com.yashj.bifrost.ui.txt

/** To-do, level 2 (web TodoSection.tsx): the Areas ⇄ Brain dump switch, saved in settings.todoTab. */
@Composable
fun TodoSection(store: AppStore, nav: Nav) {
    val s by store.state.collectShown()
    val tab = s.settings.todoTab
    val n = s.dump.size
    fun choose(t: TodoTab) {
        // The live value, not this composition's: the switch and the pager may hold an older copy of this function.
        if (t == store.state.value.settings.todoTab) return
        store.feel.play(Moment.Tap)
        store.act { st -> st.copy(settings = st.settings.copy(todoTab = t)) }
    }
    PageFrame(lookOf(SectionId.Todo).a, "Today", "To-do", onBack = { nav.pop() }) {
        SwipeTabs(listOf(TodoTab.Areas to "Areas", TodoTab.Dump to if (n > 0) "Brain dump · $n" else "Brain dump"), tab, ::choose, "To-do view", "todoSides") { t ->
            if (t == TodoTab.Areas) AreasGrid(store, nav, s) else DumpPane(store, s)
        }
    }
}

