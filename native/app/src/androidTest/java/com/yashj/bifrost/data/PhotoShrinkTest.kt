package com.yashj.bifrost.data

import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.setPhoto
import com.yashj.bifrost.nav.IdentityPage
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.screens.identity.PHOTO_ERROR_TOAST
import com.yashj.bifrost.screens.identity.usePickedPhoto
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

// Identity photos (web photo.test.ts, IdentityPage photo tests).
class PhotoShrinkTest {
    @get:Rule val rule = createComposeRule()

    private fun asset(name: String) = InstrumentationRegistry.getInstrumentation().context.assets.open(name)
    private fun photos() = Photos(File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "test-photos-${System.nanoTime()}").apply { mkdirs() })

    @Test fun faceShrinksToMax512Side() {
        val jpeg = shrinkToJpeg(asset("face.jpg"))!!
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, o)
        assertEquals(512, maxOf(o.outWidth, o.outHeight)) // 800×600 → 512×384
        assertEquals(384, minOf(o.outWidth, o.outHeight))
        assertEquals("image/jpeg", o.outMimeType)
    }

    @Test fun brokenImageReturnsNull() = assertNull(shrinkToJpeg(asset("broken.heic")))

    // Review Focus 1: a HEIC or broken photo from the gallery: the toast shows and the old photo stays.
    @Test fun brokenImageKeepsOldPhoto() {
        val photos = photos()
        val app = TestApp(rule, photos = photos)
        val id = app.s.identities[0].id
        rule.runOnIdle { app.store.act { setPhoto(it, id, "old") } }
        runBlocking { usePickedPhoto(app.store, photos, id) { asset("broken.heic") } }
        rule.waitForIdle()
        assertEquals("old", app.s.identities[0].photoId)
        assertTrue(app.store.ui.value.toasts.any { it.text == PHOTO_ERROR_TOAST })
        assertEquals(emptyList<String>(), photos.ids())
    }

    @Test fun goodImageIsStoredAndSet() {
        val photos = photos()
        val app = TestApp(rule, photos = photos)
        val id = app.s.identities[0].id
        runBlocking { usePickedPhoto(app.store, photos, id) { asset("face.jpg") } }
        rule.waitForIdle()
        val p = app.s.identities[0].photoId!!
        assertEquals(listOf(p), photos.ids())
    }

    @Test fun removeShowsUndoAndUndoRestores() {
        val app = TestApp(rule, f = { s -> setPhoto(s, s.identities[0].id, "p1") })
        val id = app.s.identities[0].id
        app.open(Section(SectionId.Identity), IdentityPage(id))
        // Through the ring's action: the button itself hides after 4 s, which a slow run can pass.
        val name = app.s.identities.first { it.id == id }.name
        val remove = rule.onNodeWithContentDescription("$name photo").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.CustomActions].first { it.label == "Remove photo" }
        rule.runOnUiThread { remove.action() }
        rule.waitForIdle()
        assertNull(app.s.identities.first { it.id == id }.photoId)
        val t = app.store.ui.value.toasts.single { it.text == "Photo removed" }
        rule.runOnIdle { t.action!!.run() }
        assertEquals("p1", app.s.identities.first { it.id == id }.photoId)
    }

    // Final review: leaving the page while the photo shrinks must not lose it (the work runs in the app's scope).
    @Test fun pickSurvivesLeavingThePage() {
        val photos = photos()
        val app = TestApp(rule, photos = photos)
        val id = app.s.identities[0].id
        app.open(Section(SectionId.Identity), IdentityPage(id))
        val gate = java.util.concurrent.CountDownLatch(1)
        rule.runOnIdle { com.yashj.bifrost.screens.identity.pickPhoto(app.store, photos, id) { gate.await(); asset("face.jpg") } }
        rule.runOnIdle { app.nav.pop() }
        rule.waitForIdle()
        gate.countDown()
        rule.waitUntil(5000) { app.s.identities.first { it.id == id }.photoId != null }
    }
}
