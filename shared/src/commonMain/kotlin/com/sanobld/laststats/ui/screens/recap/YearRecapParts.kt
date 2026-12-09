package com.sanobld.laststats.ui.screens.recap

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.fmtFull
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.model.RankedEntry
import com.sanobld.laststats.data.model.YearRecapData
import com.sanobld.laststats.data.remote.ImageService
import com.sanobld.laststats.data.remote.MotionArtworkService
import com.sanobld.laststats.ui.components.MotionArtworkVideo
import com.sanobld.laststats.ui.components.ShareBlob
import com.sanobld.laststats.ui.components.ShareLabel
import com.sanobld.laststats.ui.components.ShareMark
import com.sanobld.laststats.ui.components.ShareRank
import com.sanobld.laststats.ui.components.ShareTile
import com.sanobld.laststats.ui.components.M3ShapedBox
import com.sanobld.laststats.ui.components.shareSolidColor
import com.sanobld.laststats.ui.screens.detail.FillImage
import com.sanobld.laststats.ui.theme.LocalBlurEnabled
import com.sanobld.laststats.ui.theme.M3BlurText
import com.sanobld.laststats.ui.theme.LocalReducedMotion
import com.sanobld.laststats.ui.theme.softBlur
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import androidx.compose.runtime.collectAsState as collectFlowAsState

/** True while a slide is drawn for sharing: every animation jumps to its end. */
internal val LocalYrInstant = staticCompositionLocalOf { false }

/** Height of the room a slide gets in a shared picture, or null on screen. Big drawings fit it instead of the width. */
internal val LocalYrShareRoom = staticCompositionLocalOf<androidx.compose.ui.unit.Dp?> { null }

/** Text colour of the #1 slides (white on a cover, the theme colour otherwise). */
internal val LocalYrFg = staticCompositionLocalOf { Color.White }

/** Cover behind the slides. */
internal enum class YrBg {
    Full, Band, None;

    val key: String get() = name.lowercase()

    companion object {
        fun from(value: String, fallback: YrBg): YrBg = entries.firstOrNull { it.key == value } ?: fallback
    }
}

/** What to show or play for a slide. [type] is artists, tracks or albums. */
internal data class PvReq(val type: String, val name: String, val artist: String) {
    companion object {
        fun of(type: String, r: RankedEntry) = PvReq(type, r.name, r.artist)
    }
}

internal data class PvRes(val url: String, val title: String, val cover: String = "")

/** One slide of the story: [bg] is its cover, [preview] is the song to play, [content] is the slide itself. */
internal class YrSlideDef(
    val hero: Boolean,
    val bg: PvReq?,
    val preview: PvReq?,
    val content: @Composable () -> Unit,
    /** True when the slide is played with (card packs): taps do not change the slide. */
    val interactive: Boolean = false,
    /** False while the slide has nothing worth sharing (the friend comparison before a friend is picked). */
    val shareable: () -> Boolean = { true },
)

internal fun yrSoft(s: ColorScheme): Color = lerp(s.onPrimaryContainer, s.primary, 0.55f)

internal fun yrFmt(n: Int): String = fmtFull(n)

private val EaseOutCubic = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f)
private val EaseOutBack = CubicBezierEasing(0.175f, 0.885f, 0.32f, 1.275f)

private fun typeIcon(type: String) = when (type) {
    "artists" -> Icons.Rounded.Person
    "albums" -> Icons.Rounded.Album
    else -> Icons.Rounded.MusicNote
}

/** Address of the picture of an item, through the same chain as the rest of the app. */
/** Picture links found for the story (kept while the app runs: the slides show them at once). */
internal object YrUrls {
    val map = HashMap<String, String>()
    fun key(type: String, name: String, artist: String) = "$type|$name|$artist"
}

/** Finds the picture of an item and puts it on disk and in memory, so the slide shows it at once. */
internal suspend fun yrPrefetchImage(q: PvReq) = yrPrefetchUrl(yrResolveUrl(q.type, q.name, q.artist))

/** Same for a picture whose address is already known (profile pictures). */
internal suspend fun yrPrefetchUrl(url: String) {
    if (url.isEmpty() || com.sanobld.laststats.ui.components.ImageMemory.closest(url, 0) != null) return
    try {
        val bytes = com.sanobld.laststats.data.local.OfflineImageCache.bytesFor(url) ?: return
        val bmp = kotlinx.coroutines.withContext(com.sanobld.laststats.core.IoDispatcher) {
            com.sanobld.laststats.core.decodeImageBitmap(bytes, 360)
        } ?: return
        com.sanobld.laststats.ui.components.ImageMemory.put(url, 360, bmp)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
    }
}

