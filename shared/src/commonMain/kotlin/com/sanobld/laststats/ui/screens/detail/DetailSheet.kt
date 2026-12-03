package com.sanobld.laststats.ui.screens.detail

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.encodePng
import com.sanobld.laststats.core.fmtCompact
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.domain.AchievementsEngine
import com.sanobld.laststats.system.AppShare
import com.sanobld.laststats.ui.components.M3ActionRow
import com.sanobld.laststats.ui.components.M3Corners
import com.sanobld.laststats.ui.components.M3PillButton
import com.sanobld.laststats.ui.components.M3TonalButton
import com.sanobld.laststats.ui.components.MotionArtworkVideo
import com.sanobld.laststats.ui.components.NetImageState
import com.sanobld.laststats.ui.components.ShareCardFrame
import com.sanobld.laststats.ui.components.Tilt3DCard
import com.sanobld.laststats.ui.components.rememberNetImage
import com.sanobld.laststats.ui.components.rememberResolvedImage
import com.sanobld.laststats.ui.navigation.DetailLauncher
import com.sanobld.laststats.ui.navigation.NavController
import com.sanobld.laststats.ui.theme.m3Clickable
import kotlinx.coroutines.delay

/** Sets the opener of [DetailLauncher] so every list in the app can open a detail page. */
@Composable
fun InstallDetailOpener(nav: NavController) {
    DisposableEffect(nav) {
        DetailLauncher.opener = { type, name, artist ->
            nav.push("detail:$type:$name:$artist") { DetailPage(type, name, artist, it) }
        }
        onDispose { DetailLauncher.opener = null }
    }
}

private fun typeLabel(type: String): String = when (type) {
    "artists" -> tx("ds_type_artist")
    "albums" -> tx("ds_type_album")
    else -> tx("ds_type_track")
}

/** The picture of the page, cropped to fill. Shows [fallback] while loading or when it fails. */
@Composable
internal fun FillImage(url: String, maxPx: Int, modifier: Modifier, fallback: @Composable () -> Unit) {
    val state = rememberNetImage(url, maxPx)
    if (state is NetImageState.Ready) {
        Image(state.bitmap, null, modifier, contentScale = ContentScale.Crop)
    } else {
        fallback()
    }
}

@Composable
internal fun GradientFallback(modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    Box(modifier.background(Brush.verticalGradient(listOf(s.primaryContainer, s.tertiaryContainer.copy(alpha = 0.6f)))))
}

