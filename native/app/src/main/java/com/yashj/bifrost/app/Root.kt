package com.yashj.bifrost.app

import com.yashj.bifrost.screens.home.DumpIt
import com.yashj.bifrost.feel.Moment

import com.yashj.bifrost.nav.collectShown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.nav.App
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.Route
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.screens.identity.IdentityNew
import com.yashj.bifrost.screens.identity.IdentityRead
import com.yashj.bifrost.screens.streaks.StreaksSection
import com.yashj.bifrost.screens.streaks.BigStreak
import com.yashj.bifrost.screens.todo.RoutineEdit
import com.yashj.bifrost.screens.todo.RoutineSheet
import com.yashj.bifrost.nav.Streak
import com.yashj.bifrost.screens.identity.IdentityEdit
import com.yashj.bifrost.screens.identity.EditIdentitySheet
import com.yashj.bifrost.screens.identity.ReadListSheet
import com.yashj.bifrost.nav.IdentityPage
import com.yashj.bifrost.screens.identity.IdentityScreen
import com.yashj.bifrost.screens.identity.IdentitySection
import com.yashj.bifrost.screens.identity.NewIdentitySheet
import com.yashj.bifrost.ui.LocalBursts
import com.yashj.bifrost.ui.LocalPhotos
import androidx.compose.runtime.CompositionLocalProvider
import com.yashj.bifrost.screens.home.HomeScreen
import com.yashj.bifrost.screens.home.SectionPlaceholder
import com.yashj.bifrost.screens.home.homeModel
import com.yashj.bifrost.screens.home.INTRO_MS
import com.yashj.bifrost.screens.home.Intro
import kotlinx.coroutines.launch
import com.yashj.bifrost.ui.BurstLayer
import com.yashj.bifrost.ui.Bursts
import com.yashj.bifrost.ui.ProvideFontCap
import com.yashj.bifrost.ui.ToastHost

/** Home with the store's live data: the model is worked out again only when the document or the day changes. */
@Composable
fun HomeRoot(store: AppStore, nav: Nav, photos: Photos?, introT: () -> Float = { com.yashj.bifrost.screens.home.INTRO_MS.toFloat() }) {
    val s by store.state.collectShown()
    val today by store.today.collectShown()
    val m = remember(s, today) { homeModel(s, today, store.zone()) }
    HomeScreen(m, nav, photos, introT = introT, onCapture = { store.feel.play(Moment.Open); store.openSheet(DumpIt) }, onSettings = { store.feel.play(Moment.Open); store.openSheet(com.yashj.bifrost.screens.settings.Settings) })
}

/** The whole app: the zoom stack, then the confetti and the toast over everything. */
@Composable
fun Root(store: AppStore, nav: Nav, photos: Photos?, bursts: Bursts) {
    nav.sheetOpen = { store.ui.value.sheet != null }
    // The Settings switches reach the sounds and buzzes as soon as they change.
    val settings = store.state.collectAsState().value.settings
    androidx.compose.runtime.LaunchedEffect(settings.sound, settings.volume, settings.vibration) {
        store.feel.prefs(com.yashj.bifrost.feel.FeelPrefs(settings.sound, settings.volume.toFloat(), settings.vibration))
    }
    nav.closeSheet = store::closeSheet
    ProvideFontCap {
        Box(Modifier.fillMaxSize()) {
            val top = androidx.compose.runtime.remember { com.yashj.bifrost.ui.TopLayer() }
            CompositionLocalProvider(LocalPhotos provides photos, LocalBursts provides bursts, com.yashj.bifrost.ui.LocalTopLayer provides top) {
                // The intro's clock (ms); Home's cards read it to rise as the dark lifts.
                val introT = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (store.introPlayed) INTRO_MS.toFloat() else 0f) }
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    if (nav.reduced) store.introPlayed = true
                    if (!store.introPlayed) {
                        // Let the first frames of app start settle, or the phone drops the bridge's drawing.
                        repeat(3) { androidx.compose.runtime.withFrameNanos { } }
                        kotlinx.coroutines.delay(120)
                        introT.animateTo(INTRO_MS.toFloat(), androidx.compose.animation.core.tween(INTRO_MS, easing = androidx.compose.animation.core.LinearEasing))
                        store.introPlayed = true
                    }
                }
                val introNow = { if (store.introPlayed) INTRO_MS.toFloat() else introT.value }
                App(nav, home = { HomeRoot(store, nav, photos, introNow) }) { r -> Page(store, nav, r) }
                top.content?.let { c -> androidx.compose.runtime.key(top.owner) { c() } }
                if (!store.introPlayed) {
                    val scope = androidx.compose.runtime.rememberCoroutineScope()
                    Intro(introNow) { store.introPlayed = true; scope.launch { introT.snapTo(INTRO_MS.toFloat()) } }
                }
                val ui by store.ui.collectAsState()
                Sheets(store, nav, ui.sheet)
            }
            BurstLayer(bursts)
            val ui by store.ui.collectAsState()
            val context = androidx.compose.ui.platform.LocalContext.current
            com.yashj.bifrost.ui.SaveBanner(ui.saveFailed, { com.yashj.bifrost.screens.settings.backUpNow(context, store) }, Modifier.align(Alignment.TopCenter))
            ToastHost(ui.toast, store::dismissToast)
        }
    }
}