internal suspend fun yrResolveUrl(type: String, name: String, artist: String): String = YrUrls.map[YrUrls.key(type, name, artist)] ?: yrResolveUrlNet(type, name, artist).also {
    if (it.isNotEmpty()) YrUrls.map[YrUrls.key(type, name, artist)] = it
}

private suspend fun yrResolveUrlNet(type: String, name: String, artist: String): String = try {
    val url = when (type) {
        "artists" -> ImageService.resolveArtist(name, null)
        "albums" -> ImageService.resolveAlbum(name, artist, null)
        else -> ImageService.resolveTrack(name, artist, null)
    }
    // No cover for this song or album: the artist's picture, so a slide is never left without a picture
    if (url.isEmpty() && type != "artists" && artist.isNotEmpty()) ImageService.resolveArtist(artist, null) else url
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    ""
}

// ── Animations ───────────────────────────────────────────────────────────────

/** Fade, rise and grow after a delay. [pop] adds an overshoot (the reveal of a #1). */
@Composable
internal fun YrReveal(delayMs: Int = 0, pop: Boolean = false, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val skip = LocalYrInstant.current || LocalReducedMotion.current
    val blurOn = LocalBlurEnabled.current
    val p = remember { Animatable(if (skip) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (p.value < 1f) {
            delay(delayMs.toLong())
            p.animateTo(1f, tween(if (pop) 750 else 520, easing = androidx.compose.animation.core.LinearEasing))
        }
    }
    Box(
        modifier.graphicsLayer {
            val v = p.value
            alpha = (v / 0.6f).coerceIn(0f, 1f)
            val k = if (pop) EaseOutBack.transform(v) else EaseOutCubic.transform(v)
            val start = if (pop) 0.5f else 0.94f
            val sc = start + (1f - start) * k
            scaleX = sc
            scaleY = sc
            translationY = size.height * 0.25f * (1f - EaseOutCubic.transform(v))
            if (blurOn && v < 1f) softBlur(8.dp.toPx() * (1f - v))
        },
    ) { content() }
}

/** Headline that appears letter by letter. */
@Composable
internal fun YrBlurTitle(text: String, style: TextStyle, delayMs: Int = 0, modifier: Modifier = Modifier) {
    val skip = LocalYrInstant.current
    val p = remember(text) { Animatable(if (skip) 1f else 0f) }
    LaunchedEffect(text) {
        if (p.value < 1f) {
            delay(delayMs.toLong())
            p.animateTo(1f, tween(500 + text.length.coerceIn(1, 40) * 28, easing = androidx.compose.animation.core.LinearEasing))
        }
    }
    M3BlurText(text, { p.value }, modifier, style)
}

/** A number that counts up from 0 after a delay. */
@Composable
internal fun YrCountUp(
    value: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    delayMs: Int = 0,
    durationMs: Int = 1200,
    fmt: (Int) -> String = ::yrFmt,
) {
    val skip = LocalYrInstant.current || LocalReducedMotion.current
    val p = remember(value) { Animatable(if (skip) 1f else 0f) }
    LaunchedEffect(value) {
        if (p.value < 1f) {
            delay(delayMs.toLong())
            p.animateTo(1f, tween(durationMs, easing = androidx.compose.animation.core.LinearEasing))
        }
    }
    val shown = (value * EaseOutCubic.transform(p.value)).toInt().let { if (p.value >= 1f) value else it }
    Text(fmt(shown), modifier = modifier, textAlign = TextAlign.Center, style = style)
}

// ── Slide frames ─────────────────────────────────────────────────────────────

/** One story slide: a centred column that fades in. */
@Composable
internal fun YrSlide(content: @Composable ColumnScope.() -> Unit) {
    if (LocalYrInstant.current) {
        // Shared picture: the slide fills the room of the card, centred (no empty band at the top)
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
        return
    }
    val blurOn = LocalBlurEnabled.current
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(450, easing = EaseOutCubic)) }
    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer {
            val v = p.value
            alpha = v
            translationY = 24.dp.toPx() * (1f - v)
            if (blurOn && v < 1f) softBlur(6.dp.toPx() * (1f - v))
        },
    ) {
        val minH = (maxHeight - 40.dp).coerceAtLeast(0.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 28.dp, top = 12.dp, end = 28.dp, bottom = 28.dp)
                .heightIn(min = minH),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

/** Content of a #1 slide (the page draws the cover behind it): the name big in the middle, a list at the bottom. */
@Composable
internal fun YrHeroSlide(center: @Composable ColumnScope.() -> Unit, bottom: (@Composable () -> Unit)? = null) {
    if (LocalYrInstant.current) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            center()
            if (bottom != null) {
                Spacer(Modifier.height(22.dp))
                bottom()
            }
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = center,
            )
        }
        Box(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 78.dp)) {
            if (bottom != null) bottom()
        }
    }
}

