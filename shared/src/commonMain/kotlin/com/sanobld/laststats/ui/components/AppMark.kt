package com.sanobld.laststats.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import com.sanobld.laststats.core.IoDispatcher
import com.sanobld.laststats.core.decodeImageBitmap
import com.sanobld.laststats.resources.Res
import com.sanobld.laststats.system.AppIconService
import kotlinx.coroutines.withContext

/** The four logos of the Google theme set, in the order of the colour wheel used to pick one. */
val GoogleLogoKeys = listOf("google", "google_yellow", "google_green", "google_blue")

/**
 * Which real logo to show: the launcher icon when it is one of the Google theme logos,
 * otherwise the one whose colour is closest to the app colours (red, yellow, green or blue).
 */
fun logoKeyFor(primary: Color): String {
    val chosen = try {
        AppIconService.current()
    } catch (_: Exception) {
        "default"
    }
    if (chosen in GoogleLogoKeys) return chosen
    val argb = primary.toArgb()
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    if (max - min < 0.08f) return "google_blue" // grey themes
    val h = when (max) {
        r -> 60f * (((g - b) / (max - min)) % 6f)
        g -> 60f * ((b - r) / (max - min) + 2f)
        else -> 60f * ((r - g) / (max - min) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    return when {
        h < 35f || h >= 300f -> "google"
        h < 75f -> "google_yellow"
        h < 185f -> "google_green"
        else -> "google_blue"
    }
}

private val logoCache = HashMap<String, ImageBitmap>()

/** Loads one logo picture (kept in memory once read). */
@OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
@Composable
fun rememberLogo(key: String): ImageBitmap? {
    val bmp by produceState(logoCache[key], key) {
        if (value != null) return@produceState
        value = try {
            withContext(IoDispatcher) { decodeImageBitmap(Res.readBytes("files/app_icons/$key.png")) }
                ?.also { logoCache[key] = it }
        } catch (_: Exception) {
            null
        }
    }
    return bmp
}

/**
 * The real LastStats logo (not a drawing of it): the Google theme logo that matches the app,
 * or [key] when given. Transparent around the mark, so it sits on any background.
 */
@Composable
fun AppMark(size: Dp, modifier: Modifier = Modifier, key: String? = null, tint: Color? = null) {
    val k = key ?: logoKeyFor(MaterialTheme.colorScheme.primary)
    val bmp = rememberLogo(k)
    Box(modifier.size(size)) {
        if (bmp != null) {
            Image(
                bmp, contentDescription = "LastStats", modifier = Modifier.size(size),
                // One colour: the shape of the real logo filled with [tint]
                colorFilter = tint?.let { androidx.compose.ui.graphics.ColorFilter.tint(it) },
            )
        }
    }
}
