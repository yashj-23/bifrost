package com.yashj.bifrost.data

/** An in-memory Documents/Bifrost that records writes and deletes and can be told to fail. */
class FakeBackupDir : BackupDir {
    val files = sortedMapOf<String, ByteArray>()
    val writes = mutableListOf<String>()
    val deletes = mutableListOf<String>()
    var failWrite = false
    var failList = false
    var failDelete = false
    override fun write(name: String, bytes: ByteArray) { if (failWrite) error("disk full"); writes += name; files[name] = bytes }
    override fun list(): List<String> { if (failList) error("no permission"); return files.keys.toList() }
    override fun delete(name: String) { if (failDelete) error("locked"); deletes += name; files.remove(name) }
}
