package com.yashj.bifrost.screens.recovery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.data.SnapReason
import com.yashj.bifrost.data.SnapshotMeta
import com.yashj.bifrost.ui.Bg
import com.yashj.bifrost.ui.Card
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.ProvideFontCap
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.txt
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val REASONS = mapOf(
    SnapReason.Daily to "Daily copy",
    SnapReason.PreMigration to "Before an update",
    SnapReason.PreImport to "Before a restore",
    SnapReason.RawFailure to "The copy that couldn't be read",
)

private val WHEN = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

/** "7 Dec 2026, 08:05" in local time (web Recovery when()). */
fun whenText(iso: String, zone: ZoneId): String = WHEN.format(Instant.parse(iso).atZone(zone))

private val Err = Color(0xFFF87171)

/** The page frame both screens share: "Bifrost" small, a big heading, then the content, scrolling. */
@Composable
internal fun Frame(heading: String, content: @Composable () -> Unit) = ProvideFontCap {
    Column(
        Modifier.fillMaxSize().background(Bg).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BasicText("Bifrost", Modifier.padding(top = 24.dp), style = txt(13, color = Mut, align = TextAlign.Start))
        BasicText(heading, Modifier.semantics { heading() }, style = txt(26, FontWeight.Bold, align = TextAlign.Start))
        content()
    }
}

/**
 * The recovery screen (web Recovery.tsx; TECH-DESIGN §4.2): the document can't be read or repaired. Every snapshot
 * is listed with its date; using one, or starting fresh, needs a second tap. Export raw data is always offered.
 * Nothing is wiped automatically: the broken document is already pinned.
 */
@Composable
fun RecoveryScreen(
    snaps: List<SnapshotMeta>,
    zone: ZoneId,
    onAdopt: suspend (String) -> Unit,
    onFresh: suspend () -> Unit,
    onExportRaw: () -> Unit,
) {
    var asking by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun run(failed: String, block: suspend () -> Unit) {
        if (busy) return
        busy = true; error = null
        scope.launch {
            runCatching { block() }.onFailure { error = failed; asking = null }
            busy = false
        }
    }
    Frame("Your data couldn't be read.") {
        BasicText("Nothing has been deleted. Pick a copy to go back to, export the raw data, or start fresh.", style = txt(15, color = Mut, align = TextAlign.Start))
        if (snaps.isEmpty()) BasicText("There are no saved copies.", style = txt(15, color = Mut, align = TextAlign.Start))
        for (s in snaps) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText(REASONS.getValue(s.reason), style = txt(15, FontWeight.SemiBold, align = TextAlign.Start))
                BasicText(whenText(s.at, zone), style = txt(13, color = Mut, align = TextAlign.Start))
                if (asking == s.id) {
                    BasicText("Replace with this copy?", Modifier.padding(top = 6.dp), style = txt(14, align = TextAlign.Start))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton("Cancel", { asking = null }, Modifier.weight(1f))
                        SolidButton("Yes, use it", { run("This copy couldn't be read either. Try another one.") { onAdopt(s.id) } }, Modifier.weight(1f))
                    }
                } else GhostButton("Use this copy", { asking = s.id }, Modifier.fillMaxWidth().padding(top = 6.dp))
            }
        }
        error?.let { BasicText(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = txt(14, color = Err, align = TextAlign.Start)) }
        GhostButton("Export raw data", onExportRaw, Modifier.fillMaxWidth())
        if (asking == FRESH) {
            BasicText("Start with the example data? The unreadable copy stays saved.", style = txt(14, align = TextAlign.Start))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Cancel", { asking = null }, Modifier.weight(1f))
                SolidButton("Yes, start fresh", { run("The app couldn't start fresh. Try again.") { onFresh() } }, Modifier.weight(1f))
            }
        } else GhostButton("Start fresh", { asking = FRESH }, Modifier.fillMaxWidth())
    }
}

private const val FRESH = "\u0000fresh"

/** The newer-version screen (web Newer.tsx): read-only, so the newer data stays exactly as it is. */
@Composable
fun NewerScreen(version: Int, onExport: () -> Unit) {
    Frame("This data is from a newer version. Install the latest app.") {
        BasicText("Your data is safe and has not been changed.", style = txt(15, color = Mut, align = TextAlign.Start))
        SolidButton("Export backup", onExport, Modifier.fillMaxWidth())
    }
}
