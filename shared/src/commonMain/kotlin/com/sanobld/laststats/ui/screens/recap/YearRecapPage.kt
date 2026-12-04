package com.sanobld.laststats.ui.screens.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropLandscape
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.encodePng
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.ScrobblesStore
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.model.Period
import com.sanobld.laststats.data.model.RankedEntry
import com.sanobld.laststats.data.model.Scrobble
import com.sanobld.laststats.data.model.YearFriends
import com.sanobld.laststats.data.model.YearRecapData
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.data.repository.ScrobblesRepository
import com.sanobld.laststats.domain.LibraryMerge
import com.sanobld.laststats.domain.RecapEngine
import com.sanobld.laststats.domain.YearFriendsLoader
import com.sanobld.laststats.system.AppShare
import com.sanobld.laststats.ui.components.M3Chip
import com.sanobld.laststats.ui.components.M3Corners
import com.sanobld.laststats.ui.components.M3LinearProgress
import com.sanobld.laststats.ui.components.M3Overlay
import com.sanobld.laststats.ui.components.M3Spinner
import com.sanobld.laststats.ui.components.M3TonalButton
import com.sanobld.laststats.ui.components.rememberNetImage
import com.sanobld.laststats.ui.components.NetImageState
import com.sanobld.laststats.ui.components.showM3Confetti
import com.sanobld.laststats.ui.navigation.NavController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.max
import kotlin.math.min

fun openYearRecap(nav: NavController) {
    nav.push("year_recap") { YearRecapPage(it) }
}

private sealed interface ShareJob {
    data object Summary : ShareJob
    class Slide(val index: Int) : ShareJob
}

/** The picture of the profile has this hash in its address when the person has no picture. */
private const val DEFAULT_AVATAR = "2a96cbd8b46e442fc41c2b86b821562f"

/** Colours of the slide texts when a full screen cover sits behind them. */
private fun onImageScheme(b: ColorScheme): ColorScheme = b.copy(
    primary = lerp(b.primary, Color.White, 0.55f),
    onPrimaryContainer = Color.White,
    primaryContainer = Color(0x61000000),
    onSurface = Color.White,
)

