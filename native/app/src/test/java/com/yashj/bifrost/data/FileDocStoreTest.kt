package com.yashj.bifrost.data

import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class FileDocStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun `empty folder reads null`() = assertNull(FileDocStore(tmp.root).read())

    @Test fun `write then read round-trips, a second write replaces the first`() {
        val store = FileDocStore(tmp.root)
        store.write("""{"a":1}""")
        store.write("""{"a":2}""")
        assertEquals("""{"a":2}""", store.read())
        assertFalse(File(tmp.root, "state.json.tmp").exists())
    }

    @Test fun `crash between temp write and rename keeps old file`() {
        val store = FileDocStore(tmp.root)
        store.write("v1")
        File(tmp.root, "state.json.tmp").writeText("garbage half-written")
        assertEquals("v1", FileDocStore(tmp.root).read())
        assertFalse(File(tmp.root, "state.json.tmp").exists())
    }
}
