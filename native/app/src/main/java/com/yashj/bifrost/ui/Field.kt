package com.yashj.bifrost.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.domain.graphemeCount

/**
 * The prototype's .field input row (web Field.tsx). Limits count characters as the user sees them: a counter shows
 * in the last 20, and typed or pasted text over the limit is cut, with the toast "Cut to {max} characters".
 * `onCutToast` should show it only if it is not already showing (AppStore.toastOnce).
 */
@Composable
fun Field(
    value: String,
    max: Int,
    onChange: (String) -> Unit,
    onCutToast: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    accent: Color = Sky,
    onSubmit: (() -> Unit)? = null,
    submitLabel: String = "Add",
    submitIcon: IconName = IconName.Plus,
    /** More than 1: a text area that wraps (web textarea rows). */
    lines: Int = 1,
    /** What TalkBack (and tests) call the field; the placeholder by default (web aria-label). */
    label: String = placeholder,
    /** Lets the owner put the cursor here (an empty area focuses its add box). */
    focus: androidx.compose.ui.focus.FocusRequester? = null,
    /** Smaller and quieter (the brain dump, Yash's N4a pick): 48 dp tall, 15 sp text, a 36 dp button. */
    compact: Boolean = false,
    /** Told when the field gains or loses focus. */
    onFocusChange: ((Boolean) -> Unit)? = null,
    /** Paints the add button instead of `accent`. */
    submitBrush: androidx.compose.ui.graphics.Brush? = null,
    /** The add button's sign colour, and an optional thin ring around the button. */
    submitIconColor: Color = Color.White,
    submitBorder: Color? = null,
) {
    var tfv by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    // The owner changed the text (cleared after a submit): follow it, caret at the end.
    if (tfv.text != value) tfv = TextFieldValue(value, TextRange(value.length))

    Row(
        // Corners are concentric: the box's radius is the button's radius plus the padding around it.
        modifier.fillMaxWidth().clip(RoundedCornerShape(if (compact) 22.dp else 26.dp)).background(Card2)
            .padding(start = if (compact) 16.dp else 18.dp, top = if (compact) 4.dp else 6.dp, end = if (compact) 4.dp else 6.dp, bottom = if (compact) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val textSize = if (compact) 15 else 16
        Box(Modifier.weight(1f).heightIn(min = if (compact) 40.dp else 44.dp), contentAlignment = Alignment.CenterStart) {
            if (tfv.text.isEmpty()) BasicText(placeholder, style = txt(textSize, color = Mut, align = TextAlign.Start))
            BasicTextField(
                tfv,
                onValueChange = { next ->
                    val r = cutInserted(tfv.text, next.text, next.selection.end, max)
                    tfv = if (r.cut) TextFieldValue(r.text, TextRange(r.caret)) else next
                    if (r.cut) onCutToast("Cut to $max characters")
                    if (r.text != value) onChange(r.text)
                },
                modifier = Modifier.fillMaxWidth().then(if (focus != null) Modifier.focusRequester(focus) else Modifier).testTag("field").semantics { contentDescription = label }
                    .then(if (onFocusChange != null) Modifier.onFocusChanged { onFocusChange(it.isFocused) } else Modifier),
                textStyle = txt(textSize, align = TextAlign.Start),
                cursorBrush = SolidColor(accent),
                singleLine = lines == 1,
                minLines = lines,
                keyboardOptions = KeyboardOptions(imeAction = if (onSubmit != null) ImeAction.Done else ImeAction.Default),
                keyboardActions = KeyboardActions(onDone = { onSubmit?.invoke() }),
            )
        }
        if (showCounter(value, max)) {
            BasicText("${graphemeCount(value)}/$max", Modifier.padding(horizontal = 8.dp), style = txt(12, FontWeight.SemiBold, Mut))
        }
        if (onSubmit != null) {
            val press = remember { MutableInteractionSource() }
            val pressed by press.collectIsPressedAsState()
            val scale by animateFloatAsState(if (pressed) .92f else 1f, tween(120), label = "press")
            Box(
                Modifier.size(if (compact) 36.dp else 44.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape)
                    .then(if (submitBrush != null) Modifier.background(submitBrush) else Modifier.background(accent))
                    .then(if (submitBorder != null) Modifier.border(1.dp, submitBorder, CircleShape) else Modifier)
                    .clickable(press, null, onClickLabel = submitLabel, onClick = onSubmit)
                    .semantics { contentDescription = submitLabel },
                contentAlignment = Alignment.Center,
            ) { Icon(submitIcon, submitIconColor, if (compact) 18.dp else 20.dp) }
        }
    }
}