// ── Pictures ─────────────────────────────────────────────────────────────────

/** Artwork of an item. The shape follows the app setting unless [shapeIndex] is given. */
@Composable
internal fun YrImg(name: String, artist: String, type: String, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier, shapeIndex: Int? = null) {
    val scheme = MaterialTheme.colorScheme
    val wait = com.sanobld.laststats.ui.components.LocalShareWait.current
    // A link found while the story was loading shows at once (no wait, no flash)
    val url by produceState(YrUrls.map[YrUrls.key(type, name, artist)] ?: "", name, artist, type) {
        if (value.isNotEmpty()) return@produceState
        wait?.begin()
        try {
            value = yrResolveUrl(type, name, artist)
        } finally {
            wait?.end()
        }
    }
    M3ShapedBox(modifier, seed = name, shapeIndex = shapeIndex, size = size) {
        FillImage(url, (size.value * 3).toInt().coerceAtLeast(96), Modifier.size(size)) {
            Box(Modifier.size(size).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(typeIcon(type), null, tint = yrSoft(scheme), modifier = Modifier.size(size * 0.5f))
            }
        }
    }
}

/** Round (or shaped) profile picture with a coloured initial while loading. */
@Composable
internal fun YrAvatar(url: String, label: String, size: androidx.compose.ui.unit.Dp) {
    val s = MaterialTheme.colorScheme
    M3ShapedBox(seed = label, size = size) {
        FillImage(url, (size.value * 3).toInt().coerceAtLeast(96), Modifier.size(size)) {
            Box(Modifier.size(size).background(s.primaryContainer), contentAlignment = Alignment.Center) {
                Text(
                    if (label.isEmpty()) "?" else label.take(1).uppercase(),
                    color = s.onPrimaryContainer, fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

/** Profile picture in a plain circle (no Material shape), with the first letter when missing. */
@Composable
internal fun YrAvatarCircle(url: String, label: String, size: androidx.compose.ui.unit.Dp) {
    val s = MaterialTheme.colorScheme
    Box(Modifier.size(size).clip(androidx.compose.foundation.shape.CircleShape)) {
        FillImage(url, (size.value * 3).toInt().coerceAtLeast(96), Modifier.size(size)) {
            Box(Modifier.size(size).background(s.primaryContainer), contentAlignment = Alignment.Center) {
                Text(
                    if (label.isEmpty()) "?" else label.take(1).uppercase(),
                    color = s.onPrimaryContainer, fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
private fun CoverImage(url: String, modifier: Modifier, fallback: @Composable () -> Unit) {
    val still = LocalYrInstant.current || com.sanobld.laststats.ui.theme.LocalCapture.current
    val a = remember(url) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(url) { if (!still) a.animateTo(1f, tween(500)) }
    Box(modifier.graphicsLayer { alpha = a.value }) {
        FillImage(url, 1600, Modifier.fillMaxSize(), fallback)
    }
}

/** Cover behind the whole page: full screen with a dark veil (and the animated cover when allowed), or a band at the top. */
@Composable
internal fun YrBackdrop(req: PvReq, band: Boolean) {
    val s = MaterialTheme.colorScheme
    val container = AppContainer.instance
    val motionPref by container.settings.collectAsState(Prefs.motionArtwork)
    val eco by container.state.ecoModeActive.collectFlowAsState()
    val instant = LocalYrInstant.current
    val url by produceState("", req) { value = yrResolveUrl(req.type, req.name, req.artist) }
    var video by remember(req) { mutableStateOf<String?>(null) }
    var videoFailed by remember(req) { mutableStateOf(false) }
    val motionWanted = !band && !instant && motionPref && !eco && MotionArtworkService.supported

    LaunchedEffect(req, motionWanted) {
        if (!motionWanted) return@LaunchedEffect
        try {
            video = when {
                req.type == "artists" -> MotionArtworkService.findArtist(req.name)
                req.artist.isEmpty() -> null
                else -> MotionArtworkService.find(
                    artist = req.artist,
                    album = if (req.type == "albums") req.name else "",
                    track = if (req.type == "tracks") req.name else "",
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The still cover stays.
        }
    }

    val fallback: @Composable () -> Unit = {
        if (band) Spacer(Modifier.size(0.dp))
        else Box(Modifier.fillMaxSize().background(s.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(typeIcon(req.type), null, tint = yrSoft(s), modifier = Modifier.size(96.dp))
        }
    }

    if (band) {
        val h = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 210.dp
        Box(Modifier.fillMaxWidth().height(h)) {
            if (url.isNotEmpty()) {
                CoverImage(
                    url,
                    Modifier.fillMaxSize().fadeBottom(0xF2),
                    fallback,
                )
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x80000000), Color.Transparent))))
        }
        return
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (url.isNotEmpty()) CoverImage(url, Modifier.fillMaxSize(), fallback) else fallback()
        val v = video
        if (v != null && !videoFailed && motionWanted) {
            MotionArtworkVideo(v, Modifier.fillMaxSize(), onFailed = { videoFailed = true })
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Color(0x73000000), 0.5f to Color(0x8C000000), 1f to Color(0xD6000000)),
            ),
        )
    }
}

/** Fades the bottom of a picture out (alpha [top] at the top, 0 at the bottom). */
internal fun Modifier.fadeBottom(top: Int): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(listOf(Color(top shl 24), Color.Transparent)),
            blendMode = BlendMode.DstIn,
        )
    }

/** Cover painted by the share card: full poster or a band at the top that fades into the card colour. */
@Composable
internal fun YrCardCover(req: PvReq, full: Boolean, bandHeight: androidx.compose.ui.unit.Dp) {
    val url by produceState("", req) { value = yrResolveUrl(req.type, req.name, req.artist) }
    if (url.isEmpty()) return
    if (full) {
        Box(Modifier.requiredSize(360.dp, 640.dp)) {
            FillImage(url, 1600, Modifier.fillMaxSize()) { }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to Color(0x66000000), 0.5f to Color(0x8C000000), 1f to Color(0xD6000000)),
                ),
            )
        }
        return
    }
    Box(Modifier.fillMaxWidth().height(bandHeight)) {
        Box(Modifier.fillMaxSize().fadeBottom(0xE6).clipToBounds(), contentAlignment = Alignment.Center) {
            FillImage(url, 1200, Modifier.requiredSize(360.dp, 360.dp)) { }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x73000000), Color.Transparent))))
    }
}

