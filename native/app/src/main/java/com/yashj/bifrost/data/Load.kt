package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppJson
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.CURRENT_SCHEMA
import com.yashj.bifrost.domain.MIGRATIONS
import com.yashj.bifrost.domain.NewerSchema
import com.yashj.bifrost.domain.createSeed
import com.yashj.bifrost.domain.decodeValid
import com.yashj.bifrost.domain.migrate
import com.yashj.bifrost.domain.repairDoc
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.Instant
import java.time.ZoneId

// Load (TECH-DESIGN §4.2), port of src/store/load.ts. Nothing is ever wiped automatically: a newer document is left
// untouched, and a broken one is saved as a pinned raw-failure snapshot before anything else happens.

sealed interface LoadResult {
    data class Loaded(val state: AppState) : LoadResult
    data class Seeded(val state: AppState) : LoadResult
    data class Repaired(val state: AppState, val fixes: List<String>) : LoadResult
    data class Newer(val version: Int) : LoadResult
    /** Unreadable even after repair. `raw` is still stored and pinned; the recovery screen lists snapshots. */
    data class Broken(val raw: String) : LoadResult
}

fun encodeState(s: AppState): String = AppJson.encodeToString(AppState.serializer(), s)

/** Photo ids in a document that may be broken: any string `photoId` on any identity-like entry. */
private fun rawPhotoIds(doc: JsonElement?): List<String> =
    ((doc as? JsonObject)?.get("identities") as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { i ->
        ((i as? JsonObject)?.get("photoId") as? JsonPrimitive)?.takeIf { it.isString }?.content
    }

/** Pins the raw document, unless the newest pinned copy is already the same document. */
private fun pinRaw(snaps: Snapshots, raw: String, doc: JsonElement?, now: Instant) {
    val pinned = snaps.list().firstOrNull { it.reason == SnapReason.RawFailure }
    if (pinned != null && snaps.read(pinned.id) == raw) return
    snaps.take(raw, SnapReason.RawFailure, now, rawPhotoIds(doc))
}

fun load(
    store: DocStore,
    snaps: Snapshots,
    now: Instant,
    zone: ZoneId,
    migrations: Map<Int, (JsonElement) -> JsonElement> = MIGRATIONS,
): LoadResult {
    val raw = store.read() ?: return createSeed(now, zone).also { store.write(encodeState(it)) }.let(LoadResult::Seeded)

    val parsed = runCatching { AppJson.parseToJsonElement(raw) }.getOrNull()
    if (parsed == null) {
        pinRaw(snaps, raw, null, now)
        return LoadResult.Broken(raw)
    }
    val m = try {
        migrate(parsed, migrations)
    } catch (e: NewerSchema) {
        return LoadResult.Newer(e.version)
    } catch (e: Exception) {
        pinRaw(snaps, raw, parsed, now)
        return LoadResult.Broken(raw)
    }
    // Only a real document is migrated; anything else goes to repair and is pinned once, not snapshotted.
    val migrated = m.from < CURRENT_SCHEMA && parsed is JsonObject
    if (migrated) snaps.take(raw, SnapReason.PreMigration, now, rawPhotoIds(parsed))

    decodeValid(m.doc)?.let { state ->
        if (migrated) store.write(encodeState(state))
        return LoadResult.Loaded(state)
    }

    pinRaw(snaps, raw, parsed, now)
    val repaired = repairDoc(m.doc, now) ?: return LoadResult.Broken(raw)
    store.write(encodeState(repaired.state))
    return LoadResult.Repaired(repaired.state, repaired.fixes)
}

/** A snapshot's document as an AppState (migrated and repaired if needed). Writes nothing. */
fun restoreSnapshot(snaps: Snapshots, id: String, now: Instant): AppState {
    val doc = migrate(AppJson.parseToJsonElement(snaps.read(id))).doc
    return decodeValid(doc) ?: repairDoc(doc, now)?.state ?: error("This snapshot could not be read")
}
