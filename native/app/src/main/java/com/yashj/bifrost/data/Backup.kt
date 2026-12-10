package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppJson
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.CURRENT_SCHEMA
import com.yashj.bifrost.domain.DayKey
import com.yashj.bifrost.domain.NewerSchema
import com.yashj.bifrost.domain.iso
import com.yashj.bifrost.domain.migrate
import com.yashj.bifrost.domain.decodeValid
import com.yashj.bifrost.domain.Repaired
import com.yashj.bifrost.domain.repairDoc
import com.yashj.bifrost.domain.tidy
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.Base64

// Backup file build and read (TECH-DESIGN §4.6), port of src/domain/backup.ts. The same checks guard every import:
// size, JSON, app tag, schema version, migrate, structural repair with text cuts, photos.

private const val MB = 1024L * 1024
const val MAX_FILE = 30 * MB
private const val MAX_PHOTO = 2 * MB

private val PHOTO_URL = Regex("^data:image/(jpeg|png);base64,([A-Za-z0-9+/]*={0,2})$")
private val MAGIC = mapOf("jpeg" to intArrayOf(0xff, 0xd8, 0xff), "png" to intArrayOf(0x89, 0x50, 0x4e, 0x47))

private fun ByteArray.startsWith(magic: IntArray) = size >= magic.size && magic.indices.all { this[it].toInt() and 0xff == magic[it] }

/** A data URL for photo bytes: PNG when they say so, else JPEG (the app saves JPEG). */
fun dataUrl(bytes: ByteArray): String =
    "data:image/${if (bytes.startsWith(MAGIC.getValue("png"))) "png" else "jpeg"};base64," + Base64.getEncoder().encodeToString(bytes)

fun buildBackup(state: AppState, photos: Map<String, ByteArray>, now: Instant, appVersion: String): String = buildJsonObject {
    put("app", "bifrost")
    put("schemaVersion", CURRENT_SCHEMA)
    put("exportedAt", iso(now))
    put("appVersion", appVersion)
    put("state", AppJson.encodeToJsonElement(AppState.serializer(), state))
    put("photos", JsonObject(photos.mapValues { JsonPrimitive(dataUrl(it.value)) }))
}.toString()

data class Preview(val areas: Int, val identities: Int, val checkins: Int, val since: DayKey?)

enum class ReadError { TooBig, NotJson, NotBifrost, Newer, Invalid }

sealed interface ReadResult {
    data class Ok(val state: AppState, val photos: Map<String, ByteArray>, val fixes: List<String>, val preview: Preview) : ReadResult
    data class Err(val code: ReadError) : ReadResult
}

/** JPEG or PNG data URL that decodes to at most 2 MB of real image bytes, or null. */
private fun decodePhoto(url: Any?): ByteArray? {
    val m = PHOTO_URL.matchEntire((url as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null) ?: return null
    val (kind, b64) = m.destructured
    if (b64.length % 4 != 0) return null
    val size = b64.length / 4 * 3L - (if (b64.endsWith("==")) 2 else if (b64.endsWith("=")) 1 else 0)
    if (size == 0L || size > MAX_PHOTO) return null
    val bytes = runCatching { Base64.getDecoder().decode(b64) }.getOrNull() ?: return null
    return bytes.takeIf { it.startsWith(MAGIC.getValue(kind)) }
}

private fun plural(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"

/** `sizeBytes` is the file's size from the picker, checked before anything is parsed. */
fun readBackup(text: String, sizeBytes: Long, now: Instant): ReadResult {
    // 1. Size.
    if (sizeBytes > MAX_FILE) return ReadResult.Err(ReadError.TooBig)
    // 2. JSON.
    val file = runCatching { AppJson.parseToJsonElement(text) }.getOrNull() ?: return ReadResult.Err(ReadError.NotJson)
    // 3. Ours.
    if (file !is JsonObject || (file["app"] as? JsonPrimitive)?.takeIf { it.isString }?.content != "bifrost") {
        return ReadResult.Err(ReadError.NotBifrost)
    }
    // 4. Schema version: the file header or the document itself may say "newer".
    val header = (file["schemaVersion"] as? JsonPrimitive)?.takeIf { !it.isString }?.content?.toDoubleOrNull()
    if (header != null && header > CURRENT_SCHEMA) return ReadResult.Err(ReadError.Newer)
    val migrated = try {
        migrate(file["state"] ?: JsonNull).doc
    } catch (e: NewerSchema) {
        return ReadResult.Err(ReadError.Newer)
    } catch (e: Exception) {
        return ReadResult.Err(ReadError.Invalid)
    }
    // 5. Structural repair: unknown keys stripped, broken entries dropped, long text cut.
    // A sound document decodes in one go, as load() does; only a damaged one is repaired entry by entry, which
    // took over a second for the 3-year file on the M13.
    val repaired = decodeValid(migrated)?.let { s -> mutableListOf<String>().let { f -> Repaired(tidy(s, f), f) } }
        ?: repairDoc(migrated, now) ?: return ReadResult.Err(ReadError.Invalid)
    val fixes = repaired.fixes.toMutableList()

    // Photos: only real JPEG/PNG data URLs up to 2 MB.
    val rawPhotos = file["photos"] as? JsonObject
    val photos = mutableMapOf<String, ByteArray>()
    var broken = 0
    rawPhotos?.forEach { (id, url) -> decodePhoto(url)?.let { photos[id] = it } ?: broken++ }
    if (broken > 0) fixes += "Dropped ${plural(broken, "broken photo", "broken photos")}"

    // An identity whose photo was dropped (or never in the file) gets no photo.
    var missing = 0
    val state = repaired.state.copy(identities = repaired.state.identities.map { i ->
        val id = i.photoId
        if (id == null || id in photos) i
        else {
            if (rawPhotos == null || id !in rawPhotos) missing++
            i.copy(photoId = null)
        }
    })
    if (missing > 0) fixes += "Removed ${plural(missing, "missing photo", "missing photos")}"

    val days = state.checkins.values.flatMap { it.keys }
    return ReadResult.Ok(state, photos, fixes, Preview(state.areas.size, state.identities.size, days.size, days.minOrNull()))
}

/**
 * Export backup on the newer-version screen: the stored document exactly as it is, in the backup envelope, under its
 * own schema version, so the newer app restores it. Photos are left out (this app can't tell which ones it uses).
 */
fun buildNewerBackup(raw: String, version: Int, now: Instant, appVersion: String): String = buildJsonObject {
    put("app", "bifrost")
    put("schemaVersion", version)
    put("exportedAt", iso(now))
    put("appVersion", appVersion)
    put("state", AppJson.parseToJsonElement(raw))
    put("photos", JsonObject(emptyMap()))
}.toString()