/** Story style recap of a whole year: totals, tops, months, hours, streaks, discoveries, friends and a card to share. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearRecapPage(nav: NavController) {
    val base = MaterialTheme.colorScheme
    val container = AppContainer.instance
    val settings = container.settings
    val scope = rememberCoroutineScope()
    val me by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val secret by settings.collectAsState(Prefs.secretKey)
    val sessionKey by settings.collectAsState(Prefs.sessionKey)
    val service = remember(me, apiKey, secret, sessionKey) { LastFmService(apiKey, me, secret, sessionKey) }

    val tz = remember { TimeZone.currentSystemDefault() }
    // Only finished years are available.
    val lastYear = remember { Clock.System.now().toLocalDateTime(tz).year - 1 }
    val years = remember {
        val reg = ScrobblesRepository.registrationYear().coerceIn(2002, lastYear + 1)
        (lastYear downTo min(reg, lastYear)).toList()
    }
    var year by remember { mutableStateOf(lastYear) }
    var data by remember { mutableStateOf<YearRecapData?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var friends by remember { mutableStateOf<YearFriends?>(null) }
    var twinTrack by remember { mutableStateOf<RankedEntry?>(null) }
    var reload by remember { mutableStateOf(0) }
    var yearsOpen by remember { mutableStateOf(false) }
    var styleOpen by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<ShareJob?>(null) }

    var bgMode by remember { mutableStateOf(YrBg.from(settings.get(Prefs.yearBg), YrBg.Band)) }
    var heroBg by remember { mutableStateOf(YrBg.from(settings.get(Prefs.yearHeroBg), YrBg.Full)) }
    var sumBg by remember { mutableStateOf(settings.get(Prefs.yearSumBg).ifEmpty { "cover" }) }

    var pageCount by remember { mutableStateOf(1) }
    val pagerState = rememberPagerState { max(pageCount, 1) }
    val preview = remember { YrPreview() }
    val styleBackup = remember { YrStyleBackup() }

    DisposableEffect(Unit) {
        onDispose {
            preview.release()
            styleBackup.restore()
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            preview.poll()
            delay(200)
        }
    }

    // Load the year, then the friends part
    LaunchedEffect(year, service, reload) {
        preview.stop()
        data = null
        friends = null
        twinTrack = null
        loading = true
        failed = false
        progress = null
        // Not awaited: while loading the pager is not on screen, and scrolling a pager that was never
        // laid out waits forever (the recap stayed on "Your recap is coming").
        if (pagerState.currentPage != 0) launch { pagerState.scrollToPage(0) }
        try {
            // The saved history is used at once, even when a few scrobbles lack their details:
            // downloading the whole year again could take minutes (ListenBrainz) and looked frozen.
            val saved = ScrobblesStore.getRecords(year)
            val records = if (!saved.isNullOrEmpty()) {
                saved
            } else {
                ScrobblesRepository.loadYear(year, service, onProgress = { l, t -> progress = if (t > 0) (l.toFloat() / t).coerceIn(0f, 1f) else null })
            }
            val reg = ScrobblesRepository.registrationYear()
            var prior: MutableList<List<Scrobble>>? = ArrayList()
            for (y in reg until year) {
                val rs = if (ScrobblesStore.isYearCached(y)) ScrobblesStore.getRecords(y) else null
                if (rs == null) {
                    prior = null
                    break
                }
                prior?.add(rs)
            }
            val known = LibraryMerge.knownSync(me)
            val nowMs = Clock.System.now().toEpochMilliseconds()
            val result = withContext(Dispatchers.Default) {
                RecapEngine.computeYear(records, year, reg, known, prior, nowMs, tz)
            }
            data = result
            loading = false
            if (result.total > 0) {
                val fr = YearFriendsLoader.load(service, year, result.topArtistNames, container.friendsLibrary.libraries.value, nowMs, tz)
                friends = fr
                val twin = fr?.twin
                if (twin != null) {
                    try {
                        val top = service.getTopTracks(Period.Year, 1, 1, twin)
                        val t = top.firstOrNull()
                        if (t != null) twinTrack = RankedEntry(name = t.name, artist = t.artist, count = 1)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // No song for the twin slide cover.
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            loading = false
            failed = true
        }
    }

    // Profile picture of the person, for the share card
    val photoUrl by produceState("", service) {
        value = try {
            val u = service.getUserInfo()?.image?.best ?: ""
            if (u.isEmpty() || u.contains(DEFAULT_AVATAR)) "" else u
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ""
        }
    }
    val photoState = rememberNetImage(photoUrl, 720)
    val photo: ImageBitmap? = (photoState as? NetImageState.Ready)?.bitmap
    val photoDark by produceState(false, photo) {
        val bmp = photo
        value = if (bmp == null) false else withContext(Dispatchers.Default) { isDark(bmp) }
    }

    val d = data
    val ready = d != null && d.total > 0
    val s = if (bgMode == YrBg.Full) onImageScheme(base) else base
    val heroFg = if (heroBg == YrBg.Full) Color.White else base.onSurface

    BoxWithConstraints(Modifier.fillMaxSize().background(base.surface)) {
        val cardW = min(maxWidth.value - 56f, 320f).coerceIn(180f, 320f).dp

        val summary: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            if (d != null) {
                SummaryBlock(
                    cardW = cardW, year = year, username = me, d = d, photo = photo, photoDark = photoDark,
                    sumBg = if (sumBg == "profile" && photo == null) "cover" else sumBg,
                    onSumBg = {
                        sumBg = it
                        settings.put(Prefs.yearSumBg, it)
                    },
                    sharing = job != null,
                    onShare = { job = ShareJob.Summary },
                    onStyle = { styleOpen = true },
                )
            }
        }
        val slides = if (ready && d != null) buildYearSlides(d, year, s, heroFg, friends, twinTrack, summary) else emptyList()
        val count = slides.size
        SideEffect { if (pageCount != count) pageCount = count }
        val page = pagerState.currentPage.coerceIn(0, max(count - 1, 0))
        val last = ready && page >= count - 1
        val cur = slides.getOrNull(page)
        val mode = if (cur?.hero == true) heroBg else bgMode
        val bgReq = if (ready && !last && mode != YrBg.None) cur?.bg else null
        val bgFull = bgReq != null && mode == YrBg.Full
        val bgBand = bgReq != null && mode == YrBg.Band
        val onImg = bgFull || bgBand
        val topFg = if (onImg) Color.White else base.onSurface
        val softFg = if (bgFull) Color.White.copy(alpha = 0.85f) else yrSoft(base)
        val slidesNow = rememberUpdatedState(slides)

        LaunchedEffect(page, ready) {
            if (!ready) {
                preview.stop()
                return@LaunchedEffect
            }
            preview.playFor(slidesNow.value.getOrNull(page)?.preview)
        }
        LaunchedEffect(page, ready) {
            if (ready && slidesNow.value.size > 1 && page == slidesNow.value.size - 1) showM3Confetti()
        }

        fun go(to: Int) {
            scope.launch { pagerState.animateScrollToPage(to.coerceIn(0, max(count - 1, 0))) }
        }

        Box(
            Modifier.fillMaxSize().background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to base.primaryContainer.copy(alpha = 0.6f), 0.4f to base.surface, 1f to base.surface,
                ),
            ),
        )
        Crossfade(
            targetState = bgReq?.let { it to bgBand },
            animationSpec = tween(450),
            modifier = Modifier.fillMaxSize(),
            label = "yrBackdrop",
        ) { t ->
            if (t != null) YrBackdrop(t.first, t.second)
        }

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            if (ready) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 16.dp)) {
                    for (i in 0 until count) {
                        Box(
                            Modifier.weight(1f).padding(horizontal = 2.dp, vertical = 6.dp).height(4.dp).clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (i <= page) (if (onImg) Color.White else base.primary)
                                    else (if (onImg) Color.White.copy(alpha = 0.3f) else base.primary.copy(alpha = 0.22f)),
                                )
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { go(i) },
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp, end = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = { nav.pop() }) { Icon(Icons.Rounded.Close, null) }
                Spacer(Modifier.width(8.dp))
                Text(tx("yr_title"), Modifier.weight(1f), color = topFg, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Box {
                    M3Chip("$year", false, { yearsOpen = true }, icon = Icons.Rounded.ExpandMore)
                    YearMenu(yearsOpen, years, year, { yearsOpen = false }) {
                        yearsOpen = false
                        if (it != year) year = it
                    }
                }
                Spacer(Modifier.width(8.dp))
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    loading -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        M3LinearProgress(Modifier.width(160.dp), value = progress, minHeight = 10.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(tx("yr_loading"), color = yrSoft(base))
                    }
                    failed || !ready -> Column(
                        Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(if (failed) Icons.Rounded.CloudOff else Icons.Rounded.MusicOff, null, Modifier.size(48.dp), tint = yrSoft(base))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (failed) tx("yr_error") else tx("yr_empty", mapOf("year" to "$year")),
                            textAlign = TextAlign.Center, color = yrSoft(base), fontSize = 15.sp,
                        )
                        if (failed) {
                            Spacer(Modifier.height(16.dp))
                            FilledTonalButton(onClick = { reload++ }) { Text(tx("yr_retry")) }
                        }
                    }
                    else -> {
                        Box(
                            Modifier.fillMaxSize().pointerInput(page, count) {
                                detectTapGestures { off ->
                                    // Left third = back, the rest = next, like a story. Not on the last slide.
                                    if (page < count - 1) {
                                        if (off.x < size.width / 3f) go(page - 1) else go(page + 1)
                                    }
                                }
                            },
                        ) {
                            HorizontalPager(pagerState, Modifier.fillMaxSize()) { i ->
                                slides.getOrNull(i)?.content?.invoke()
                            }
                        }
                        if (job == null) {
                            MiniPlayer(
                                preview, last,
                                Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            )
                        }
                    }
                }
            }

            if (ready) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    NavButton(Icons.Rounded.ChevronLeft, page > 0) { go(page - 1) }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Text("${page + 1} / $count", color = softFg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        if (page < count - 1) {
                            Spacer(Modifier.width(10.dp))
                            FilledTonalIconButton(onClick = { job = ShareJob.Slide(page) }, enabled = job == null, modifier = Modifier.size(36.dp)) {
                                if (job != null) M3Spinner(Modifier.size(18.dp), color = base.primary)
                                else Icon(Icons.Rounded.IosShare, L.commonShare, Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            FilledTonalIconButton(
                                onClick = {
                                    val next = YrBg.entries[(mode.ordinal + 1) % YrBg.entries.size]
                                    if (cur?.hero == true) {
                                        heroBg = next
                                        settings.put(Prefs.yearHeroBg, next.key)
                                    } else {
                                        bgMode = next
                                        settings.put(Prefs.yearBg, next.key)
                                    }
                                },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    when (mode) {
                                        YrBg.Full -> Icons.Rounded.Fullscreen
                                        YrBg.Band -> Icons.Rounded.CropLandscape
                                        YrBg.None -> Icons.Rounded.HideImage
                                    },
                                    tx("yr_bg_${mode.key}"), Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    NavButton(Icons.Rounded.ChevronRight, page < count - 1) { go(page + 1) }
                }
            }
        }

        if (styleOpen) YearRecapStyleSheet(styleBackup) { styleOpen = false }

        val j = job
        if (j != null && d != null) {
            val idx = if (j is ShareJob.Slide) j.index.coerceIn(0, max(count - 1, 0)) else count - 1
            val def = slides.getOrNull(idx)
            val slideMode = if (def?.hero == true) heroBg else bgMode
            val cover = if (j is ShareJob.Slide) (if (slideMode != YrBg.None) def?.bg else null) else null
            YrShareDialog(
                single = j is ShareJob.Slide,
                year = year, username = me, d = d,
                photo = if (j is ShareJob.Summary && sumBg == "profile") photo else null,
                photoDark = photoDark,
                cover = if (j is ShareJob.Summary) (if (sumBg == "cover" || (sumBg == "profile" && photo == null)) d.artists.firstOrNull()?.let { PvReq.of("artists", it) } else null) else cover,
                heroCover = j is ShareJob.Slide && cover != null && slideMode == YrBg.Full,
                slideContent = if (j is ShareJob.Slide) def?.content else null,
                fileName = if (j is ShareJob.Slide) "laststats_year_${me}_${year}_${idx + 1}.png" else "laststats_year_${me}_$year.png",
                onDone = { job = null },
            )
        }
    }
}

@Composable
private fun NavButton(icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    M3TonalButton(
        onClick = if (enabled) onClick else null,
        width = 72.dp,
        height = 52.dp,
        padding = PaddingValues(0.dp),
        color = scheme.primaryContainer,
        radius = M3Corners.all(26.dp),
    ) {
        Icon(icon, null, tint = scheme.onPrimaryContainer, modifier = Modifier.align(Alignment.Center).size(28.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YearMenu(open: Boolean, years: List<Int>, selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    DropdownMenu(open, onDismiss) {
        Box(Modifier.widthIn(max = 300.dp).padding(12.dp).verticalScroll(rememberScrollState())) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (y in years) M3Chip("$y", y == selected, { onPick(y) })
            }
        }
    }
}

/** Mini player at the bottom: play or pause and the progress of the preview. Hidden when no preview was found. */
@Composable
private fun MiniPlayer(preview: YrPreview, last: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val title = preview.title
    if (title.isEmpty()) return
    val icon = if (preview.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
    if (last) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Box(Modifier.clip(CircleShape).background(scheme.primaryContainer.copy(alpha = 0.92f))) {
                IconButton(onClick = { preview.toggle() }) { Icon(icon, null, tint = scheme.primary) }
            }
        }
        return
    }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(scheme.primaryContainer.copy(alpha = 0.92f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { preview.toggle() }) { Icon(icon, null, tint = scheme.primary) }
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(
                title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                color = scheme.onPrimaryContainer, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            M3LinearProgress(
                Modifier.fillMaxWidth(), value = preview.progress, minHeight = 8.dp,
                color = scheme.primary, backgroundColor = scheme.primary.copy(alpha = 0.18f),
            )
        }
        Spacer(Modifier.width(16.dp))
    }
}

