package com.yashj.bifrost.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.domain.Ticks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The 4 arcs around an identity photo (web PhotoRing.tsx Arcs): Thought top-right, Choice bottom-right, Behavior
 * bottom-left, Feeling top-left, lit in the identity colour. `width` is in the web's 100-unit box.
 */
@Composable
fun Arcs(ticks: Ticks, color: Color, width: Float = 6f, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val u = size.minDimension / 100f
        val r = 45f * u
        for (k in 0..3) {
            val on = ticks.getOrElse(k) { false }
            drawArc(
                if (on) color else Color(0x1FFFFFFF), startAngle = -90f + k * 90f + 7f, sweepAngle = 76f, useCenter = false,
                topLeft = Offset(center.x - r, center.y - r), size = Size(2 * r, 2 * r), style = Stroke(width * u, cap = StrokeCap.Round),
            )
        }
    }
}

/** The web's .ph gradient: the identity colour lit from the top-left, for an identity with no photo. */
fun photoBrush(a: Color, w: Float, h: Float): List<Brush> = listOf(
    Brush.radialGradient(listOf(mix(a, Color.White, .9f), Color.Transparent), Offset(w * .3f, h * .25f), w * .6f),
    Brush.radialGradient(listOf(mix(a, Color.Black, .55f), Color.Transparent), Offset(w * .8f, h * .9f), w * .7f),
    Brush.radialGradient(listOf(Color(0x30FFFFFF), Color.Transparent), Offset(w * .75f, h * .2f), w * .5f),
)

/** Decoded photos by id (at most 512 px each), so a photo seen on Home, a folder and its page is read once. */
private object PhotoCache : android.util.LruCache<String, ImageBitmap>(12)

/** The identity photo, round; its colour gradient while there is none (or while it loads). */
@Composable
fun Photo(photoId: String?, color: Color, photos: Photos?, modifier: Modifier = Modifier) {
    val bmp by produceState(photoId?.let { PhotoCache[it] }, photoId, photos) {
        value = if (photoId == null || photos == null) null else PhotoCache[photoId] ?: withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(photos.file(photoId).path)?.asImageBitmap() }.getOrNull()
        }?.also { PhotoCache.put(photoId, it) }
    }
    Box(modifier.clip(CircleShape).background(Color(0xFF0C0C12))) {
        val b = bmp
        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Canvas(Modifier.fillMaxSize()) { for (br in photoBrush(color, size.width, size.height)) drawRect(br) }
    }
}

/** A photo inside its 4 arcs (web PhotoRing). `inset` is how far in the photo sits, as a share of the size. */
@Composable
fun PhotoRing(ticks: Ticks, color: Color, photoId: String?, photos: Photos?, modifier: Modifier = Modifier, width: Float = 7f, inset: Dp = 0.dp) {
    Box(modifier) {
        Arcs(ticks, color, width)
        Photo(photoId, color, photos, Modifier.fillMaxSize().padding(inset))
    }
}