/** Full page for an artist, an album or a track. [type] is "artists", "albums" or "tracks". */
@Composable
fun DetailPage(type: String, name: String, artist: String, nav: NavController) {
    val settings = AppContainer.instance.settings
    val username by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val secret by settings.collectAsState(Prefs.secretKey)
    val sessionKey by settings.collectAsState(Prefs.sessionKey)
    val scope = rememberCoroutineScope()
    val service = remember(username, apiKey, secret, sessionKey) { LastFmService(apiKey, username, secret, sessionKey) }
    val model = remember(type, name, artist, service) { DetailModel(type, name, artist, service, scope) }
    LaunchedEffect(model) { model.start() }
    DisposableEffect(model) { onDispose { model.releasePreview() } }
    LaunchedEffect(model.previewUrl) {
        if (model.previewUrl != null) {
            while (true) {
                model.pollPreview()
                // Fast while it plays (progress ring), slow when it is idle.
                delay(if (model.previewPlaying || model.previewBuffering) 200 else 1000)
            }
        }
    }
    // Another page on top, or the app hidden: the preview stops instead of playing in the background.
    val pageActive = com.sanobld.laststats.ui.theme.LocalPageActive.current
    val appVisible by com.sanobld.laststats.core.AppVisibility.visible.collectAsState()
    LaunchedEffect(pageActive, appVisible) {
        if ((!pageActive || !appVisible) && model.previewPlaying) model.togglePreview()
    }
    val image by rememberResolvedImage(type, name, model.artist, model.infoImage)
    val s = MaterialTheme.colorScheme
    val favorites = AppContainer.instance.state.favoritesEnabled

    BoxWithConstraints(Modifier.fillMaxSize().background(s.surface)) {
        val imgH: Dp = if (maxWidth > 700.dp) 320.dp else maxHeight * 0.44f
        val hasImage = image.isNotEmpty()
        Box(
            Modifier.fillMaxWidth().height(imgH + 200.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(
                            0.0f to Color.Black, 0.30f to Color(0xF2000000), 0.42f to Color(0xD9000000),
                            0.54f to Color(0xB0000000), 0.65f to Color(0x80000000), 0.76f to Color(0x52000000),
                            0.86f to Color(0x2B000000), 0.94f to Color(0x0F000000), 1.0f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            if (hasImage) FillImage(image, 1600, Modifier.fillMaxSize()) { GradientFallback(Modifier.fillMaxSize()) }
            else GradientFallback(Modifier.fillMaxSize())
            val motion = model.motionUrl
            if (hasImage && model.showMotion && motion != null) {
                MotionArtworkVideo(motion, Modifier.fillMaxSize(), onFailed = { model.motionUrl = null })
            }
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Spacer(
                Modifier.fillMaxWidth().height(imgH + 66.dp).then(
                    if (hasImage) {
                        Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            nav.push("viewer:$type:$name:$artist") { DetailViewerPage(model, image, it) }
                        }
                    } else Modifier,
                ),
            )
            Column(Modifier.padding(horizontal = 20.dp)) {
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(s.primary).padding(horizontal = 10.dp, vertical = 3.dp)) {
                    Text(typeLabel(type), color = s.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier.clip(RoundedCornerShape(topStart = 28.dp, topEnd = 12.dp, bottomEnd = 28.dp, bottomStart = 12.dp))
                        .background(s.surface.copy(alpha = if (hasImage) 0.78f else 0f))
                        .padding(horizontal = if (hasImage) 16.dp else 0.dp, vertical = if (hasImage) 10.dp else 0.dp),
                ) {
                    Text(
                        name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black,
                        maxLines = 3, overflow = TextOverflow.Ellipsis,
                    )
                    if (type != "artists" && artist.isNotEmpty()) {
                        Text(
                            artist, color = s.onSurfaceVariant, fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.m3Clickable({ DetailLauncher.open("artists", artist, "") }, shape = RoundedCornerShape(12.dp)),
                        )
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
            PeriodRow(model.period) { model.changePeriod(it) }
            StatsRow(model)
            val hasPlay = type == "tracks" && (model.previewUrl != null || model.previewLoading)
            LinksRow(model, leading = if (type == "tracks" && favorites && !hasPlay) ({ LoveButton(model, image) }) else null)
            if (hasPlay) {
                M3ActionRow(
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    circle = if (favorites) ({ LoveButton(model, image) }) else null,
                    pill = {
                        M3PillButton(
                            icon = if (model.previewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            busy = model.previewLoading || model.previewBuffering,
                            active = model.previewPlaying,
                            progress = model.previewFraction,
                            onTap = { model.togglePreview() },
                            tooltip = tx("ui_play_preview"),
                        )
                    },
                )
            }
            if (model.tags.isNotEmpty()) TagsRow(model.tags)
            if (model.bio.isNotEmpty()) BioCard(model)
            when (type) {
                "artists" -> ArtistSections(model)
                "albums" -> AlbumSections(model)
                else -> {
                    TrackExtra(model)
                    LyricsCard(model)
                }
            }
            ShoutboxCard(model)
            Spacer(Modifier.height(48.dp))
        }

        Row(Modifier.statusBarsPadding().padding(top = 8.dp, start = 12.dp)) {
            M3TonalButton(
                onClick = { nav.pop() }, width = 44.dp, height = 44.dp,
                radius = if (hasImage && model.motionChecked && model.motionUrl != null) M3Corners(22.dp, 6.dp, 6.dp, 22.dp) else M3Corners.all(22.dp),
                padding = androidx.compose.foundation.layout.PaddingValues(0.dp), color = s.secondaryContainer,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, tx("svc_back"), tint = s.onSecondaryContainer, modifier = Modifier.align(Alignment.Center).size(22.dp))
            }
            if (hasImage && model.motionUrl != null) {
                Spacer(Modifier.size(3.dp))
                M3TonalButton(
                    onClick = { model.showMotion = !model.showMotion }, width = 44.dp, height = 44.dp,
                    radius = M3Corners(6.dp, 22.dp, 22.dp, 6.dp),
                    padding = androidx.compose.foundation.layout.PaddingValues(0.dp), color = s.secondaryContainer,
                ) {
                    Icon(
                        if (model.showMotion) Icons.Rounded.Photo else Icons.Rounded.Videocam, null,
                        tint = s.onSecondaryContainer, modifier = Modifier.align(Alignment.Center).size(22.dp),
                    )
                }
            }
        }
    }
}

/** Full screen picture on a 3D card. The back of the card shows the plays. A button shares the card as a picture. */
@Composable
fun DetailViewerPage(model: DetailModel, image: String, nav: NavController) {
    val s = MaterialTheme.colorScheme
    var sharing by remember { mutableStateOf(false) }
    val tier = AchievementsEngine.tierForPlays(model.userPlays)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val w = (maxWidth - 48.dp).coerceAtMost(420.dp)
        val h = (maxHeight - 160.dp).coerceAtMost(w * 1.4f)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Tilt3DCard(
                front = { FillImage(image, 1600, Modifier.fillMaxSize()) { GradientFallback(Modifier.fillMaxSize()) } },
                back = {
                    Column(
                        Modifier.fillMaxSize().background(s.primaryContainer).padding(24.dp),
                        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(model.name, color = s.onPrimaryContainer, fontWeight = FontWeight.Black, fontSize = 24.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        if (model.type != "artists") Text(model.artist, color = s.onPrimaryContainer.copy(alpha = 0.8f), fontSize = 16.sp)
                        Spacer(Modifier.height(18.dp))
                        Text(
                            if (model.userPlays > 0) fmtCompact(model.userPlays.toLong()) else "—",
                            color = s.primary, fontWeight = FontWeight.Black, fontSize = 40.sp,
                        )
                        Text(L.detailUserPlays, color = s.onPrimaryContainer.copy(alpha = 0.8f), fontSize = 13.sp)
                    }
                },
                width = w, height = h, tier = tier,
            )
        }
        Row(Modifier.statusBarsPadding().padding(12.dp).align(Alignment.TopStart)) {
            M3TonalButton(
                onClick = { sharing = true }, width = 44.dp, height = 44.dp, radius = M3Corners(22.dp, 6.dp, 6.dp, 22.dp),
                padding = androidx.compose.foundation.layout.PaddingValues(0.dp), color = s.secondaryContainer,
            ) { Icon(Icons.Rounded.Share, null, tint = s.onSecondaryContainer, modifier = Modifier.align(Alignment.Center).size(22.dp)) }
            Spacer(Modifier.size(3.dp))
            M3TonalButton(
                onClick = { nav.pop() }, width = 44.dp, height = 44.dp, radius = M3Corners(6.dp, 22.dp, 22.dp, 6.dp),
                padding = androidx.compose.foundation.layout.PaddingValues(0.dp), color = s.secondaryContainer,
            ) { Icon(Icons.Rounded.Close, tx("svc_back"), tint = s.onSecondaryContainer, modifier = Modifier.align(Alignment.Center).size(22.dp)) }
        }
    }
    if (sharing) DetailShare(model, image) { sharing = false }
}

@Composable
private fun DetailShare(model: DetailModel, image: String, onDone: () -> Unit) {
    val layer = rememberGraphicsLayer()
    val width = 360.dp
    LaunchedEffect(Unit) {
        delay(1500)
        try {
            val bmp: ImageBitmap = layer.toImageBitmap()
            AppShare.shareBytes("laststats_${model.name.take(24).replace(' ', '_')}.png", encodePng(bmp), mime = "image/png")
        } catch (_: Exception) {
            // The picture could not be made: nothing to share.
        }
        onDone()
    }
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Box(
            Modifier.drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            },
        ) {
            ShareCardFrame(
                width = width, title = model.name, badge = typeLabel(model.type),
                footer = if (model.type == "artists") "" else model.artist,
            ) {
                Column {
                    FillImage(image, 1000, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(28.dp))) {
                        GradientFallback(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(28.dp)))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "${if (model.userPlays > 0) fmtCompact(model.userPlays.toLong()) else "—"} · ${L.detailUserPlays}",
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
