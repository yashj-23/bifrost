package com.yashj.bifrost.screens.recovery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.txt

/** Start-up repaired the document (TECH-DESIGN §4.2): what was fixed. */
data class Fixed(val fixes: List<String>) : Sheet

@Composable
fun FixedSheet(store: AppStore, sheet: Fixed) {
    val n = sheet.fixes.size
    com.yashj.bifrost.ui.Sheet(
        onClose = store::closeSheet, title = "We fixed $n small ${if (n == 1) "problem" else "problems"} in your data",
        sub = "Everything else is as you left it. A copy from before is kept.",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (f in sheet.fixes) BasicText("· $f", style = txt(14, color = Mut, align = TextAlign.Start))
            SolidButton("Got it", store::closeSheet, Modifier.fillMaxWidth().padding(top = 12.dp))
        }
    }
}
