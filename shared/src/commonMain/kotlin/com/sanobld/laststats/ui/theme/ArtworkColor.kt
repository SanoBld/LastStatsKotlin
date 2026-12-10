package com.sanobld.laststats.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.IoDispatcher
import com.sanobld.laststats.core.decodeImageBitmap
import com.sanobld.laststats.data.local.OfflineImageCache
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState
import kotlinx.coroutines.withContext

/**
 * Main colour of a cover, as Material You picks a wallpaper colour: the hue that covers the
 * most colourful pixels wins (grey, black and white pixels are ignored).
 */
object ArtworkColor {
    /** Seed returned for a black and white picture. */
    val NeutralSeed = Color(0xFF808080)
    private val cache = HashMap<String, Color?>()

    suspend fun seedOf(url: String): Color? {
        if (url.isBlank()) return null
        cache[url]?.let { return it }
        if (cache.containsKey(url)) return null
        val color = try {
            val bytes = OfflineImageCache.bytesFor(url) ?: return null
            withContext(IoDispatcher) { decodeImageBitmap(bytes, 64)?.let { seedOf(it) } }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        cache[url] = color
        return color
    }

    fun seedOf(bmp: ImageBitmap): Color? {
        val w = bmp.width
        val h = bmp.height
        if (w <= 0 || h <= 0) return null
        val px = IntArray(w * h)
        bmp.readPixels(px)
        val weight = DoubleArray(36)
        val best = IntArray(36)
        val bestChroma = DoubleArray(36)
        var opaque = 0
        var colourful = 0
        for (argb in px) {
            if ((argb ushr 24) < 128) continue
            opaque++
            val hct = Hct.fromInt(argb)
            if (hct.chroma < 12.0 || hct.tone < 12.0 || hct.tone > 92.0) continue
            colourful++
            val bin = ((hct.hue / 10.0).toInt()).coerceIn(0, 35)
            // Colourful pixels count more, like Material's own scoring
            weight[bin] += hct.chroma
            if (hct.chroma > bestChroma[bin]) {
                bestChroma[bin] = hct.chroma
                best[bin] = argb
            }
        }
        var top = -1
        var topW = 0.0
        for (i in 0 until 36) {
            // Neighbour bins help: a hue split on a bin edge still wins
            val wsum = weight[i] + 0.5 * (weight[(i + 35) % 36] + weight[(i + 1) % 36])
            if (wsum > topW) {
                topW = wsum
                top = i
            }
        }
        if (opaque == 0) return null
        // A black and white picture (or nearly): the page goes grey too, instead of falling back to
        // the app's accent. A grey seed gives Material's grey scheme (see buildAppScheme).
        if (top < 0 || topW < 60.0 || colourful * 100 < opaque * 4) return NeutralSeed
        return Color(best[top])
    }
}

/**
 * Wraps a detail page in a colour scheme made from its cover when the option
 * "Colours from the artwork" is on; otherwise the app's own scheme.
 */
@Composable
fun ArtworkThemed(imageUrl: String, content: @Composable () -> Unit) {
    val settings = AppContainer.instance.settings
    val on by settings.collectAsState(Prefs.artworkColorTheme)
    val harmony by settings.collectAsState(Prefs.colorHarmony)
    val oled by settings.collectAsState(Prefs.oledMode)
    val base = MaterialTheme.colorScheme
    val seed by produceState<Color?>(null, imageUrl, on) {
        value = if (on) ArtworkColor.seedOf(imageUrl) else null
    }
    val s = seed
    if (!on || s == null) {
        content()
        return
    }
    val dark = base.surface.toArgb().let { Hct.fromInt(it).tone < 50.0 }
    val built = androidx.compose.runtime.remember(s, dark, harmony, oled) {
        val sc = buildAppScheme(s, dark, harmony)
        if (dark && oled) applyOled(sc, harmony) else sc
    }
    // Fades from the app colours to the cover colours
    var started by androidx.compose.runtime.remember(built) { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(built) { started = true }
    val k by androidx.compose.animation.core.animateFloatAsState(
        if (started) 1f else 0f, androidx.compose.animation.core.tween(600), label = "artK",
    )
    val shown = lerpScheme(base, built, k)
    MaterialTheme(colorScheme = shown, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        // Text without its own colour follows the page colours, not the app's (no blue text left)
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides shown.onSurface,
            content = content,
        )
    }
}