// ── Share card ───────────────────────────────────────────────────────────────

/** One line of text that gets smaller until it fits. */
@Composable
private fun FitLine(text: String, color: Color, maxSize: Float, weight: FontWeight, modifier: Modifier = Modifier, center: Boolean = false) {
    val measurer = rememberTextMeasurer()
    val base = LocalTextStyle.current
    BoxWithConstraints(modifier, contentAlignment = if (center) Alignment.Center else Alignment.TopStart) {
        val maxPx = constraints.maxWidth
        val size = remember(text, maxPx, base) {
            var sz = maxSize
            while (sz > 8f) {
                val w = measurer.measure(AnnotatedString(text), base.copy(fontSize = sz.sp, fontWeight = weight), maxLines = 1, softWrap = false).size.width
                if (w <= maxPx) break
                sz -= 0.5f
            }
            sz
        }
        Text(text, color = color, fontSize = size.sp, fontWeight = weight, maxLines = 1, softWrap = false, lineHeight = (size * 1.1f).sp)
    }
}

/** Portrait card of 360 x 640 dp, drawn into a PNG by the share button. */
@Composable
internal fun YrShareCard(
    year: Int,
    username: String,
    data: YearRecapData,
    hours: Int,
    photo: ImageBitmap?,
    photoDark: Boolean,
    cover: PvReq?,
    heroCover: Boolean,
    slide: (@Composable () -> Unit)?,
    /** Which card: "summary", "artists", "tracks", "albums" or "profile". */
    kind: String = "summary",
) {
    val scheme = MaterialTheme.colorScheme
    val settings = AppContainer.instance.settings
    val displayName = settings.get(Prefs.displayName).trim().ifEmpty { username }
    val single = slide != null
    val band = if (single) 170.dp else 118.dp
    val onCover = cover != null
    val photoBand = photo != null && single
    val c1 = if (onCover) Color.White else if (!photoBand) yrSoft(scheme) else if (photoDark) Color.White else Color(0xFF111111)
    val c2 = if (onCover) Color.White else if (!photoBand) scheme.onSurface else if (photoDark) Color.White else Color(0xFF111111)

    Box(Modifier.size(360.dp, 640.dp).clip(RoundedCornerShape(28.dp)).background(shareSolidColor(scheme))) {
        if (cover != null) {
            Box(Modifier.align(Alignment.TopStart).fillMaxWidth().height(if (heroCover) 640.dp else band)) {
                YrCardCover(cover, heroCover, band)
            }
        }
        if (photo != null && single) {
            Box(Modifier.align(Alignment.TopStart).fillMaxWidth().height(band)) {
                Box(Modifier.fillMaxSize().fadeBottom(0xE6).clipToBounds(), contentAlignment = Alignment.Center) {
                    Image(photo, null, Modifier.requiredSize(360.dp, 360.dp), contentScale = ContentScale.Crop)
                }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x73000000), Color.Transparent))))
            }
        }
        if (photo == null && !heroCover) {
            ShareBlob(200.dp, scheme.primary.copy(alpha = 0.10f), Modifier.align(Alignment.TopEnd).offset(x = 60.dp, y = (-60).dp))
            ShareBlob(170.dp, scheme.tertiary.copy(alpha = 0.08f), Modifier.align(Alignment.BottomStart).offset(x = (-80).dp, y = (-90).dp), lobes = 12)
        }
        if (!heroCover) {
            ShareBlob(190.dp, scheme.secondary.copy(alpha = 0.09f), Modifier.align(Alignment.TopEnd).offset(x = 75.dp, y = 250.dp), lobes = 6, amplitude = 0.14f)
            ShareBlob(240.dp, scheme.primary.copy(alpha = 0.08f), Modifier.align(Alignment.BottomEnd).offset(x = 55.dp, y = 80.dp), lobes = 10, amplitude = 0.09f)
        }
        if (single && !heroCover) {
            ShareBlob(125.dp, scheme.primary.copy(alpha = 0.07f), Modifier.align(Alignment.TopStart).offset(x = (-45).dp, y = 205.dp), lobes = 8, amplitude = 0.10f)
            ShareBlob(90.dp, scheme.tertiary.copy(alpha = 0.07f), Modifier.align(Alignment.TopStart).offset(x = 150.dp, y = 430.dp), lobes = 5, amplitude = 0.20f)
            ShareBlob(60.dp, scheme.secondary.copy(alpha = 0.07f), Modifier.align(Alignment.TopStart).offset(x = 110.dp, y = 120.dp), lobes = 7, amplitude = 0.16f)
        }
        val markColor = if (heroCover) Color.White.copy(alpha = 0.8f) else yrSoft(scheme).copy(alpha = 0.7f)
        Box(
            Modifier.fillMaxSize().padding(start = 14.dp, top = if (single) 22.dp else 30.dp, end = 14.dp, bottom = if (single) 10.dp else 8.dp),
        ) {
            if (single) {
                // Header, then the slide fills all the room left (it is laid out at the full width and
                // made smaller only if it is still too tall), then the logo
                Column(Modifier.width(332.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(4.dp))
                    ShareHeader(displayName, tx("yr_intro_h", mapOf("year" to "$year")), c1, c2, 22f)
                    Spacer(Modifier.height(8.dp))
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val room = maxHeight
                        androidx.compose.runtime.CompositionLocalProvider(LocalYrShareRoom provides room) {
                            com.sanobld.laststats.ui.components.ShareFit(Modifier.fillMaxSize(), fill = true) { slide?.invoke() }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.width(332.dp), contentAlignment = Alignment.Center) { ShareMark(markColor) }
                }
            } else if (kind == "artists" || kind == "tracks" || kind == "albums") {
                ShareTopCard(kind, displayName, year, data, c1, c2, markColor, onCover)
            } else if (kind == "profile") {
                ShareProfileCard(displayName, username, year, data, hours, photo, c1, c2, markColor)
            } else {
                // Summary like a Wrapped card: a square picture, then two columns of tops, then the numbers
                Column(Modifier.width(332.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ShareCardHeader(displayName, tx("yr_intro_h", mapOf("year" to "$year")), c1, c2)
                    Spacer(Modifier.height(12.dp))
                    val top = data.artists.firstOrNull()
                    // The picture takes the image shape of the app (your photo, or the #1 artist)
                    if (photo != null && cover == null) {
                        com.sanobld.laststats.ui.components.M3ShapedBox(seed = username, size = 172.dp) {
                            Image(photo, null, Modifier.size(172.dp), contentScale = ContentScale.Crop)
                        }
                    } else if (top != null) {
                        YrImg(top.name, "", "artists", 172.dp)
                    }
                    Spacer(Modifier.height(16.dp))
                    // Same rounded tiles as the profile and top cards, so every share card looks like one family
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShareTop5(tx("yr_top_artists"), data.artists.map { it.name }, Modifier.weight(1f))
                        ShareTop5(tx("yr_top_tracks"), data.tracks.map { it.name }, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShareFact(tx("yr_scrobbles"), yrFmt(data.total), Modifier.weight(1f))
                        ShareFact(tx("yr_card_hours").replace(Regex("\\s*[\\(（][^\\)）]*[\\)）]"), ""), yrFmt(hours), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShareFact(tx("yr_top_albums"), data.albums.firstOrNull()?.name ?: "—", Modifier.weight(1f), small = true)
                        ShareFact(tx("yr_card_streak"), "${data.longestStreak}", Modifier.weight(1f))
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ShareMark(markColor) }
                }
            }
        }
    }
}

