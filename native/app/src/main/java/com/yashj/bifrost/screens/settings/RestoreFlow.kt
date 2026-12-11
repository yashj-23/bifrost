package com.yashj.bifrost.screens.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.previewLine
import com.yashj.bifrost.app.replaceAll
import com.yashj.bifrost.app.restoreError
import com.yashj.bifrost.data.MAX_FILE
import com.yashj.bifrost.data.ReadError
import com.yashj.bifrost.data.ReadResult
import com.yashj.bifrost.data.buildBackup
import com.yashj.bifrost.data.bytesFor
import com.yashj.bifrost.data.readBackup
import com.yashj.bifrost.data.shareBackup
import com.yashj.bifrost.feel.Moment
import com.yashj.bifrost.ui.GhostButton
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.SolidButton
import com.yashj.bifrost.ui.txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

/** A file the picker handed back: its size (from the system, checked first) and a way to read it (IO threads). */
class Picked(val size: Long, val read: () -> String)

/** Opens a file picker and hands back the file, or null if cancelled. Tests put a fake one here. */
val LocalFilePicker = staticCompositionLocalOf<(((Picked?) -> Unit) -> Unit)?> { null }

private fun picked(context: Context, uri: Uri): Picked {
    val r = context.contentResolver
    val size = r.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
    } ?: -1L
    // An unknown size is read, but readBackup still turns away anything over the limit.
    return Picked(size) { r.openInputStream(uri)!!.use { it.bufferedReader().readText() } }
}

/** Reads and checks a picked file on the IO threads (TECH-DESIGN §4.6 steps 1–5). */
suspend fun checkPicked(p: Picked, now: Instant): ReadResult = withContext(Dispatchers.IO) {
    if (p.size > MAX_FILE) return@withContext ReadResult.Err(ReadError.TooBig)
    runCatching { val text = p.read(); readBackup(text, if (p.size >= 0) p.size else text.length.toLong(), now) }
        .getOrElse { ReadResult.Err(ReadError.Invalid) }
}

/**
 * Back up now (the share sheet) and Restore from backup (the system picker, any file type: some pickers grey out
 * .json). A good file goes to `onRead`; a bad one shows its error under the buttons.
 */
@Composable
fun BackupButtons(store: AppStore, error: String?, onError: (String?) -> Unit, onRead: (ReadResult.Ok) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    fun handle(p: Picked?) {
        if (p == null || busy) return
        onError(null)
        busy = true
        scope.launch {
            val r = checkPicked(p, Instant.now())
            busy = false
            when (r) {
                is ReadResult.Ok -> onRead(r)
                is ReadResult.Err -> { onError(restoreError(r.code)); store.feel.play(Moment.Off) }
            }
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { handle(runCatching { withContext(Dispatchers.IO) { picked(context, uri) } }.getOrNull()) }
    }
    val fake = LocalFilePicker.current
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GhostButton("Back up now", {
            store.feel.play(Moment.Tap)
            backUpNow(context, store)
        }, Modifier.fillMaxWidth())
        GhostButton("Restore from backup", {
            store.feel.play(Moment.Tap)
            if (fake != null) fake(::handle) else launcher.launch(arrayOf("*/*"))
        }, Modifier.fillMaxWidth())
    }
    if (busy) BasicText("Reading the backup…", Modifier.padding(top = 8.dp), style = txt(13.5f, color = Mut, align = TextAlign.Start))
    if (error != null) BasicText(
        error, Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        style = txt(13.5f, color = androidx.compose.ui.graphics.Color(0xFFF87171), align = TextAlign.Start),
    )
}

/** Builds a backup of the data now (photos included) on the IO threads and opens the share sheet. */
fun backUpNow(context: Context, store: AppStore) {
    val s = store.state.value
    val today = store.today.value
    store.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                val photos = store.daily?.photos?.bytesFor(s) ?: emptyMap()
                val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
                shareBackup(context, buildBackup(s, photos, Instant.now(), version), today)
            }
        }.onFailure { store.toast("Couldn't make the backup") }
    }
}

/** "Replace everything?": what the backup holds, what was fixed while reading it, then Cancel or Replace. */
@Composable
fun RestorePreview(store: AppStore, ok: ReadResult.Ok, onCancel: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(previewLine(ok.preview, store.today.value), style = txt(15, FontWeight.SemiBold, align = TextAlign.Start))
        BasicText(
            "Your data now is replaced by this backup. A copy of your current data is kept on this phone.",
            style = txt(13.5f, color = Mut, align = TextAlign.Start),
        )
        if (ok.fixes.isNotEmpty()) {
            BasicText("Fixed while reading", Modifier.padding(top = 6.dp), style = txt(13, FontWeight.SemiBold, align = TextAlign.Start))
            for (f in ok.fixes) BasicText("· $f", style = txt(13, color = Mut, align = TextAlign.Start))
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", onCancel, Modifier.weight(1f))
            SolidButton("Replace", {
                store.launch {
                    runCatching { replaceAll(store, ok, Instant.now()) }
                        .onSuccess { store.feel.play(Moment.Done); store.closeSheet(); store.toast("Restored") }
                        .onFailure { store.toast("Couldn't restore. Nothing was changed.") }
                }
            }, Modifier.weight(1f))
        }
    }
}
