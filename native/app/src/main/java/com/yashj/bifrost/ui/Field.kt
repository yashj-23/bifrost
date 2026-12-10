package com.yashj.bifrost.ui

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
) {
    var tfv by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    // The owner changed the text (cleared after a submit): follow it, caret at the end.
    if (tfv.text != value) tfv = TextFieldValue(value, TextRange(value.length))

    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Card2).padding(start = 18.dp, top = 6.dp, end = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
            if (tfv.text.isEmpty()) BasicText(placeholder, style = txt(16, color = Mut, align = TextAlign.Start))
            BasicTextField(
                tfv,
                onValueChange = { next ->
                    val r = cutInserted(tfv.text, next.text, next.selection.end, max)
                    tfv = if (r.cut) TextFieldValue(r.text, TextRange(r.caret)) else next
                    if (r.cut) onCutToast("Cut to $max characters")
                    if (r.text != value) onChange(r.text)
                },
                modifier = Modifier.fillMaxWidth().then(if (focus != null) Modifier.focusRequester(focus) else Modifier).testTag("field").semantics { contentDescription = label },
                textStyle = txt(16, align = TextAlign.Start),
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
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(accent).clickable(onClickLabel = submitLabel, onClick = onSubmit)
                    .semantics { contentDescription = submitLabel },
                contentAlignment = Alignment.Center,
            ) { Icon(submitIcon, Color.White) }
        }
    }
}
