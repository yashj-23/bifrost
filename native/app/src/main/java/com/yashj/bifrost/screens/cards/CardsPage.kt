package com.yashj.bifrost.screens.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.domain.Folder
import com.yashj.bifrost.domain.FolderKind
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.addCard
import com.yashj.bifrost.domain.childFolders
import com.yashj.bifrost.domain.mainLine
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.screens.PageFrame
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.NewFolder
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt
import java.time.Instant
import com.yashj.bifrost.domain.Section as Part
import com.yashj.bifrost.nav.Folder as FolderRoute

data class FolderEdit(val id: Id) : Sheet
data class CardEdit(val id: Id) : Sheet

/**
 * A folder, level 3 and deeper (web CardsPage.tsx): Playbook folders, Notes and own Overview folders share it. Two
 * sides behind a small centred switch, swiped like pages: Folders (its sub-folders, long press one for its menu, and
 * "New folder") and Cards (write a card, newest first, then the cards: main line only; tap one to edit or delete it).
 */
@Composable
fun CardsPage(store: AppStore, nav: Nav, folderId: Id) {
    val s by store.state.collectShown()
    // Deleting the folder zooms back out: keep drawing what it last showed, so the page doesn't go blank mid-zoom.
    var kept by remember { mutableStateOf<Pair<Folder, List<com.yashj.bifrost.domain.Card>>?>(null) }
    val live = s.folders.firstOrNull { it.id == folderId }
    if (live != null) kept = live to s.cards.filter { it.folderId == folderId }.sortedBy { it.order }
    val (folder, cards) = kept ?: return
    val subs = remember(s) { childFolders(s, folderId) }
    val parent = folder.parentId?.let { p -> s.folders.firstOrNull { it.id == p }?.name }
    val notes = folder.kind == FolderKind.Notes
    val section = if (folder.section == Part.Playbook) "Playbook" else "Compass"
    val small = if (parent != null) "$section · $parent" else if (notes) "Compass" else "$section folder"
    val color = hex(folder.color)
    var draft by remember { mutableStateOf("") }
    // Two sides (Yash's N4a pick): Folders | Cards. A folder that holds folders opens on Folders, otherwise on Cards.
    val pager = rememberPagerState(initialPage = if (subs.isNotEmpty()) 0 else 1) { 2 }
    val scope = rememberCoroutineScope()
    // The bottom hint shows for 4.5 s after the page opens, then fades (Yash, N3 feedback 10).
    var hint by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(4500); hint = false }

    fun add() {
        if (draft.isBlank()) return
        store.act(important = true) { addCard(it, folderId, draft, Instant.now()) }
        draft = ""
        store.feel.play(Moment.On)
    }

    Box(Modifier.imePadding()) {
        PageFrame(color, small, folder.name, onBack = { nav.pop() }, right = { CardsPageButtons(store, folder) }) {
            FolderSwitch(pager.targetPage, subs.size, cards.size, { i ->
                if (i != pager.targetPage) store.feel.play(Moment.Tap)
                scope.launch { pager.animateScrollToPage(i) }
            }, Modifier.padding(bottom = 12.dp))
            // At least the rest of the screen tall, so a swipe anywhere below the switch turns the page, even when the
            // side showing is short (a folder with one sub-folder).
            val rest = (LocalConfiguration.current.screenHeightDp - 190).coerceAtLeast(200).dp
            HorizontalPager(pager, Modifier.fillMaxWidth().heightIn(min = rest).testTag("folderSides"), verticalAlignment = Alignment.Top, pageSpacing = 16.dp) { page ->
                if (page == 0) {
                    FolderGrid(subs.map { f -> @Composable { m: Modifier -> FolderTile(store, nav, s, f, FolderRoute(f.id), m) } } +
                        listOf(@Composable { m: Modifier -> NewFolder("New folder", m) { store.openSheet(FolderNew(folder.section, folder.id)) } }))
                } else Column {
                    Field(
                        draft, LIMITS.CARD, { draft = it }, store::toastOnce, if (notes) "Write a note…" else "Write a new card…", accent = color,
                        onSubmit = ::add, submitLabel = if (notes) "Add note" else "Add card", label = if (notes) "New note" else "New card",
                        // Yash's N5 pick A1: a soft ruby ring, not the folder's colour.
                        submitBrush = androidx.compose.ui.graphics.SolidColor(com.yashj.bifrost.ui.Ruby.copy(alpha = .12f)),
                        submitIconColor = com.yashj.bifrost.ui.RubyLight, submitBorder = com.yashj.bifrost.ui.Ruby.copy(alpha = .33f),
                    )
                    Column(Modifier.padding(top = 14.dp)) {
                        for (c in cards) key(c.id) {
                            BasicText(
                                mainLine(c.text),
                                Modifier.padding(bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card)
                                    .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(20.dp))
                                    .clickable { store.feel.play(Moment.Open); store.openSheet(CardEdit(c.id)) }
                                    .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 16.dp),
                                style = txt(16, align = TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    AnimatedVisibility(hint, enter = fadeIn(), exit = fadeOut(tween(600))) {
                        BasicText(
                            if (cards.isNotEmpty()) "Tap a card to edit or delete it." else "No cards yet. Write the first one above.",
                            Modifier.padding(6.dp), style = txt(13, color = Mut, align = TextAlign.Start),
                        )
                    }
                }
            }
        }
    }
}

/** The top bar's button: the pen edits an own folder. */
@Composable
private fun CardsPageButtons(store: AppStore, folder: Folder) {
    if (folder.kind == FolderKind.Cards) RoundButton(IconName.Pen, "Edit folder") { store.feel.play(Moment.Open); store.openSheet(FolderEdit(folder.id)) }
}

@Composable
internal fun RoundButton(icon: IconName, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF1D1E25)).semantics { contentDescription = label }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon) }
}

/** Overview's built-in Notes folder. */
@Composable
fun NotesPage(store: AppStore, nav: Nav) {
    val id = remember { store.state.value.folders.firstOrNull { it.kind == FolderKind.Notes }?.id } ?: return
    CardsPage(store, nav, id)
}
