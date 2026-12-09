package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.DayKey
import com.yashj.bifrost.domain.dayKey
import java.time.Instant
import java.time.ZoneId

// Daily automatic backup file (TECH-DESIGN §4.6), port of src/store/autoBackup.ts: Documents/Bifrost/
// bifrost-YYYY-MM-DD.json, newest 7 kept. Nothing here changes the state: on Written the store sets
// settings.lastBackupAt.

/** The shared Documents/Bifrost folder, which outlives an uninstall. */
interface BackupDir {
    fun write(name: String, bytes: ByteArray)
    fun list(): List<String>
    fun delete(name: String)
}

enum class BackupRun { Written, Skipped, Failed }

const val BACKUP_KEEP = 7
private val BACKUP_NAME = Regex("""^bifrost-\d{4}-\d{2}-\d{2}\.json$""")

fun backupName(day: DayKey) = "bifrost-$day.json"

fun runDailyBackup(
    dir: BackupDir,
    state: AppState,
    photos: Map<String, ByteArray>,
    today: DayKey,
    now: Instant,
    zone: ZoneId,
    appVersion: String,
): BackupRun {
    if (!state.settings.autoBackup) return BackupRun.Skipped
    // Skip only after a good write today (lastBackupAt is set only then). A file that merely exists may be cut
    // short by the app being killed mid-write, so it is written again.
    val last = state.settings.lastBackupAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    if (last != null && dayKey(last, zone, state.settings.dayStartHour) == today) return BackupRun.Skipped
    val own = backupName(today)
    try {
        dir.write(own, buildBackup(state, photos, now, appVersion).toByteArray())
    } catch (e: Exception) {
        return BackupRun.Failed
    }
    prune(dir, own)
    return BackupRun.Written
}

/** Deletes dated backups beyond the newest 7; never today's file, never other names. Best effort. */
private fun prune(dir: BackupDir, keep: String) {
    try {
        val dated = dir.list().filter { BACKUP_NAME.matches(it) }.sortedDescending()
        val extra = dated.size - BACKUP_KEEP
        if (extra <= 0) return
        for (name in dated.filter { it != keep }.takeLast(extra)) dir.delete(name)
    } catch (e: Exception) {
        // The backup is written; an old file left behind is harmless and goes on the next run.
    }
}
