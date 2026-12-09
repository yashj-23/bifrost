package com.yashj.bifrost

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** DESIGN §0 rule 2: no network. The merged release manifest must not ask for INTERNET. */
class SmokeTest {
    @Test
    fun `manifest has no internet`() {
        val manifest = File("build/intermediates/merged_manifest/release")
            .walkTopDown().firstOrNull { it.name == "AndroidManifest.xml" }
        assertTrue(manifest != null, "merged release manifest not found; run processReleaseMainManifest first")
        val text = manifest.readText()
        assertTrue(text.contains("com.yashj.bifrost.next"), "app id is com.yashj.bifrost.next")
        assertFalse(text.contains("android.permission.INTERNET"))
    }
}