/** Same header on every share card: the name small, the title big, centred. */
@Composable
private fun ShareCardHeader(displayName: String, title: String, c1: Color, c2: Color) {
    Text(displayName, color = c1, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
    Spacer(Modifier.height(2.dp))
    FitLine(title, c2, 22f, FontWeight.Black, Modifier.fillMaxWidth().height(26.dp), center = true)
}

/** Names on the share cards: the text colour pulled towards the accent colour. */
@Composable
private fun shareName(): Color {
    val sc = MaterialTheme.colorScheme
    return androidx.compose.ui.graphics.lerp(sc.onSurface, sc.primary, 0.55f)
}

/** Big #1 of a category, then #2 to #5 with their pictures and plays. */
@Composable
private fun ShareTopCard(kind: String, displayName: String, year: Int, data: YearRecapData, c1: Color, c2: Color, markColor: Color, onCover: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val list = when (kind) {
        "tracks" -> data.tracks
        "albums" -> data.albums
        else -> data.artists
    }.take(5)
    val title = when (kind) {
        "tracks" -> tx("yr_top_tracks")
        "albums" -> tx("yr_top_albums")
        else -> tx("yr_top_artists")
    }
    Column(Modifier.width(332.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ShareCardHeader(displayName, "$title · $year", c1, c2)
        Spacer(Modifier.height(if (onCover) 26.dp else 12.dp))
        val first = list.firstOrNull()
        if (first != null) {
            YrImg(first.name, first.artist, kind, 146.dp, shapeIndex = 0)
            Spacer(Modifier.height(8.dp))
            Text(
                first.name, color = scheme.primary, fontSize = 21.sp, fontWeight = FontWeight.Black,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            )
            val sub = listOfNotNull(first.artist.takeIf { kind != "artists" && it.isNotEmpty() }, "${yrFmt(first.count)} ${tx("yr_plays_short")}")
            Text(sub.joinToString(" · "), color = yrSoft(scheme), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        list.drop(1).forEachIndexed { i, e -> ShareRankRow(i + 2, e, kind) }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ShareMark(markColor) }
    }
}

/** One ranked line of a share card: rank, picture, name (accent tint), artist, plays. All rows the same height. */
@Composable
private fun ShareRankRow(rank: Int, e: RankedEntry, kind: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).height(56.dp).clip(RoundedCornerShape(18.dp))
            .background(scheme.primaryContainer.copy(alpha = 0.55f)).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$rank", color = scheme.primary, fontSize = 19.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
        Spacer(Modifier.width(6.dp))
        YrImg(e.name, e.artist, kind, 40.dp, shapeIndex = rank)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(e.name, color = shareName(), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
            if (kind != "artists" && e.artist.isNotEmpty()) {
                Text(e.artist, color = yrSoft(scheme), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, lineHeight = 15.sp)
            }
        }
        Text(yrFmt(e.count), color = scheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Black)
    }
}

/**
 * The person: a big picture with the name on it, the numbers of the year in tiles,
 * then the #1 artist and #1 song.
 */
@Composable
private fun ShareProfileCard(displayName: String, username: String, year: Int, data: YearRecapData, hours: Int, photo: ImageBitmap?, c1: Color, c2: Color, markColor: Color) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.width(332.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ShareCardHeader(displayName, tx("yr_intro_h", mapOf("year" to "$year")), c1, c2)
        Spacer(Modifier.height(12.dp))
        // Picture with the name on a dark fade
        Box(Modifier.fillMaxWidth().height(196.dp).clip(RoundedCornerShape(30.dp)).background(scheme.primaryContainer)) {
            if (photo != null) {
                Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                data.artists.firstOrNull()?.let { YrImg(it.name, "", "artists", 332.dp, Modifier.fillMaxSize(), shapeIndex = 0) }
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xB3000000))))
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                Text(displayName, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, lineHeight = 28.sp)
                Text("@$username", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        Spacer(Modifier.height(12.dp))
        val facts = listOf(
            tx("yr_scrobbles") to yrFmt(data.total),
            tx("yr_card_hours").replace(Regex("\\s*[\\(（][^\\)）]*[\\)）]"), "") to yrFmt(hours),
            tx("yr_card_days") to yrFmt(data.activeDays),
            tx("yr_card_streak") to yrFmt(data.longestStreak),
            tx("yr_card_artists") to yrFmt(data.uniqueArtists),
            tx("yr_card_tracks") to yrFmt(data.uniqueTracks),
        )
        facts.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (label, value) -> ShareStatTile(label, value, Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        data.artists.firstOrNull()?.let { ShareRankRow(1, it, "artists") }
        data.tracks.firstOrNull()?.let { ShareRankRow(1, it, "tracks") }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ShareMark(markColor) }
    }
}

