package com.yashj.bifrost.data

import com.yashj.bifrost.domain.AppState
import java.io.File

/** Identity photos as JPEG files keyed by id. A photo lives until no live state and no snapshot refers to it. */
class Photos(private val dir: File) {
    fun file(id: String): File = File(dir, "$id.jpg")
    fun put(id: String, jpeg: ByteArray) = atomicWrite(file(id), jpeg)
    fun delete(id: String) { file(id).delete() }
    fun ids(): List<String> = (dir.listFiles { f -> f.name.endsWith(".jpg") } ?: emptyArray()).map { it.name.removeSuffix(".jpg") }

    /** Deletes photos that neither the live state nor any snapshot refers to. Returns how many. */
    /**
     * Deletes photos no state or snapshot uses. `live` is read here, at clean-up time, and a file written at or after
     * `since` (ms) is kept too: a photo picked while this runs may not be in the state yet (final review, N0).
     */
    fun gc(live: () -> AppState, snapshots: Snapshots, since: Long): Int {
        val used = snapshots.list().flatMap { it.photoIds }.toSet() + photoIdsOf(live())
        val unused = ids().filter { it !in used && file(it).lastModified() < since }
        unused.forEach(::delete)
        return unused.size
    }
}

fun photoIdsOf(s: AppState): List<String> = s.identities.mapNotNull { it.photoId }

/** The bytes of every photo the state uses that exists on disk, for a backup. */
fun Photos.bytesFor(s: AppState): Map<String, ByteArray> =
    photoIdsOf(s).distinct().mapNotNull { id -> file(id).takeIf { it.exists() }?.let { id to it.readBytes() } }.toMap()
