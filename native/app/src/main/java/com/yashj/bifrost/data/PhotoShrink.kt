package com.yashj.bifrost.data

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * A picked photo, shrunk before it is stored (web photo.ts): longest side at most `maxSide`, JPEG at `quality`.
 * The decoder reads the size from the header first and decodes straight to the small size, so a 50 MP camera photo
 * never sits in memory at full size. A broken file, or one the phone can't decode, gives null.
 */
fun shrinkToJpeg(src: InputStream, maxSide: Int = 512, quality: Int = 85): ByteArray? = runCatching {
    val bytes = src.use { it.readBytes() }
    val bmp = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { d, info, _ ->
        val w = info.size.width
        val h = info.size.height
        val k = minOf(1f, maxSide.toFloat() / maxOf(w, h))
        d.setTargetSize(maxOf(1, (w * k).roundToInt()), maxOf(1, (h * k).roundToInt()))
        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE // compress() needs a software bitmap
    }
    try {
        ByteArrayOutputStream().use { out -> if (bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)) out.toByteArray() else null }
    } finally { bmp.recycle() }
}.getOrNull()
