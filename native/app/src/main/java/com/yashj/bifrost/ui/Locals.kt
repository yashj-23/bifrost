package com.yashj.bifrost.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.yashj.bifrost.data.Photos

/** The photo store (null in tests without photos) and the confetti layer, given once by Root to every screen. */
val LocalPhotos = staticCompositionLocalOf<Photos?> { null }
val LocalBursts = staticCompositionLocalOf { Bursts() }
