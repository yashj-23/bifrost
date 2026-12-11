package com.yashj.bifrost.screens.identity

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.yashj.bifrost.domain.LIMITS
import com.yashj.bifrost.ui.cutInserted
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.Identity
import com.yashj.bifrost.domain.setNote
import com.yashj.bifrost.ui.Icon
import com.yashj.bifrost.ui.IconName
import com.yashj.bifrost.ui.LocalPhotos
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.Photo
import com.yashj.bifrost.ui.hex
import com.yashj.bifrost.ui.txt
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop

/** The card's own dark (STYLE-BIBLE N8, L2 starlit). */
private val NoteBg = Color(0xFF0D0D13)

/** Faint fixed stars on the card, as fractions of its size (the same every time). */
private val STARS = List(14) { k -> Offset(((k * 37 + 11) % 97) / 97f, ((k * 61 + 29) % 89) / 89f) }

/** The diamond-ring bead's place on the ring (upper right, −0.95 rad), where the card blooms from. */
internal const val BEAD_ANGLE = -0.95f

/**
 * An identity's note over its page (Yash, N8): the dimmed page, then the card, ~2/3 of the screen. [morph] runs
 * 0 → 1 as it opens: the card takes over from the eclipse's glow at 0.6, fading and growing in. The text saves itself
 * 500 ms after typing stops, and at once on close, when the app goes to the background, or when the page leaves.
 */
@OptIn(FlowPreview::class)
@Composable
fun NoteOverlay(store: AppStore, identity: Identity, morph: () -> Float, beadOrigin: TransformOrigin, dim: Float, onClose: () -> Unit) {
    val id = identity.id
    // The live text: a save on stop may come before the next frame recomposes.
    val textState = remember(id) { mutableStateOf(identity.note) }
    var text by textState
    // The field's own value (with the caret), so a paste past the limit is cut where it enters, like every other field.
    var tfv by remember(id) { mutableStateOf(TextFieldValue(identity.note)) }
    fun save(important: Boolean) {
        val t = textState.value
        if (store.state.value.identities.firstOrNull { it.id == id }?.note != (if (t.isBlank()) "" else t)) store.act(important) { setNote(it, id, t) }
    }
    LaunchedEffect(id) { snapshotFlow { text }.drop(1).debounce(500).collect { save(false) } }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, id) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) save(true) }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); save(true) }
    }
    fun close() { save(true); onClose() }
    BackHandler { close() }

    val color = hex(identity.color)
    // The card's own opening, from [morph]: read only in the layer, so typing and the frame loop stay apart.
    fun e(): Float { val k = ((morph() - .6f) / .4f).coerceIn(0f, 1f); return k * k * (3 - 2 * k) }
    val none = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)).testTag("noteOverlay")
            .clickable(none, null) { close() },
    ) {
        Column(Modifier.fillMaxSize().imePadding().padding(top = 92.dp, bottom = 24.dp)) {
            Column(
                Modifier.padding(horizontal = 12.dp).fillMaxWidth().fillMaxHeight(.72f)
                    .graphicsLayer {
                        val e = e()
                        alpha = e; scaleX = .96f + .04f * e; scaleY = .96f + .04f * e; transformOrigin = beadOrigin
                        // (Tried: blur → sharp as it lands. On the M13 a live blur of the card cost more than the whole eclipse;
                        // the shader's own glow already gives the soft start, so it fades and grows only.)
                    }
                    .shadow(40.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(RoundedCornerShape(30.dp)).background(NoteBg)
                    .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(30.dp))
                    .drawBehind {
                        // A thin rim light in the identity colour along the top, and a few faint still stars.
                        drawRect(Brush.verticalGradient(0f to color.copy(alpha = .22f), .18f to Color.Transparent), size = size)
                        for (s in STARS) drawCircle(Color.White.copy(alpha = .16f), 1.1.dp.toPx(), Offset(s.x * size.width, s.y * size.height))
                    }
                    .clickable(none, null) {}
                    .testTag("noteCard")
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Photo(identity.photoId, color, LocalPhotos.current, Modifier.size(34.dp).clip(CircleShape))
                    Column(Modifier.weight(1f)) {
                        BasicText(identity.name, style = txt(15, FontWeight.Bold, align = TextAlign.Start))
                        BasicText("Your note", style = txt(12, color = Mut, align = TextAlign.Start))
                    }
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(Color(0x14FFFFFF))
                            .semantics { contentDescription = "Close note" }.clickable { close() },
                        contentAlignment = Alignment.Center,
                    ) { Icon(IconName.X, size = 16.dp) }
                }
                val focus = remember { FocusRequester() }
                Box(Modifier.padding(top = 16.dp).weight(1f).fillMaxWidth()) {
                    BasicTextField(
                        tfv,
                        { next ->
                            val r = cutInserted(tfv.text, next.text, next.selection.end, LIMITS.NOTE)
                            tfv = if (r.cut) TextFieldValue(r.text, TextRange(r.caret)) else next
                            if (r.cut) store.toastOnce("Cut to ${LIMITS.NOTE} characters")
                            text = tfv.text
                        },
                        Modifier.fillMaxSize().focusRequester(focus).testTag("noteField").semantics { contentDescription = "Note" },
                        textStyle = txt(16.5f, align = TextAlign.Start).copy(lineHeight = 1.55.em),
                        cursorBrush = SolidColor(color),
                    )
                    if (text.isEmpty()) BasicText("Describe who you are as a ${identity.name}…", style = txt(16.5f, color = Mut, align = TextAlign.Start).copy(lineHeight = 1.55.em))
                }
                BasicText(if ((if (text.isBlank()) "" else text) == identity.note) "Saved" else "…", Modifier.fillMaxWidth().padding(top = 8.dp), style = txt(11.5f, color = Mut))
                // An empty note opens ready to write; a written one opens to read (tap the text to edit).
                LaunchedEffect(id) { if (identity.note.isEmpty()) focus.requestFocus() }
            }
        }
    }
}
