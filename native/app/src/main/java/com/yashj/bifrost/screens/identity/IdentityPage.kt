package com.yashj.bifrost.screens.identity

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import com.yashj.bifrost.nav.collectShown
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import kotlinx.coroutines.launch
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.allIdentityDays
import com.yashj.bifrost.domain.identityDays
import com.yashj.bifrost.domain.identitiesByArea
import com.yashj.bifrost.domain.streakStats
import com.yashj.bifrost.domain.ticksOf
import com.yashj.bifrost.domain.tileLines
import com.yashj.bifrost.domain.toggleTick
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.nav.Nav
import com.yashj.bifrost.screens.PageFrame
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.Chip
import com.yashj.bifrost.ui.FlowerCalendar
import com.yashj.bifrost.ui.LocalBursts
import com.yashj.bifrost.ui.LocalPhotos
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.PhotoRing
import com.yashj.bifrost.ui.TickTile
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt

val TICK_NAMES = listOf("Thought", "Choice", "Behavior", "Feeling")
const val FULL_FLOWER = "All 4 ticks. Today is a full flower."
private val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

/**
 * An identity, level 3 (web IdentityPage.tsx, APP-GUIDE §6b), top to bottom: the header, chips for the other
 * identities of the area (a tap swaps the page with a crossfade, same depth), the photo ring with today's 4 ticks,
 * the "I am" sentence, the month of flowers with Day N, tonight's 4 hold tiles, and the way into the lists (Edit).
 */
@Composable
fun IdentityScreen(store: AppStore, nav: Nav, id: Id) {
    var shown by rememberSaveable { mutableStateOf(id) }
    Crossfade(shown, animationSpec = tween(250), label = "identity") { cur -> IdentityBody(store, nav, cur) { shown = it } }
}