/** The page for a route; the sections still to come (N2, N3) show their placeholder. */
@Composable
private fun Page(store: AppStore, nav: Nav, r: Route) {
    when {
        r == Section(SectionId.Identity) -> IdentitySection(store, nav)
        r is IdentityPage -> IdentityScreen(store, nav, r.id)
        r == Section(SectionId.Streaks) -> StreaksSection(store, nav)
        r == Section(SectionId.Overview) -> com.yashj.bifrost.screens.cards.OverviewSection(store, nav)
        r == Section(SectionId.Playbook) -> com.yashj.bifrost.screens.cards.PlaybookSection(store, nav)
        r == Section(SectionId.Todo) -> com.yashj.bifrost.screens.todo.TodoSection(store, nav)
        r is com.yashj.bifrost.nav.Folder -> com.yashj.bifrost.screens.cards.CardsPage(store, nav, r.id)
        r == com.yashj.bifrost.nav.Notes -> com.yashj.bifrost.screens.cards.NotesPage(store, nav)
        r == com.yashj.bifrost.nav.Priorities -> com.yashj.bifrost.screens.cards.PrioritiesPage(store, nav)
        r == com.yashj.bifrost.nav.Routines -> com.yashj.bifrost.screens.todo.RoutinesPage(store, nav)
        r is com.yashj.bifrost.nav.Area -> com.yashj.bifrost.screens.todo.AreaPage(store, nav, r.id)
        r is Streak -> BigStreak(store, nav, r.id, r.isRoutine)
        r is Section -> SectionPlaceholder(r.s, nav)
    }
}

/** The open sheet, if any (one at a time). */
@Composable
private fun Sheets(store: AppStore, nav: Nav, sheet: Sheet?) {
    when (sheet) {
        IdentityNew -> NewIdentitySheet(store)
        is IdentityRead -> ReadListSheet(store, sheet)
        is IdentityEdit -> EditIdentitySheet(store, nav, sheet)
        is RoutineEdit -> RoutineSheet(store, nav, sheet)
        com.yashj.bifrost.screens.todo.AreaNew -> com.yashj.bifrost.screens.todo.NewAreaSheet(store)
        is com.yashj.bifrost.screens.todo.AreaEdit -> com.yashj.bifrost.screens.todo.EditAreaSheet(store, nav, sheet)
        com.yashj.bifrost.screens.todo.SortIt -> com.yashj.bifrost.screens.todo.SortSheet(store)
        DumpIt -> com.yashj.bifrost.screens.home.DumpItSheet(store)
        is com.yashj.bifrost.screens.recovery.Fixed -> com.yashj.bifrost.screens.recovery.FixedSheet(store, sheet)
        com.yashj.bifrost.screens.settings.Settings -> com.yashj.bifrost.screens.settings.SettingsSheet(store)
        is com.yashj.bifrost.screens.cards.PriorityRemove -> com.yashj.bifrost.screens.cards.PriorityRemoveSheet(store, sheet)
        is com.yashj.bifrost.screens.cards.FolderEdit -> com.yashj.bifrost.screens.cards.FolderEditSheet(store, nav, sheet)
        is com.yashj.bifrost.screens.cards.CardEdit -> com.yashj.bifrost.screens.cards.CardSheet(store, sheet)
        com.yashj.bifrost.screens.cards.OverviewAdd -> com.yashj.bifrost.screens.cards.OverviewAddSheet(store)
        com.yashj.bifrost.screens.cards.NoteNew -> com.yashj.bifrost.screens.cards.NoteNewSheet(store)
        is com.yashj.bifrost.screens.cards.FolderNew -> com.yashj.bifrost.screens.cards.FolderNewSheet(store, sheet)
        is com.yashj.bifrost.screens.cards.FolderMenu -> com.yashj.bifrost.screens.cards.FolderMenuSheet(store, nav, sheet)
        is com.yashj.bifrost.screens.todo.StepMenu -> com.yashj.bifrost.screens.todo.StepMenuSheet(store, sheet)
        else -> {}
    }
}
