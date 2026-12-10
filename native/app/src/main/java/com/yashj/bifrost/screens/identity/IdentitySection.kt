package com.yashj.bifrost.screens.identity

import com.yashj.bifrost.nav.collectShown
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.identitiesByArea
import com.yashj.bifrost.nav.IdentityPage
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.nav.ghost
import com.yashj.bifrost.nav.navKey
import com.yashj.bifrost.nav.track
import com.yashj.bifrost.screens.PageFrame
import com.yashj.bifrost.screens.home.lookOf
import com.yashj.bifrost.ui.GlassFolder
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.cached
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.mix
import com.yashj.bifrost.ui.txt

const val OTHER_COLOR = "#94A3B8"
private const val PICS_MAX = 3

/**
 * Identity, level 2 (web IdentitySection.tsx, APP-GUIDE §6a): one glass folder per area with its identity photos
 * peeking out, an "Other" folder for identities whose area is archived, then the dashed New identity folder.
 * A folder opens its first identity; the others are one tap away on that page.
 */
@Composable
fun IdentitySection(store: AppStore, nav: Nav) {
    val s by store.state.collectShown()
    val groups = remember(s) { identitiesByArea(s) }
    PageFrame(lookOf(SectionId.Identity).a, "Who I'm becoming", "Identity", onBack = { nav.pop() }, intro = "One folder per area. Some areas have two identities.") {
        val cells: List<@Composable (Modifier) -> Unit> = groups.map { g ->
            @Composable { m: Modifier ->
                val first = g.identities.first()
                val route = IdentityPage(first.id)
                val key = navKey(route)
                val a = hex(g.area?.color ?: OTHER_COLOR)
                val n = g.identities.size
                GlassFolder(
                    a, if (n == 1) "1 identity" else "$n identities", g.area?.name ?: "Other", g.identities.joinToString(" · ") { it.name },
                    onClick = { nav.push(route, key) }, modifier = m,
                    body = Modifier.track(nav, key, a, mix(a, Color.White, .4f), opens = route).ghost(nav, key).cached(),
                    pics = g.identities.take(PICS_MAX).map { hex(it.color) to it.photoId },
                )
            }
        } + listOf(@Composable { m: Modifier -> NewFolder(m) { store.openSheet(IdentityNew) } })
        for (row in cells.chunked(2)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (c in row) c(Modifier.weight(1f))
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** The dashed "New identity" folder (web .fd.new). */
@Composable
private fun NewFolder(modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.padding(top = 48.dp).fillMaxWidth().height(84.dp).border(1.5.dp, Color(0x22FFFFFF), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
            Icon(IconName.Plus)
        }
        BasicText("New identity", Modifier.padding(top = 10.dp), style = txt(16, FontWeight.SemiBold))
    }
}