/** The last slide: the card, what to show behind it, and the share and style buttons. */
@Composable
private fun SummaryBlock(
    cardW: Dp,
    year: Int,
    username: String,
    d: YearRecapData,
    photo: ImageBitmap?,
    photoDark: Boolean,
    sumBg: String,
    onSumBg: (String) -> Unit,
    sharing: Boolean,
    onShare: () -> Unit,
    onStyle: () -> Unit,
) {
    val base = MaterialTheme.colorScheme
    val scale = cardW.value / 360f
    Box(Modifier.size(cardW, cardW * 16f / 9f), contentAlignment = Alignment.Center) {
        Box(Modifier.requiredSize(360.dp, 640.dp).graphicsLayer { scaleX = scale; scaleY = scale }) {
            YrShareCard(
                year = year, username = username, data = d, hours = yrHours(d.total),
                photo = if (sumBg == "profile") photo else null,
                photoDark = photoDark,
                cover = if (sumBg == "cover") d.artists.firstOrNull()?.let { PvReq.of("artists", it) } else null,
                heroCover = false,
                slide = null,
            )
        }
    }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        M3Chip(tx("yr_sum_cover"), sumBg == "cover", { onSumBg("cover") })
        if (photo != null) M3Chip(tx("yr_sum_profile"), sumBg == "profile", { onSumBg("profile") })
        M3Chip(tx("yr_sum_none"), sumBg == "none", { onSumBg("none") })
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = onShare, enabled = !sharing) {
            if (sharing) M3Spinner(Modifier.size(18.dp), color = base.onPrimary)
            else Icon(Icons.Rounded.IosShare, null)
            Spacer(Modifier.width(8.dp))
            Text(L.commonShare)
        }
        Spacer(Modifier.width(10.dp))
        FilledTonalIconButton(onClick = onStyle) { Icon(Icons.Rounded.Palette, tx("yr_style")) }
    }
}