/** One top-5 tile of the summary card: a small label, then the rank and the name of each line. */
@Composable
private fun ShareTop5(label: String, names: List<String>, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(scheme.primaryContainer.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, color = yrSoft(scheme), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        names.take(5).forEachIndexed { i, n ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", color = scheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(14.dp), lineHeight = 17.sp)
                Text(
                    n, color = shareName(), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp,
                )
            }
        }
    }
}

/** A number (or a name) with its label, in a rounded tile. The same tile is used by the profile card. */
@Composable
private fun ShareStatTile(label: String, value: String, modifier: Modifier, small: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.height(62.dp).clip(RoundedCornerShape(18.dp)).background(scheme.primaryContainer.copy(alpha = 0.55f))
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(
            value, color = scheme.primary, fontSize = if (small) 15.sp else 21.sp, fontWeight = FontWeight.Black,
            maxLines = 1, overflow = TextOverflow.Ellipsis, lineHeight = if (small) 18.sp else 23.sp,
        )
        Text(label, color = yrSoft(scheme), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** A labelled number (or name) of the summary card. */
@Composable
private fun ShareFact(label: String, value: String, modifier: Modifier, small: Boolean = false) =
    ShareStatTile(label, value, modifier, small)

@Composable
private fun ShareHeader(name: String, title: String, c1: Color, c2: Color, size: Float) {
    // Centred, like the rest of the shared pictures
    Column(Modifier.width(332.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, color = c1, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        FitLine(title, c2, size, FontWeight.Black, Modifier.fillMaxWidth().height(26.dp), center = true)
    }
}

@Composable
private fun ShareList(title: String, items: List<RankedEntry>, type: String) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        ShareLabel(title)
        Spacer(Modifier.height(4.dp))
        items.take(3).forEachIndexed { i, e ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                ShareRank(i + 1, size = 22.dp)
                Spacer(Modifier.width(8.dp))
                YrImg(e.name, e.artist, type, 34.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = scheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    val plays = tx("yr_plays", mapOf("n" to yrFmt(e.count)))
                    Text(
                        if (e.artist.isNotEmpty()) "${e.artist} · $plays" else plays,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, color = yrSoft(scheme), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