@Composable
private fun IdentityBody(store: AppStore, nav: Nav, id: Id, onSwitch: (Id) -> Unit) {
    val s by store.state.collectShown()
    val today by store.today.collectShown()
    val i = s.identities.firstOrNull { it.id == id } ?: return
    val zone = store.zone()
    val area = s.areas.firstOrNull { it.id == i.areaId && !it.archived }
    // An identity without a live area sits in "Other" with every other such identity: those are its siblings.
    val siblings = if (area != null) s.identities.filter { it.areaId == area.id && !it.archived }.sortedBy { it.order }
    else identitiesByArea(s).firstOrNull { it.area == null }?.identities.orEmpty()
    val ticks = ticksOf(s, id, today)
    val stats = remember(s, today) { streakStats(allIdentityDays(s, id, today, zone), s.settings.streakMinTicks, today) }
    val days = remember(s, today) { identityDays(s, id, today, zone) }
    val lines = tileLines(i)
    val color = hex(i.color)
    val bursts = LocalBursts.current
    var todayAt by remember { mutableStateOf<Offset?>(null) }
    // N8: the note, opened by holding the ring 4 s (or TalkBack's "Open note").
    val hold = remember(id) { RingHoldState() }
    var noteOpen by remember(id) { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var stopBeat by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun endBeat() { stopBeat?.invoke(); stopBeat = null }
    // The note's opening, 0 → 1: ~1.5 s blooming in, ~0.9 s back out; a quick fade with reduced motion (N8).
    val morph = remember(id) { androidx.compose.animation.core.Animatable(0f) }
    var closing by remember(id) { mutableStateOf(false) }
    fun openNote() {
        // From a full hold the note's glow is already .55 grown (as in the prototype); TalkBack starts from 0.
        val from = if (hold.progress >= .99f) .55f else 0f
        if (noteOpen && !closing) return // already open: a second open would restart its bloom and sound
        endBeat(); store.feel.play(Moment.NoteOpen); noteOpen = true; closing = false
        scope.launch {
            morph.snapTo(from)
            morph.animateTo(1f, tween(if (nav.reduced) 200 else NOTE_OPEN_MS, easing = androidx.compose.animation.core.LinearEasing))
        }
    }
    fun closeNote() {
        if (closing || !noteOpen) return // a second tap (or Back) while it closes: one close, one sound
        store.feel.play(Moment.Close); closing = true
        scope.launch { morph.animateTo(0f, tween(if (nav.reduced) 200 else NOTE_CLOSE_MS)); noteOpen = false; closing = false }
    }
    // Where the ring sits on the screen, for the eclipse.
    var ringAt by remember { mutableStateOf(Offset.Zero) }

    fun tick(k: Int) {
        val on = !ticks[k]
        store.act(important = true) { st -> toggleTick(st, id, k, today) }
        if (!on) { store.feel.play(Moment.Off); return }
        todayAt?.let { bursts.fire(it, color) }
        if (ticks.count { it } == 3) { store.feel.play(Moment.Done); store.toast(FULL_FLOWER) } else store.feel.play(Moment.On)
    }

    // Read only while drawing, so the page itself is not rebuilt every frame (N8 phone check).
    val t = { if (noteOpen) (if (closing) morph.value else 1f) else hold.progress }
    val m = { if (noteOpen) morph.value else .55f * ((t() - .8f) / .2f).coerceIn(0f, 1f) }
    val shown by remember(id) { androidx.compose.runtime.derivedStateOf { noteOpen || hold.progress > 0f } }
    Box(Modifier.fillMaxSize()) {
    PageFrame(color, "${area?.name ?: "Other"} · identity", i.name, onBack = { nav.pop() }) {
        if (siblings.size >= 2) {
            FlowRow(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (o in siblings) Chip(o.name.substringBefore(' '), o.id == id, { if (o.id != id) onSwitch(o.id) }, color = hex(o.color))
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // The photo buttons show for 4 s when the page opens, then fade (Yash, N5 feedback 5); TalkBack keeps both
            // as actions on the ring.
            var buttons by remember(id) { mutableStateOf(true) }
            LaunchedEffect(id) { kotlinx.coroutines.delay(PHOTO_BUTTONS_MS); buttons = false }
            val photos = LocalPhotos.current
            val context = LocalContext.current
            val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null && photos != null) pickPhoto(store, photos, id) { context.contentResolver.openInputStream(uri) }
            }
            val pickNow = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            val hasPhoto = i.photoId != null
            // One merged, spoken node, so TalkBack can land on it and offer both actions after the buttons hide.
            Box(Modifier.size(210.dp).semantics(mergeDescendants = true) {
                contentDescription = "${i.name} photo"
                customActions = listOfNotNull(
                    CustomAccessibilityAction("Add your photo") { pickNow(); true },
                    if (hasPhoto) CustomAccessibilityAction("Remove photo") { removePhoto(store, id); true } else null,
                    CustomAccessibilityAction("Open note") { openNote(); true },
                )
            }.onGloballyPositioned { ringAt = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) }.ringHold(
                hold, enabled = !buttons && !noteOpen, scope = scope,
                onStart = { stopBeat = store.feel.noteHold() }, onCancel = ::endBeat, onOpen = ::openNote,
            )) {
                PhotoRing(ticks, color, i.photoId, photos, Modifier.size(210.dp), width = 9f, inset = 26.dp)
                androidx.compose.animation.AnimatedVisibility(
                    buttons, Modifier.matchParentSize(),
                    enter = androidx.compose.animation.fadeIn(tween(200)), exit = androidx.compose.animation.fadeOut(tween(300)),
                ) {
                    Box(Modifier.fillMaxSize()) { PhotoButtons(store, id, hasPhoto, pickNow) }
                }
                val at = listOf(Alignment.TopEnd to Offset(14f, 4f), Alignment.BottomEnd to Offset(14f, -4f), Alignment.BottomStart to Offset(-18f, -4f), Alignment.TopStart to Offset(-14f, 4f))
                for ((k, n) in TICK_NAMES.withIndex()) {
                    val (al, o) = at[k]
                    BasicText(n, Modifier.align(al).offset(o.x.dp, o.y.dp), style = txt(12, FontWeight.SemiBold, if (ticks[k]) color else Mut))
                }
            }
            if (i.iam.isNotBlank()) BasicText(i.iam, Modifier.padding(top = 12.dp).widthIn(max = 300.dp), style = txt(16, color = Color(0xD0FFFFFF)))
        }
        // The month (web .month.glow): the colour glows up from below the card.
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Card)
                .glowFromBelow(color.copy(alpha = .7f))
                .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom) {
                BasicText(MONTHS[today.substring(5, 7).toInt() - 1], Modifier.weight(1f), style = txt(15, FontWeight.Bold, align = TextAlign.Start))
                BasicText("Day ${stats.current} · best ${stats.best}", style = txt(13, color = Mut))
            }
            FlowerCalendar(days, color, today, onToday = { todayAt = it })
        }
        // The hint shows when the page opens, then fades (Yash, N8 item 1); its space stays so nothing below moves.
        var hint by remember(id) { mutableStateOf(true) }
        LaunchedEffect(id) { kotlinx.coroutines.delay(HINT_MS); hint = false }
        val hintAlpha by androidx.compose.animation.core.animateFloatAsState(if (hint) 1f else 0f, tween(600), label = "hint")
        BasicText(
            "Tonight's check-in · hold to tick · double-tap to read all",
            Modifier.padding(start = 6.dp, top = 8.dp).testTag("identityHint").semantics { hintShown = hint }
                .graphicsLayer { alpha = hintAlpha },
            style = txt(12.5f, FontWeight.SemiBold, Mut, TextAlign.Start),
        )
        for (row in 0..1) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (k in row * 2..row * 2 + 1) {
                    TickTile(
                        TICK_NAMES[k], lines[k], (LISTS[k].second(i).count { it.isNotBlank() } - 1).coerceAtLeast(0), ticks[k], color,
                        hold = store.feel::hold, onHold = { tick(k) },
                        onDoubleTap = { store.feel.play(Moment.Open); store.openSheet(IdentityRead(id, k)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        // The way into the lists (web .cue).
        Row(
            Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(22.dp)).background(Color(0x08FFFFFF))
                .clickable { store.openSheet(IdentityEdit(id)) }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                BasicText("Thoughts, choices, behaviors", style = txt(14.5f, FontWeight.SemiBold, align = TextAlign.Start))
                BasicText("Read or edit everything for this identity", style = txt(12.5f, color = Mut, align = TextAlign.Start))
            }
            BasicText("Edit", Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0x12FFFFFF)).padding(horizontal = 12.dp, vertical = 8.dp), style = txt(13, FontWeight.SemiBold))
        }
    }
    // The eclipse (Yash's F1): T follows the hold, stays full while the note is open and eases out as it closes; M is
    // the note's glow, already growing over the last fifth of the hold. All of it is drawn in the app's top layer,
    // over the page, so the page itself is never painted again while it plays (see TopLayer).
    val top = com.yashj.bifrost.ui.LocalTopLayer.current
    val layer: @Composable () -> Unit = {
        // The hold's progress: one thin white light round the ring, so the 4 s can be read (N8).
        Box(Modifier.fillMaxSize().testTag("holdArc").drawBehind {
            val p = hold.progress
            if (p > 0f && !noteOpen) {
                val r = 210.dp.toPx() * .45f
                val c = ringAt
                drawArc(
                    Color.White.copy(alpha = .85f), -90f, 360f * p, false,
                    topLeft = Offset(c.x - r, c.y - r), size = androidx.compose.ui.geometry.Size(2 * r, 2 * r),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            }
        })
        if (nav.reduced || android.os.Build.VERSION.SDK_INT < 33) {
            // No shader: the plain dimming alone (the shader draws its own).
            Box(Modifier.fillMaxSize().testTag("eclipseDim").drawBehind { drawRect(Color.Black.copy(alpha = com.yashj.bifrost.ui.eclipse.EclipseTiming.dim(t(), m()))) })
        } else {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                // The note card's box in dp (NoteOverlay: 92 dp from the top, 12 dp margins, 72 % of the rest).
                val w = maxWidth.value; val hgt = .72f * (maxHeight.value - 116f)
                val box = remember(w, hgt) { floatArrayOf(w / 2f, 92f + hgt / 2f, w / 2f - 12f, hgt / 2f) }
                com.yashj.bifrost.ui.eclipse.EclipseLayer(t, m, { ringAt }, PHOTO_RADIUS_DP, color, box)
            }
        }
        if (noteOpen) NoteOverlay(store, i, { morph.value }, androidx.compose.ui.graphics.TransformOrigin(.72f, .1f), dim = 0f, onClose = ::closeNote)
    }
    if (shown) {
        val token = remember { Any() } // this page's own key: two pages of one identity must not share it
        SideEffect { top.show(token, layer) }
        DisposableEffect(top) { onDispose { top.clear(token) } }
    }
    }
}

