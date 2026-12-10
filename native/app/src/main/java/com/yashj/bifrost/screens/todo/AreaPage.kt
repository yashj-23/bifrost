package com.yashj.bifrost.screens.todo

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.DayKey
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.domain.Step
import com.yashj.bifrost.domain.StepOrigin
import com.yashj.bifrost.domain.addStep
import com.yashj.bifrost.domain.laterSteps
import com.yashj.bifrost.domain.leaveNote
import com.yashj.bifrost.domain.markDone
import com.yashj.bifrost.domain.nextStep
import com.yashj.bifrost.domain.progress
import com.yashj.bifrost.domain.todaySteps
import com.yashj.bifrost.domain.toggleStep
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Area
import com.yashj.bifrost.nav.IdentityPage
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.screens.home.nextLine
import com.yashj.bifrost.screens.identity.glowFromBelow
import com.yashj.bifrost.ui.BackButton
import com.yashj.bifrost.ui.Bg
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.Field
import com.yashj.bifrost.ui.HoldButton
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.LocalBursts
import com.yashj.bifrost.ui.LocalPhotos
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.Photo
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt
import kotlinx.coroutines.delay

const val DONE_TOAST = "Done. One more vote for who you are becoming."
private const val PAST_YOU = "from past you"

/** Everything the area page shows (web AreaView). */
private class AreaView(s: AppState, id: Id, today: DayKey) {
    val area = s.areas.firstOrNull { it.id == id }
    val next = nextStep(s, id, today)
    val today = todaySteps(s, id, today)
    val later = laterSteps(s, id, today)
    val progress = progress(s, id, today)
    val identity = s.identities.firstOrNull { it.areaId == id && !it.archived }
}

private fun tagOf(x: Step) = if (x.origin == StepOrigin.LeftNote) PAST_YOU else null

/**
 * An area, level 3 (web AreaPage.tsx), top to bottom: the hero (Today's bars, the name, the linked identity), NEXT
 * with hold to mark done, Today (max 3 open), Later (folded), leave a next step for tomorrow, add a step.
 */
