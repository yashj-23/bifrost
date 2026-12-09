package com.yashj.bifrost.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

// The migration chain for the saved document (TECH-DESIGN §4.5), port of src/domain/migrations.ts.
// MIGRATIONS[n] turns a vN document into vN+1. The same function serves loading and restoring a backup.

val MIGRATIONS: Map<Int, (JsonElement) -> JsonElement> = mapOf(
    // v2 (web 0.7.0): folders can sit inside folders. Every existing folder is top level.
    1 to { doc ->
        if (doc !is JsonObject) doc
        else {
            val folders = doc["folders"]
            val fixed = if (folders is JsonArray) JsonArray(folders.map { f -> if (f is JsonObject && "parentId" !in f) JsonObject(f + ("parentId" to JsonNull)) else f }) else folders
            JsonObject(doc + (if (fixed == null) emptyMap() else mapOf("folders" to fixed)) + ("schemaVersion" to JsonPrimitive(2)))
        }
    },
)

/** The document was written by a newer version of the app; it must never be loaded or overwritten. */
class NewerSchema(val version: Int) : Exception("Made by a newer version (schema $version)")

data class Migrated(val doc: JsonElement, val from: Int)

/** A missing or unusable schemaVersion is treated as 1; repair deals with the rest. */
fun schemaVersionOf(doc: JsonElement): Int {
    val v = ((doc as? JsonObject)?.get("schemaVersion") as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
    return if (v != null && v >= 1) v else 1
}

fun migrate(
    doc: JsonElement,
    migrations: Map<Int, (JsonElement) -> JsonElement> = MIGRATIONS,
    current: Int = CURRENT_SCHEMA,
): Migrated {
    val from = schemaVersionOf(doc)
    if (from > current) throw NewerSchema(from)
    var out = doc
    for (v in from until current) out = (migrations[v] ?: error("No migration from schema $v to ${v + 1}"))(out)
    return Migrated(out, from)
}
