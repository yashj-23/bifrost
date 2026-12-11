package com.yashj.bifrost.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.domain.ArchivedKind
import com.yashj.bifrost.domain.archivedItems
import com.yashj.bifrost.domain.lastBackupLabel
import com.yashj.bifrost.domain.restoreArchived
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.ui.Card2
import com.yashj.bifrost.ui.Label
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.Sky
import com.yashj.bifrost.ui.Toggle
import com.yashj.bifrost.ui.txt

/** The Settings sheet, opened by holding quick capture (web Settings.tsx; DESIGN §1.8). */
data object Settings : Sheet

@Composable
fun SettingsSheet(store: AppStore) {
    val s by store.state.collectShown()
    val today by store.today.collectShown()
    val set = s.settings
    var restore by remember { mutableStateOf<com.yashj.bifrost.data.ReadResult.Ok?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = if (restore != null) "Replace everything?" else "Settings") {
        val ok = restore
        if (ok != null) RestorePreview(store, ok) { restore = null } else Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Toggle("Sound", set.sound, { on -> store.act { it.copy(settings = it.settings.copy(sound = on)) } })
            if (set.sound) Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText("Volume", Modifier.padding(end = 14.dp), style = txt(13.5f, color = Mut))
                Box(Modifier.weight(1f)) { Volume(set.volume.toFloat()) { v -> store.act { it.copy(settings = it.settings.copy(volume = v.toDouble())) } } }
            }
            Toggle("Vibration", set.vibration, { on -> store.act { it.copy(settings = it.settings.copy(vibration = on)) } })

            Label("Reminders", Modifier.padding(top = 18.dp))
            RemindersGroup(store)

            Label("Streak rule", Modifier.padding(top = 18.dp))
            StreakRule(store)

            Label("Archived", Modifier.padding(top = 18.dp))
            Archived(store)

            Label("Backup", Modifier.padding(top = 18.dp))
            Toggle("Daily backup", set.autoBackup, { on -> store.act { it.copy(settings = it.settings.copy(autoBackup = on)) } })
            BasicText(
                "Last backup: ${lastBackupLabel(set.lastBackupAt, today, set.dayStartHour, store.zone())}",
                style = txt(13.5f, color = Mut, align = TextAlign.Start),
            )
            BackupButtons(store, error, { error = it }) { restore = it }

            val context = LocalContext.current
            val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "" }
            BasicText("Version $version", Modifier.fillMaxWidth().padding(top = 22.dp), style = txt(12, color = Mut))
        }
    }
}

/** A thin volume bar: drag or tap along it. Plays a tap at the new volume when let go, so you hear it. */
@Composable
private fun Volume(value: Float, onChange: (Float) -> Unit) {
    var v by remember(value) { mutableStateOf(value) }
    BoxWithConstraints(
        Modifier.fillMaxWidth().heightIn(min = 44.dp)
            .semantics {
                contentDescription = "Volume"
                progressBarRangeInfo = ProgressBarRangeInfo(v, 0f..1f, 9)
                setProgress { t -> onChange(t.coerceIn(0f, 1f)); true }
            }
            .pointerInput(Unit) { detectTapGestures { o -> onChange((o.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(onDragEnd = { onChange(v) }) { c, _ -> v = (c.position.x / size.width).coerceIn(0f, 1f) }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Card2)) {
            Box(Modifier.fillMaxWidth(v).fillMaxHeight().background(Sky))
        }
    }
}

/** Archived areas, identities and routines, each with Restore (Yash, N3 feedback 5). */
@Composable
private fun Archived(store: AppStore) {
    val s by store.state.collectShown()
    val items = remember(s) { archivedItems(s) }
    if (items.isEmpty()) {
        BasicText("Nothing archived.", style = txt(13.5f, color = Mut, align = TextAlign.Start))
        return
    }
    for (it in items) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(it.name, style = txt(15, FontWeight.SemiBold, align = TextAlign.Start), maxLines = 1)
                BasicText(
                    when (it.kind) { ArchivedKind.Area -> "Area"; ArchivedKind.Identity -> "Identity"; ArchivedKind.Routine -> "Routine" },
                    style = txt(12, color = Mut, align = TextAlign.Start),
                )
            }
            BasicText(
                "Restore",
                Modifier.clip(RoundedCornerShape(14.dp)).background(Card2)
                    .semantics { contentDescription = "Restore ${it.name}"; role = Role.Button }
                    .clickable {
                        store.act(important = true) { st -> restoreArchived(st, it.kind, it.id) }
                        store.feel.play(Moment.On)
                        store.toast("${it.name} is back")
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                style = txt(13, FontWeight.SemiBold),
            )
        }
    }
}
