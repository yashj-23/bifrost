package com.yashj.bifrost.screens.identity

import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.ToastAction
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.data.shrinkToJpeg
import com.yashj.bifrost.domain.Id
import com.yashj.bifrost.domain.newId
import com.yashj.bifrost.domain.setPhoto
import com.yashj.bifrost.feel.Moment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

const val PHOTO_ERROR_TOAST = "Couldn't read that photo. Try another one."
private const val PHOTO_SAVE_TOAST = "Couldn't save that photo"

/**
 * A photo picked for identity `id` (web IdentityPage pick()): shrink and store it off the main thread, then point the
 * identity at it. A photo that can't be read shows a toast and changes nothing.
 */
suspend fun usePickedPhoto(store: AppStore, photos: Photos, id: Id, open: () -> InputStream?) {
    val jpeg = withContext(Dispatchers.IO) { runCatching { open()?.let { shrinkToJpeg(it) } }.getOrNull() }
    if (jpeg == null) { store.toast(PHOTO_ERROR_TOAST); return }
    val photoId = newId()
    val saved = withContext(Dispatchers.IO) { runCatching { photos.put(photoId, jpeg) }.isSuccess }
    if (!saved) { store.toast(PHOTO_SAVE_TOAST); return }
    store.act(important = true) { setPhoto(it, id, photoId) }
}

/** Remove the photo, with Undo. The file stays until the daily clean-up, so Undo can put it back (web removePhoto). */
fun removePhoto(store: AppStore, id: Id) {
    val was = store.state.value.identities.firstOrNull { it.id == id }?.photoId ?: return
    store.act(important = true) { setPhoto(it, id, null) }
    store.feel.play(Moment.Off)
    store.toast("Photo removed", ToastAction("Undo") { store.act(important = true) { setPhoto(it, id, was) } })
}

/** Starts [usePickedPhoto] in the app's scope, so leaving the page while the photo shrinks does not lose it. */
fun pickPhoto(store: AppStore, photos: Photos, id: Id, open: () -> InputStream?) {
    store.launch { usePickedPhoto(store, photos, id, open) }
}
