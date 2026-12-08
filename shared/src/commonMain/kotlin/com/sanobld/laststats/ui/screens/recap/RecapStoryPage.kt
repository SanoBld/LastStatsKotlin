package com.sanobld.laststats.ui.screens.recap

import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Headphones
import com.sanobld.laststats.ui.theme.toShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.encodePng
import com.sanobld.laststats.core.fmtCompact
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.model.RankedEntry
import com.sanobld.laststats.data.model.RecapData
import com.sanobld.laststats.data.model.RecapKind
import com.sanobld.laststats.data.remote.ImageService
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.domain.RecapLoader
import com.sanobld.laststats.system.AppShare
import com.sanobld.laststats.ui.components.M3Chip
import com.sanobld.laststats.ui.components.M3Corners
import com.sanobld.laststats.ui.components.M3Loader
import com.sanobld.laststats.ui.components.M3ShapedBox
import com.sanobld.laststats.ui.components.M3Spinner
import com.sanobld.laststats.ui.components.M3TonalButton
import com.sanobld.laststats.ui.components.ShareBlob
import com.sanobld.laststats.ui.components.ShareLabel
import com.sanobld.laststats.ui.components.ShareMark
import com.sanobld.laststats.ui.components.ShareRank
import com.sanobld.laststats.ui.components.ShareTile
import com.sanobld.laststats.ui.components.shareSolidColor
import com.sanobld.laststats.ui.navigation.DetailLauncher
import com.sanobld.laststats.ui.navigation.NavController
import com.sanobld.laststats.ui.screens.detail.FillImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private class PeriodState(val data: RecapData?, val loading: Boolean, val failed: Boolean)

private fun typeOf(category: Int) = when (category) {
    0 -> "artists"
    1 -> "tracks"
    else -> "albums"
}

private fun daysOf(period: Int) = when (period) {
    0 -> 1
    1 -> 7
    else -> 30
}

private fun deltaOf(d: RecapData): Int? =
    if (d.prevCount > 0) ((d.count - d.prevCount).toDouble() / d.prevCount * 100).toInt() else null

private fun deltaText(delta: Int) = "${if (delta >= 0) "+" else ""}$delta%"

/** Opens the recap story. 0 = day, 1 = week, 2 = month. */
fun openRecapStory(nav: NavController, period: Int) {
    nav.push("recap_story") { RecapStoryPage(period, it) }
}

/** Story style recap: day, week and month with big numbers, a podium, a top list and a small chart. */
@Composable
fun RecapStoryPage(initialPeriod: Int, nav: NavController) {
    val scheme = MaterialTheme.colorScheme
    val settings = AppContainer.instance.settings
    val me by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val secret by settings.collectAsState(Prefs.secretKey)
    val sessionKey by settings.collectAsState(Prefs.sessionKey)
    val service = remember(me, apiKey, secret, sessionKey) { LastFmService(apiKey, me, secret, sessionKey) }

    var period by remember { mutableStateOf(initialPeriod.coerceIn(0, 2)) }
    var category by remember { mutableStateOf(0) }
    var sharing by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val states = remember { mutableStateListOf(PeriodState(null, true, false), PeriodState(null, true, false), PeriodState(null, true, false)) }

    LaunchedEffect(period, service, reload) {
        val cur = states[period]
        if (cur.data != null && reload == 0) return@LaunchedEffect
        states[period] = PeriodState(cur.data, true, false)
        try {
            val d = RecapLoader.load(service, RecapKind.fromIndex(period), force = reload > 0)
            states[period] = PeriodState(d, false, false)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            states[period] = PeriodState(null, false, true)
        }
    }

    val labels = listOf(L.recapDay, L.recapWeek, L.recapMonth)
    val st = states[period]
    val d = st.data
    val cat = if (period == 0 && category == 2) 1 else category

    Box(Modifier.fillMaxSize().background(scheme.surface)) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to scheme.primaryContainer.copy(alpha = 0.55f), 0.32f to scheme.surface, 1f to scheme.surface),
            ),
        )
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // Close and share, then the period as an M3 Expressive button group (the selected one grows)
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = { nav.pop() }) { Icon(Icons.Rounded.Close, null) }
                Spacer(Modifier.weight(1f))
                FilledTonalIconButton(onClick = { sharing = true }, enabled = d != null && d.count > 0 && !sharing) {
                    if (sharing) M3Spinner(Modifier.size(20.dp), color = scheme.onSurface)
                    else Icon(Icons.Rounded.IosShare, L.commonShare)
                }
            }
            com.sanobld.laststats.ui.components.M3TabSwitch(
                labels = labels,
                selectedIndex = period,
                onSelect = { period = it },
                icons = listOf(Icons.Rounded.Today, Icons.Rounded.DateRange, Icons.Rounded.CalendarMonth),
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    st.loading && d == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { M3Loader() }
                    d == null -> Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(L.commonNoResults, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        TextButton(onClick = { reload++ }) { Text(L.commonRetry) }
                    }
                    else -> AnimatedContent(
                        targetState = period to cat,
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
                        label = "recapBody",
                    ) { (p, c) ->
                        val shown = states[p].data ?: d
                        StoryBody(shown, p, c, { category = it })
                    }
                }
            }
        }
    }
    if (sharing && d != null) {
        ShareRecap(d, labels[period], me, period) { sharing = false }
    }
}

