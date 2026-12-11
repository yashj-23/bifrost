package com.yashj.bifrost.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * Hands a file to the share sheet (Back up now; Export raw data on the recovery screens). The file sits in
 * cacheDir/share/, the only folder the FileProvider serves; older shares there are deleted first.
 */
private fun share(context: Context, name: String, text: String) {
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    dir.listFiles()?.forEach { it.delete() }
    val file = File(dir, name).apply { writeText(text) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Writes the file on the caller's thread: call it off the main thread, then it opens the share sheet. */
fun shareBackup(context: Context, json: String, today: String) = share(context, "bifrost-$today.json", json)

/** The document as it is on disk, even if it can't be read (recovery screens). */
fun shareRaw(context: Context, raw: String) = share(context, "bifrost-raw.json", raw)
