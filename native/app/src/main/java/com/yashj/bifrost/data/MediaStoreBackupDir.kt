package com.yashj.bifrost.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns

/**
 * Documents/Bifrost/ (Bifrost Next: Documents/Bifrost Next/) through MediaStore (no storage permission needed on Android 10+). Lists and deletes only the
 * rows this app owns; files from an earlier install are left alone (they can still be opened through the picker).
 */
class MediaStoreBackupDir(context: Context) : BackupDir {
    private val resolver = context.contentResolver
    private val owner = context.packageName
    private val collection: Uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    /** The test build (".next") keeps its own folder so it never fights the real app's files of the same name. */
    private val path = if (owner.endsWith(".next")) "Documents/Bifrost Next/" else "Documents/Bifrost/"
    private val mine = "${MediaColumns.RELATIVE_PATH} = ? AND ${MediaColumns.OWNER_PACKAGE_NAME} = ?"

    private fun find(name: String): Uri? = resolver.query(
        collection, arrayOf(MediaColumns._ID), "$mine AND ${MediaColumns.DISPLAY_NAME} = ?", arrayOf(path, owner, name), null,
    )?.use { c -> if (c.moveToFirst()) Uri.withAppendedPath(collection, c.getLong(0).toString()) else null }

    override fun write(name: String, bytes: ByteArray) {
        val existing = find(name)
        val uri = existing ?: resolver.insert(collection, ContentValues().apply {
            put(MediaColumns.DISPLAY_NAME, name)
            put(MediaColumns.MIME_TYPE, "application/json")
            put(MediaColumns.RELATIVE_PATH, path)
            put(MediaColumns.IS_PENDING, 1)
        }) ?: error("Could not create $name")
        try {
            resolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } ?: error("Could not open $name")
        } catch (e: Exception) {
            if (existing == null) resolver.delete(uri, null, null)
            throw e
        }
        if (existing == null) resolver.update(uri, ContentValues().apply { put(MediaColumns.IS_PENDING, 0) }, null, null)
    }

    override fun list(): List<String> = resolver.query(
        collection, arrayOf(MediaColumns.DISPLAY_NAME), mine, arrayOf(path, owner), null,
    )?.use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } } ?: emptyList()

    override fun delete(name: String) {
        find(name)?.let { resolver.delete(it, null, null) }
    }
}
