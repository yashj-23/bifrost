package com.yashj.bifrost.data

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/** Where the one AppState document lives (TECH-DESIGN §4). */
interface DocStore {
    fun read(): String?
    fun write(json: String)
}

/**
 * Writes `file` so a crash at any moment leaves either the old or the new bytes: write `<file>.tmp`, fsync it,
 * then rename over the old file in one step.
 */
fun atomicWrite(file: File, bytes: ByteArray) {
    file.parentFile?.mkdirs()
    val tmp = File(file.path + ".tmp")
    FileOutputStream(tmp).use { it.write(bytes); it.fd.sync() }
    Files.move(tmp.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
}

/** `state.json` in the app's private files folder. */
class FileDocStore(private val dir: File) : DocStore {
    private val file = File(dir, "state.json")

    @Synchronized override fun read(): String? {
        // A leftover temp file is a write that never finished; the old file is still whole.
        File(file.path + ".tmp").delete()
        return if (file.exists()) file.readText() else null
    }

    @Synchronized override fun write(json: String) = atomicWrite(file, json.toByteArray())
}
