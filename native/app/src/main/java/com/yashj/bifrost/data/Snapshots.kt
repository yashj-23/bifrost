package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppJson
import com.yashj.bifrost.domain.DayKey
import com.yashj.bifrost.domain.iso
import com.yashj.bifrost.domain.newId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.File
import java.time.Instant

// Recovery copies (TECH-DESIGN §4.1), port of src/store/snapshots.ts. Retention: daily newest 7; pre-migration and
// pre-import newest 5 together; raw-failure is pinned and never evicted. Each copy is two files: `<id>.json` (the
// document, exactly as given) and `<id>.meta.json`, written second, so a copy exists only once both are whole.

@Serializable
enum class SnapReason {
    @SerialName("daily") Daily,
    @SerialName("pre-migration") PreMigration,
    @SerialName("pre-import") PreImport,
    @SerialName("raw-failure") RawFailure,
}

@Serializable
data class SnapshotMeta(
    val id: String,
    val at: String,
    val reason: SnapReason,
    val pinned: Boolean,
    val day: DayKey? = null,
    /** Ranks copies; the phone clock can move back, so `at` can't. */
    val seq: Long,
    val photoIds: List<String>,
)

private const val DAILY_KEEP = 7
private const val BEFORE_CHANGE_KEEP = 5

class Snapshots(private val dir: File) {
    /** Snapshot files read so far (tests check the daily fast path reads none). */
    @Volatile var reads = 0
        private set
    private var lastAt = 0L

    private fun metaFile(id: String) = File(dir, "$id.meta.json")
    private fun stateFile(id: String) = File(dir, "$id.json")

    @Synchronized fun list(): List<SnapshotMeta> = (dir.listFiles { f -> f.name.endsWith(".meta.json") } ?: emptyArray())
        .mapNotNull { f ->
            reads++
            runCatching { AppJson.decodeFromString(SnapshotMeta.serializer(), f.readText()) }.getOrNull()
        }
        .sortedWith(compareByDescending<SnapshotMeta> { it.seq }.thenByDescending { it.at })

    @Synchronized fun read(id: String): String {
        val f = stateFile(id)
        check(metaFile(id).exists() && f.exists()) { "No snapshot $id" }
        reads++
        return f.readText()
    }

    @Synchronized fun take(state: String, reason: SnapReason, at: Instant, photoIds: List<String>): String =
        write(newId(), state, reason, at, photoIds, null)

    /** The first call for a day takes a daily copy and returns true; later calls that day return false. */
    @Synchronized fun dailyIfNeeded(state: String, photoIds: List<String>, today: DayKey, at: Instant): Boolean {
        val id = "daily-$today"
        if (metaFile(id).exists()) return false // fast path: no copy is read
        write(id, state, SnapReason.Daily, at, photoIds, today)
        return true
    }

    private fun write(id: String, state: String, reason: SnapReason, at: Instant, photoIds: List<String>, day: DayKey?): String {
        val existing = list()
        lastAt = maxOf(at.toEpochMilli(), lastAt + 1) // shown times never tie within a session
        val fresh = SnapshotMeta(id, iso(Instant.ofEpochMilli(lastAt)), reason, reason == SnapReason.RawFailure, day, (existing.maxOfOrNull { it.seq } ?: 0) + 1, photoIds)
        atomicWrite(stateFile(id), state.toByteArray())
        atomicWrite(metaFile(id), AppJson.encodeToString(SnapshotMeta.serializer(), fresh).toByteArray())
        val all = listOf(fresh) + existing // newest first
        val evict = all.filter { it.reason == SnapReason.Daily }.drop(DAILY_KEEP) +
            all.filter { it.reason == SnapReason.PreMigration || it.reason == SnapReason.PreImport }.drop(BEFORE_CHANGE_KEEP)
        for (m in evict) if (!m.pinned && m.id != id) { metaFile(m.id).delete(); stateFile(m.id).delete() }
        return id
    }
}