@Composable
private fun NavButton(icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    M3TonalButton(
        onClick = if (enabled) onClick else null,
        width = 72.dp,
        height = 52.dp,
        padding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        color = scheme.secondaryContainer,
        radius = M3Corners.all(26.dp),
    ) {
        Icon(icon, null, tint = scheme.onSecondaryContainer, modifier = Modifier.align(Alignment.Center).size(28.dp))
    }
}

/** Slides up and fades in. [delayMs] staggers a group of items. */
@Composable
private fun FadeInUp(delayMs: Int = 0, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val capture = com.sanobld.laststats.ui.theme.LocalCapture.current
    val p = remember { Animatable(if (capture) 1f else 0f) }
    LaunchedEffect(Unit) { if (!capture) p.animateTo(1f, tween(380, delayMillis = delayMs)) }
    Box(modifier.graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 18f }) { content() }
}

@Composable
private fun StoryBody(d: RecapData, period: Int, category: Int, onCategory: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    if (d.count == 0) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(L.recapNoData, color = scheme.onSurfaceVariant, fontSize = 15.sp)
        }
        return
    }
    val delta = deltaOf(d)
    val items = when (category) {
        0 -> d.topArtists
        1 -> d.topTracks
        else -> d.topAlbums
    }
    val type = typeOf(category)
    val podium = items.take(3)
    val rest = if (items.size > 3) items.drop(3) else emptyList()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 20.dp),
    ) {
        FadeInUp {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val cookie = remember { com.sanobld.laststats.ui.theme.MaterialShapes.Cookie9.toShape() }
                val spin = com.sanobld.laststats.ui.theme.rememberLoop(24000)
                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = spin.value * 360f }.clip(cookie).background(scheme.primaryContainer))
                    Icon(Icons.Rounded.Headphones, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
                val shown by androidx.compose.animation.core.animateIntAsState(d.count, tween(900, easing = com.sanobld.laststats.ui.theme.M3Motion.EmphasizedDecelerate), label = "count")
                Text("$shown", color = scheme.onSurface, fontSize = 60.sp, fontWeight = FontWeight.Black, lineHeight = 60.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L.recapScrobbles, color = scheme.onSurfaceVariant, fontSize = 14.sp)
            if (delta != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    deltaText(delta),
                    color = scheme.onPrimaryContainer,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(scheme.primaryContainer).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        FadeInUp(60) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatChip(L.recapArtists, "${d.uniqueArtists}", Modifier.weight(1f))
                StatChip(L.recapTracks, "${d.uniqueTracks}", Modifier.weight(1f))
                StatChip(L.recapAvgDay, oneDecimal(d.count.toDouble() / daysOf(period)), Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(22.dp))
        if (d.bars.isNotEmpty()) BarChart(d)
        Spacer(Modifier.height(26.dp))
        com.sanobld.laststats.ui.components.M3TabSwitch(
            labels = if (period != 0) listOf(L.recapArtists, L.recapTracks, L.recapTopAlbum) else listOf(L.recapArtists, L.recapTracks),
            selectedIndex = category,
            onSelect = onCategory,
            icons = listOf(Icons.Rounded.Mic, Icons.Rounded.MusicNote, Icons.Rounded.Album),
            padding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        )
        Spacer(Modifier.height(18.dp))
        if (podium.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                Text(L.recapNoData, color = scheme.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            Podium(podium, type)
        }
        if (rest.isNotEmpty()) {
            Spacer(Modifier.height(26.dp))
            Text(L.recapTop10, color = scheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            TopList(rest, type)
        }
    }
}

private fun oneDecimal(v: Double): String {
    val r = (v * 10).toInt()
    return "${r / 10}.${r % 10}"
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.height(76.dp).clip(RoundedCornerShape(24.dp)).background(scheme.secondaryContainer.copy(alpha = 0.6f))
            .then(com.sanobld.laststats.ui.components.oledEdge(scheme.surfaceContainerHigh, RoundedCornerShape(24.dp)))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(value, color = scheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = scheme.onSurfaceVariant, fontSize = 11.sp)
    }
}

@Composable
private fun BarChart(d: RecapData) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(90.dp), verticalAlignment = Alignment.Bottom) {
        for (i in d.bars.indices) {
            val v = d.bars[i].toFloat()
            var grown by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { grown = true }
            val h by animateDpAsState(
                if (grown) (8f + v * 58f).dp else 8.dp,
                androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 260f), label = "bar",
            )
            val best = v >= 0.999f
            Column(Modifier.weight(1f).padding(horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Box(
                    Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(50))
                        .background(if (best) scheme.tertiary else scheme.primary.copy(alpha = 0.35f + v * 0.55f)),
                )
                Spacer(Modifier.height(6.dp))
                Text(d.barLabels.getOrElse(i) { "" }, color = scheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

/** Cover of one entry. The best picture is looked up while the Last.fm one is shown. */
@Composable
private fun ItemImg(e: RankedEntry, type: String, size: Dp, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val url by produceState(e.image, e.name, e.artist, type) {
        val raw = e.image.ifEmpty { null }
        value = try {
            when (type) {
                "artists" -> ImageService.resolveArtist(e.name, raw)
                "albums" -> ImageService.resolveAlbum(e.name, e.artist, raw)
                else -> ImageService.resolveTrack(e.name, e.artist, raw)
            }.ifEmpty { e.image }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            e.image
        }
    }
    FillImage(url, (size.value * 3).toInt().coerceAtLeast(96), modifier.size(size)) {
        Box(Modifier.size(size).background(scheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
            Icon(
                when (type) {
                    "artists" -> Icons.Rounded.Person
                    "albums" -> Icons.Rounded.Album
                    else -> Icons.Rounded.MusicNote
                },
                null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

private fun open(type: String, e: RankedEntry) = DetailLauncher.open(type, e.name, if (type == "artists") "" else e.artist)

/** Rank 1 in the middle and tallest, 2 on the left, 3 on the right. Under three items it is a plain list. */
@Composable
private fun Podium(items: List<RankedEntry>, type: String) {
    val scheme = MaterialTheme.colorScheme
    if (items.size < 3) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEachIndexed { i, e -> FadeInUp(i * 80) { PodiumRow(e, type) } }
        }
        return
    }
    val order = listOf(1, 0, 2)
    val heights = listOf(96.dp, 128.dp, 78.dp)
    val avatars = listOf(56.dp, 68.dp, 48.dp)
    val colors = listOf(scheme.secondaryContainer, scheme.primaryContainer, scheme.tertiaryContainer)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        for (slot in 0 until 3) {
            val rank = order[slot]
            val e = items[rank]
            val sub = if (type == "artists") "" else e.artist
            FadeInUp(slot * 90, Modifier.weight(1f)) {
                Column(
                    Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { open(type, e) }.padding(horizontal = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box {
                        M3ShapedBox(shapeIndex = if (slot == 0) 0 else if (slot == 1) 2 else 7, size = avatars[slot]) {
                            ItemImg(e, type, avatars[slot])
                        }
                        Box(
                            Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp).size(22.dp)
                                .clip(CircleShape).background(scheme.primary).border(2.dp, scheme.surface, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Text("${rank + 1}", color = scheme.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(e.name, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, color = scheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    if (sub.isNotEmpty()) Text(sub, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, color = scheme.onSurfaceVariant, fontSize = 10.sp)
                    Text("${fmtCompact(e.count)} ${L.commonPlays}", color = scheme.onSurfaceVariant, fontSize = 10.sp)
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.fillMaxWidth().height(heights[slot])
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)).background(colors[slot]),
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumRow(e: RankedEntry, type: String) {
    val scheme = MaterialTheme.colorScheme
    val sub = if (type == "artists") "" else e.artist
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(scheme.surfaceContainerHigh)
            .clickable { open(type, e) }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        M3ShapedBox(seed = e.name, size = 44.dp) { ItemImg(e, type, 44.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = scheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (sub.isNotEmpty()) Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis, color = scheme.onSurfaceVariant, fontSize = 11.sp)
        }
        Text("${fmtCompact(e.count)} ${L.commonPlays}", color = scheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

/** Ranks 4 to 10: a row you swipe sideways, with cover, name and plays. */
@Composable
private fun TopList(items: List<RankedEntry>, type: String) {
    val scheme = MaterialTheme.colorScheme
    LazyRow(Modifier.fillMaxWidth().height(158.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(items) { i, e ->
            FadeInUp(i * 60) {
                Column(Modifier.width(104.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { open(type, e) }) {
                    Box {
                        M3ShapedBox(seed = e.name, size = 104.dp) { ItemImg(e, type, 104.dp) }
                        Text(
                            "#${i + 4}",
                            color = scheme.onSurface, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                .clip(RoundedCornerShape(12.dp)).background(scheme.surface.copy(alpha = 0.85f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(e.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = scheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("${fmtCompact(e.count)} ${L.commonPlays}", color = scheme.onSurfaceVariant, fontSize = 10.sp)
                }
            }
        }
    }
}

// ── Share ────────────────────────────────────────────────────────────────────

/** Draws the clean share card once, then sends it as a PNG. */
@Composable
private fun ShareRecap(d: RecapData, periodLabel: String, username: String, period: Int, onDone: () -> Unit) {
    val shareWait = remember { com.sanobld.laststats.ui.components.ShareWait() }
    val layer = rememberGraphicsLayer()
    LaunchedEffect(Unit) {
        // Wait for the covers to be drawn.
        shareWait.awaitReady()
        try {
            val bmp = layer.toImageBitmap()
            AppShare.shareBytes("laststats_recap_${username}_$period.png", encodePng(bmp))
        } catch (_: Exception) {
            // The picture could not be made: nothing to share.
        }
        onDone()
    }
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        // Unbounded height: a card taller than the screen is still drawn (and shared) whole
        Box(
            Modifier.wrapContentSize(androidx.compose.ui.Alignment.TopCenter, unbounded = true).drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            },
        ) {
 com.sanobld.laststats.ui.components.ShareContent(shareWait) { ShareCard(d, periodLabel, username, period) }
}
    }
}

private fun shortDate(ms: Long): String {
    val dt = Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.currentSystemDefault()).date
    return "${dt.dayOfMonth} ${L.months.getOrElse(dt.monthNumber) { "" }}"
}

private fun dateRange(d: RecapData): String {
    val s = d.periodStart ?: return ""
    val e = d.periodEnd ?: return ""
    val a = shortDate(s)
    val b = shortDate(e)
    return if (a == b) b else "$a – $b"
}

/** Portrait card for sharing: dates, key numbers, chart and a top 3 of every category that has data. */
@Composable
private fun ShareCard(d: RecapData, periodLabel: String, username: String, period: Int) {
    val scheme = MaterialTheme.colorScheme
    val delta = deltaOf(d)
    val range = dateRange(d)
    val sections = listOf(
        Triple(L.recapArtists, "artists", d.topArtists),
        Triple(L.recapTracks, "tracks", d.topTracks),
        Triple(L.recapTopAlbum, "albums", d.topAlbums),
    )
    Box(Modifier.width(380.dp).clip(RoundedCornerShape(28.dp)).background(shareSolidColor(scheme))) {
        ShareBlob(200.dp, scheme.primary.copy(alpha = 0.10f), Modifier.align(Alignment.TopEnd).offset(x = 60.dp, y = (-60).dp))
        ShareBlob(170.dp, scheme.tertiary.copy(alpha = 0.08f), Modifier.align(Alignment.BottomStart).offset(x = (-80).dp, y = (-120).dp), lobes = 12)
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, top = 40.dp, end = 24.dp, bottom = 28.dp)) {
            Text(username, color = scheme.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(periodLabel, color = scheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                if (range.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(range, color = scheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("${d.count}", color = scheme.onSurface, fontSize = 58.sp, fontWeight = FontWeight.Black, lineHeight = 58.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L.recapScrobbles, color = scheme.onSurfaceVariant, fontSize = 14.sp)
                if (delta != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        deltaText(delta), color = scheme.onPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(scheme.primaryContainer).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareTile(L.recapArtists, "${d.uniqueArtists}", Modifier.weight(1f))
                ShareTile(L.recapTracks, "${d.uniqueTracks}", Modifier.weight(1f))
                ShareTile(L.recapAvgDay, oneDecimal(d.count.toDouble() / daysOf(period)), Modifier.weight(1f))
            }
            if (d.bars.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.Bottom) {
                    for (v in d.bars) {
                        Box(
                            Modifier.weight(1f).padding(horizontal = 2.dp).height((4f + v.toFloat() * 38f).dp)
                                .clip(RoundedCornerShape(3.dp)).background(scheme.primary.copy(alpha = 0.35f + v.toFloat() * 0.55f)),
                        )
                    }
                }
            }
            for ((label, type, items) in sections) {
                if (items.isEmpty()) continue
                Spacer(Modifier.height(22.dp))
                ShareLabel(label)
                Spacer(Modifier.height(8.dp))
                items.take(3).forEachIndexed { i, e ->
                    if (i > 0) Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ShareRank(i + 1, size = 24.dp)
                        Spacer(Modifier.width(8.dp))
                        M3ShapedBox(seed = e.name, size = 34.dp) { ItemImg(e, type, 34.dp) }
                        Spacer(Modifier.width(10.dp))
                        Text(e.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, color = scheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Text("${fmtCompact(e.count)} ${L.commonPlays}", color = scheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { ShareMark(scheme.onSurfaceVariant) }
        }
    }
}
