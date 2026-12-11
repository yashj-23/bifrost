package com.yashj.bifrost.screens.todo

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.nextStep
import com.yashj.bifrost.domain.orderedAreas
import com.yashj.bifrost.domain.progress
import com.yashj.bifrost.domain.rankOf
import com.yashj.bifrost.domain.routineProgress
import com.yashj.bifrost.nav.Area
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.Routines
import com.yashj.bifrost.nav.Route
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.nav.ghost
import com.yashj.bifrost.nav.navKey
import com.yashj.bifrost.nav.track
import com.yashj.bifrost.screens.home.nextLine
import com.yashj.bifrost.ui.GlassFolder
import com.yashj.bifrost.ui.NewFolder
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.mix

const val ROUTINES_COLOR = "#22C55E"

/** One area folder's numbers (web AreaFolder). */
private class Folder(val route: Route, val color: Color, val name: String, val count: String, val line: String)

private fun folders(s: AppState, today: String): List<Folder> = orderedAreas(s).map { a ->
    val p = progress(s, a.id, today)
    val rank = rankOf(s, a.id)
    Folder(Area(a.id), hex(a.color), a.name, "${if (rank != null) "#$rank · " else ""}${p.done}/${p.total}", nextLine(nextStep(s, a.id, today), p.total))
} + routineProgress(s, today).let { p -> Folder(Routines, hex(ROUTINES_COLOR), "Routines", "${p.done}/${p.total}", "Every day, no matter what") }

/**
 * The Areas side of To-do (web AreasGrid.tsx): a glass folder per area in priority order ("#rank · done/total" and
 * NEXT), then Routines, then the dashed New area folder.
 */
@Composable
internal fun AreasGrid(store: AppStore, nav: Nav, s: AppState) {
    val today by store.today.collectShown()
    val list = remember(s, today) { folders(s, today) }
    Spacer(Modifier.height(14.dp))
    val cells: List<@Composable (Modifier) -> Unit> = list.map { f ->
        @Composable { m: Modifier ->
            val key = navKey(f.route)
            GlassFolder(
                f.color, f.count, f.name, onClick = { nav.push(f.route, key) }, modifier = m,
                body = Modifier.track(nav, key, f.color, mix(f.color, Color.White, .4f), opens = f.route, ringGap = com.yashj.bifrost.ui.FOLDER_RING_GAP).ghost(nav, key),
            )
        }
    } + listOf(@Composable { m: Modifier -> NewFolder("New area", m) { store.openSheet(AreaNew) } })
    for (row in cells.chunked(2)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for (c in row) c(Modifier.weight(1f))
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}
