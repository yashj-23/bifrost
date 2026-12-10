package com.yashj.bifrost.app

import com.yashj.bifrost.data.ReadResult
import com.yashj.bifrost.data.SnapReason
import com.yashj.bifrost.data.encodeState
import com.yashj.bifrost.data.photoIdsOf
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Restore (TECH-DESIGN §4.6 steps 6–8): a PreImport snapshot of the current data with its photo ids, so those photos
 * are kept and the old data can be brought back from Recovery; then the backup's photos; then the new state, saved
 * at once. Call it on the main thread; the file work runs on the IO threads.
 */
suspend fun replaceAll(store: AppStore, ok: ReadResult.Ok, now: Instant) {
    val jobs = checkNotNull(store.daily) { "restore needs the app's files" }
    val current = store.state.value
    withContext(jobs.io) {
        jobs.snaps.take(encodeState(current), SnapReason.PreImport, now, photoIdsOf(current))
        for ((id, bytes) in ok.photos) jobs.photos.put(id, bytes)
    }
    store.replace(ok.state)
}

private fun count(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"

/** "4 areas · 5 identities · 212 check-ins · from 3 Dec" (the year only when it isn't this year's). */
fun previewLine(p: com.yashj.bifrost.data.Preview, today: com.yashj.bifrost.domain.DayKey): String {
    val parts = mutableListOf(count(p.areas, "area", "areas"), count(p.identities, "identity", "identities"), count(p.checkins, "check-in", "check-ins"))
    p.since?.let { d ->
        val date = java.time.LocalDate.parse(d)
        val month = date.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH)
        parts += if (d.take(4) == today.take(4)) "from ${date.dayOfMonth} $month" else "from ${date.dayOfMonth} $month ${date.year}"
    }
    return parts.joinToString(" · ")
}

/** The words shown when a picked file can't be restored (web Settings ERRORS). */
fun restoreError(e: com.yashj.bifrost.data.ReadError): String = when (e) {
    com.yashj.bifrost.data.ReadError.TooBig -> "That file is too big to be a backup."
    com.yashj.bifrost.data.ReadError.NotJson, com.yashj.bifrost.data.ReadError.NotBifrost -> "That file isn't a Bifrost backup."
    com.yashj.bifrost.data.ReadError.Newer -> "This backup is from a newer version of the app."
    com.yashj.bifrost.data.ReadError.Invalid -> "That backup is damaged and couldn't be read."
}