@Composable
fun AreaPage(store: AppStore, nav: Nav, id: Id) {
    val s by store.state.collectShown()
    val today by store.today.collectShown()
    val v = remember(s, today) { AreaView(s, id, today) }
    val area = v.area ?: return
    val color = hex(area.color)
    val bursts = LocalBursts.current
    var nextAt by remember { mutableStateOf(Offset.Zero) }
    var laterOpen by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    val addFocus = remember { FocusRequester() }

    // An area empty when it opened (a new one): put the cursor in the add box once the zoom has landed. Emptying it
    // later (deleting the last step) must not pop the keyboard up.
    val emptyAtOpen = remember { v.today.isEmpty() && v.later.isEmpty() }
    LaunchedEffect(Unit) {
        if (!emptyAtOpen) return@LaunchedEffect
        while (nav.busy || nav.stack.lastOrNull() != Area(id)) delay(50)
        runCatching { addFocus.requestFocus() }
    }

    fun done() {
        // Read NEXT now, not from the frame the hold began in: a skipped recomposition would hand an old one back.
        val day = store.today.value
        val next = nextStep(store.state.value, id, day) ?: return
        store.act(important = true) { markDone(it, next.id, day) }
        bursts.fire(nextAt, color)
        store.feel.play(Moment.Done)
        store.toast(DONE_TOAST)
    }

    fun toggle(x: Step) {
        store.act { toggleStep(it, x.id, today) }
        store.feel.play(if (x.doneOn == null) Moment.On else Moment.Off)
    }

    fun saveNote() {
        if (note.isBlank()) return
        store.act { leaveNote(it, id, note, today) }
        note = ""
        store.feel.play(Moment.On)
        store.toast("Saved for tomorrow")
    }

    fun add() {
        if (draft.isBlank()) return
        store.act { addStep(it, id, draft, today, top = false) }
        draft = ""
        store.feel.play(Moment.On)
    }

    fun menu(x: Step) { store.feel.play(Moment.Open); store.openSheet(StepMenu(x.id)) }

    Column(Modifier.fillMaxSize().background(Bg).imePadding().verticalScroll(rememberScrollState())) {
        // The hero: the area's colour glows down from the top.
        Column(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(color.copy(alpha = .85f), color.copy(alpha = .25f), Color.Transparent)))
                .statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BackButton { nav.pop() }
                Row(
                    Modifier.weight(1f).widthIn(max = 140.dp).semantics { contentDescription = "${v.progress.done} of ${v.progress.total} done today" },
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    for (x in v.today) Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (x.doneOn == today) Color.White else Color(0x24FFFFFF)))
                }
                Spacer(Modifier.weight(1f))
                AreaRight(store, id)
            }
            BasicText(area.name, Modifier.padding(top = 36.dp), style = txt(38, FontWeight.Bold, align = TextAlign.Start).merge(TextStyle(letterSpacing = (-.035).em, lineHeight = 1.em)))
            val who = v.identity
            if (who != null) {
                Row(
                    Modifier.padding(top = 14.dp).clip(RoundedCornerShape(20.dp)).clickable(onClickLabel = "Open identity") { store.feel.play(Moment.Tap); nav.replace(IdentityPage(who.id)) },
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Photo(who.photoId, hex(who.color), LocalPhotos.current, Modifier.size(34.dp).clip(CircleShape))
                    BasicText(who.iam.ifBlank { who.name }, style = txt(14, color = Color(0xCCFFFFFF), align = TextAlign.Start))
                }
            }
        }

        Column(Modifier.padding(horizontal = 16.dp)) {
            // NEXT: the one thing to do now. The glow comes up from below in the area's colour.
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Card).glowFromBelow(color.copy(alpha = .6f))
                    .onGloballyPositioned { nextAt = it.boundsInRoot().center }
                    .then(if (v.next != null) Modifier.heightIn(min = 236.dp) else Modifier)
                    .padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 22.dp),
            ) {
                BasicText("Next", style = txt(12.5f, FontWeight.SemiBold, Mut, TextAlign.Start))
                Crossfade(v.next?.id, animationSpec = tween(350), label = "next") { _ ->
                    BasicText(
                        nextLine(v.next, v.progress.total),
                        Modifier.padding(top = 10.dp, bottom = if (v.next != null) 22.dp else 4.dp),
                        style = txt(33, FontWeight.Bold, align = TextAlign.Start).merge(TextStyle(letterSpacing = (-.03).em, lineHeight = 1.1.em)),
                    )
                }
                if (v.next != null) {
                    Spacer(Modifier.weight(1f, fill = false))
                    HoldButton("Hold to mark done", ::done, Modifier.fillMaxWidth().height(62.dp), accent = color, onStart = { store.feel.hold() })
                }
            }

            if (v.today.isNotEmpty()) Slab("Today · max 3")
            for (x in v.today) androidx.compose.runtime.key(x.id) { StepRow(x.text, x.doneOn == today, color, { toggle(x) }, { menu(x) }, tagOf(x)) }

            if (v.later.isNotEmpty()) {
                Row(
                    Modifier.padding(top = 4.dp, bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0x08FFFFFF))
                        .clickable { laterOpen = !laterOpen; store.feel.play(Moment.Tap) }.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText("Later · ${v.later.size} more", Modifier.weight(1f), style = txt(14.5f, color = Mut, align = TextAlign.Start))
                    Icon(if (laterOpen) IconName.Back else IconName.Arrow, Mut, 18.dp)
                }
                if (laterOpen) for (x in v.later) androidx.compose.runtime.key(x.id) { StepRow(x.text, false, color, { toggle(x) }, { menu(x) }, tagOf(x)) }
            }

            Slab("Leave a next step for future you")
            Field(note, LIMITS.LINE, { note = it }, store::toastOnce, "e.g. Tomorrow: redo question 4", accent = color, onSubmit = ::saveNote, submitLabel = "Save", submitIcon = IconName.Arrow, label = "Next step for later")
            Slab("Add a step")
            Field(draft, LIMITS.LINE, { draft = it }, store::toastOnce, "Add a step", accent = color, onSubmit = ::add, submitLabel = "Add step", label = "New step", focus = addFocus)
            Spacer(Modifier.height(30.dp))
        }
    }
}

/** The hero's pen: Edit area. */
@Composable
private fun AreaRight(store: AppStore, id: Id) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color(0x33000000)).semantics { contentDescription = "Edit area" }
            .clickable { store.feel.play(Moment.Open); store.openSheet(AreaEdit(id)) },
        contentAlignment = Alignment.Center,
    ) { Icon(IconName.Pen) }
}

@Composable
private fun Slab(text: String) = BasicText(text, Modifier.padding(top = 22.dp, bottom = 10.dp), style = txt(12.5f, FontWeight.SemiBold, Mut, TextAlign.Start))