/**
 * Draws the card at 1080 x 1920 pixels off the normal size, waits for the pictures, turns it into a PNG and shares it.
 * The card is shown small on screen while this runs.
 */
@Composable
private fun YrShareDialog(
    single: Boolean,
    year: Int,
    username: String,
    d: YearRecapData,
    photo: ImageBitmap?,
    photoDark: Boolean,
    cover: PvReq?,
    heroCover: Boolean,
    slideContent: (@Composable () -> Unit)?,
    fileName: String,
    onDone: () -> Unit,
) {
    val layer = rememberGraphicsLayer()
    LaunchedEffect(Unit) {
        // Wait for the covers to be drawn.
        delay(if (single) 2200 else 1800)
        try {
            val bmp = layer.toImageBitmap()
            AppShare.shareBytes(fileName, encodePng(bmp))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            M3Overlay.toast(tx("yr_share_err"))
        }
        onDone()
    }
    Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false, dismissOnBackPress = false)) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val fit = min(constraints.maxWidth / 1080f, constraints.maxHeight / 1920f) * 0.9f
            CompositionLocalProvider(LocalDensity provides Density(3f, 1f), LocalYrInstant provides single) {
                Box(
                    Modifier
                        .graphicsLayer { scaleX = fit; scaleY = fit }
                        .requiredSize(360.dp, 640.dp)
                        .drawWithContent {
                            layer.record { this@drawWithContent.drawContent() }
                            drawLayer(layer)
                        },
                ) {
                    YrShareCard(
                        year = year, username = username, data = d, hours = yrHours(d.total),
                        photo = photo, photoDark = photoDark, cover = cover, heroCover = heroCover, slide = slideContent,
                    )
                }
            }
        }
    }
}

/** True when the picture is mostly dark, so the header text on it must be white. */
private fun isDark(bmp: ImageBitmap): Boolean {
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0) return false
    val px = IntArray(w * h)
    bmp.readPixels(px, 0, 0, w, h)
    val step = max(1, min(w, h) / 32)
    var sum = 0.0
    var n = 0
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val p = px[y * w + x]
            if ((p ushr 24) >= 200) {
                sum += 0.299 * ((p shr 16) and 255) + 0.587 * ((p shr 8) and 255) + 0.114 * (p and 255)
                n++
            }
            x += step
        }
        y += step
    }
    return n > 0 && sum / n < 140
}