/** Web .glow: radial-gradient(115% 85% at 50% 125%, colour, transparent 62%), drawn behind the content. */
fun Modifier.glowFromBelow(c: Color): Modifier = this.drawBehind {
    val center = Offset(size.width / 2, size.height * 1.25f)
    val rx = size.width * 1.15f
    scale(1f, size.height * .85f / rx, center) {
        drawCircle(Brush.radialGradient(0f to c, .62f to Color.Transparent, center = center, radius = rx), rx, center)
    }
}

/** The photo's radius inside the 210 dp ring (26 dp inset). */
private const val PHOTO_RADIUS_DP = 79f

/** The note's opening and closing (N8, ~1.5 s in, ~0.9 s out). */
private const val NOTE_OPEN_MS = 1500
private const val NOTE_CLOSE_MS = 900

/** How long the hint line under the month shows before it fades (N8). */
private const val HINT_MS = 3500L

/** Whether the identity hint line is showing (tests). */
val HintShown = androidx.compose.ui.semantics.SemanticsPropertyKey<Boolean>("HintShown")
private var androidx.compose.ui.semantics.SemanticsPropertyReceiver.hintShown by HintShown

/** How long the photo buttons show when an identity page opens. */
private const val PHOTO_BUTTONS_MS = 4000L

/** The camera (pick a photo) and, with a photo, the remove button, on the ring (web .pr label / .rm). */
@Composable
private fun BoxScope.PhotoButtons(store: AppStore, id: Id, hasPhoto: Boolean, pick: () -> Unit) {
    Glass(Modifier.align(Alignment.BottomEnd).offset((-30).dp, (-30).dp).size(44.dp), "Add your photo") { pick() }
    if (hasPhoto) Glass(Modifier.align(Alignment.BottomStart).offset(30.dp, (-30).dp).size(36.dp), "Remove photo", IconName.X, 16.dp) { removePhoto(store, id) }
}

/** A round frosted button (web .glass). */
@Composable
private fun Glass(modifier: Modifier, label: String, icon: IconName = IconName.Cam, size: androidx.compose.ui.unit.Dp = 20.dp, onClick: () -> Unit) {
    Box(
        modifier.clip(CircleShape).background(Color(0x59202028)).border(1.dp, Color(0x2EFFFFFF), CircleShape)
            .semantics { contentDescription = label }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, size = size) }
}
