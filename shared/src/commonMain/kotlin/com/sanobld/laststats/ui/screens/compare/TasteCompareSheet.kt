package com.sanobld.laststats.ui.screens.compare

import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.fmtCompact
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.ScrobblesStore
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.model.SharedMatch
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.domain.TasteCompareLoader
import com.sanobld.laststats.domain.TasteCompareResult
import com.sanobld.laststats.domain.TasteCompat
import com.sanobld.laststats.ui.components.M3Chip
import com.sanobld.laststats.ui.components.M3EmptyState
import com.sanobld.laststats.ui.components.M3LabelButton
import com.sanobld.laststats.ui.components.M3Loader
import com.sanobld.laststats.ui.components.M3NetImage
import com.sanobld.laststats.ui.components.M3ShapedBox
import com.sanobld.laststats.ui.components.M3TabSwitch
import com.sanobld.laststats.ui.components.PageScaffold
import com.sanobld.laststats.ui.navigation.DetailLauncher
import com.sanobld.laststats.ui.navigation.NavController
import com.sanobld.laststats.ui.navigation.TasteCompareLauncher
import com.sanobld.laststats.ui.screens.detail.ItemTile
import com.sanobld.laststats.ui.screens.detail.SectionHeader
import kotlinx.coroutines.CancellationException

/** Sets the opener of [TasteCompareLauncher]. */
@Composable
fun InstallTasteCompareOpener(nav: NavController) {
    DisposableEffect(nav) {
        TasteCompareLauncher.opener = { user -> nav.push("compare:$user") { TasteComparePage(user, it) } }
        onDispose { TasteCompareLauncher.opener = null }
    }
}

/** Compatibility between the signed-in person and [target]: score, what brings them together and what they share. */
@Composable
fun TasteComparePage(target: String, nav: NavController) {
    val settings = AppContainer.instance.settings
    val me by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val secret by settings.collectAsState(Prefs.secretKey)
    val sessionKey by settings.collectAsState(Prefs.sessionKey)
    val service = remember(me, apiKey, secret, sessionKey) { LastFmService(apiKey, me, secret, sessionKey) }
    var result by remember(target) { mutableStateOf<TasteCompareResult?>(null) }
    var failed by remember(target) { mutableStateOf(false) }
    var attempt by remember(target) { mutableIntStateOf(0) }
    val appScope = AppContainer.instance.appScope

    LaunchedEffect(target, service, attempt) {
        result = null
        failed = false
        try {
            val history = ScrobblesStore.getCachedYears().associateWith { ScrobblesStore.getRecords(it).orEmpty() }
            val r = TasteCompareLoader.load(service, target, AppContainer.instance.friendsLibrary, history, appScope)
            result = r
            if (r.countsAsComparison) settings.put(Prefs.comparisonsCount, settings.get(Prefs.comparisonsCount) + 1)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }

    PageScaffold(title = tx("ui_music_compatibility"), onBack = { nav.pop() }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            val r = result
            when {
                failed -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    M3EmptyState(Icons.Rounded.ErrorOutline, tx("ui_could_not_work_out_the"))
                    M3LabelButton(tx("ui_compare_music_taste"), onClick = { attempt++ })
                }
                r == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { M3Loader() }
                else -> ResultBody(r, target, me)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultBody(r: TasteCompareResult, target: String, me: String) {
    val s = MaterialTheme.colorScheme
    val a = r.analysis
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Person(r.myAvatar, me)
            Spacer(Modifier.width(24.dp))
            Person(r.theirAvatar, target)
        }
        Spacer(Modifier.height(18.dp))
        ScoreRing(a.score)
        Spacer(Modifier.height(10.dp))
        Text(
            if (r.isSelf) tx("ui_this_is_your_own_profi") else tx(TasteCompat.tierKey(a.score)),
            fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        if (a.dataLabel.isNotEmpty() && !r.isSelf) {
            Text(
                a.dataLabel, color = s.onSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
            )
        }
        if (!r.isSelf && a.breakdown.isNotEmpty()) {
            SectionHeader(tx("cmp_breakdown"), Modifier.fillMaxWidth())
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for ((key, label) in listOf("artists" to tx("cmp_by_artists"), "genres" to tx("cmp_by_genres"), "tracks" to tx("cmp_by_tracks"), "albums" to tx("cmp_by_albums"))) {
                    val v = a.breakdown[key] ?: continue
                    BreakdownBar(label, v)
                }
            }
        }
        if (a.sharedGenres.isNotEmpty()) {
            SectionHeader(tx("ui_your_musical_genres"), Modifier.fillMaxWidth())
            FlowRow(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (g in a.sharedGenres) M3Chip(label = g, selected = true, onSelected = null, compact = true)
            }
        }
        val top = a.topMatch
        if (top != null && !r.isSelf) {
            SectionHeader(tx("ui_shared_top_artist"), Modifier.fillMaxWidth())
            TopMatchCard(top, me = me, them = target)
        }
        val tabs = ArrayList<Pair<String, List<SharedMatch>>>()
        if (a.sharedArtists.isNotEmpty()) tabs.add(tx("ui_shared_artists") to a.sharedArtists)
        if (a.sharedTracks.isNotEmpty()) tabs.add(tx("ui_shared_tracks") to a.sharedTracks)
        if (a.sharedAlbums.isNotEmpty()) tabs.add(tx("ui_shared_albums") to a.sharedAlbums)
        if (tabs.isEmpty()) {
            if (!r.isSelf) M3EmptyState(Icons.Rounded.ErrorOutline, tx("ui_no_shared_artists_foun"))
        } else {
            Spacer(Modifier.height(10.dp))
            val shown = tab.coerceAtMost(tabs.lastIndex)
            if (tabs.size > 1) {
                val icons = tabs.map {
                    when (it.first) {
                        tx("ui_shared_tracks") -> Icons.Rounded.MusicNote
                        tx("ui_shared_albums") -> Icons.Rounded.Album
                        else -> Icons.Rounded.Mic
                    }
                }
                M3TabSwitch(tabs.map { it.first }, shown, { tab = it }, icons = icons)
            }
            else SectionHeader(tabs[0].first, Modifier.fillMaxWidth())
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp)) {
                tabs[shown].second.forEachIndexed { i, m -> MatchRow(i, m, showBoth = !r.isSelf, them = target) }
            }
        }
    }
}

@Composable
private fun Person(avatar: String, name: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        M3ShapedBox(Modifier.size(84.dp), seed = name) { M3NetImage(avatar, 84.dp, seed = name) }
        Spacer(Modifier.height(6.dp))
        Text(name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(100.dp), textAlign = TextAlign.Center)
    }
}

@Composable
private fun ScoreRing(score: Double) {
    val s = MaterialTheme.colorScheme
    val progress = remember { Animatable(0f) }
    LaunchedEffect(score) { progress.animateTo(score.toFloat().coerceIn(0f, 1f), tween(1100, easing = FastOutSlowInEasing)) }
    val track = s.primary.copy(alpha = 0.15f)
    val fill = s.primary
    Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2
            val sz = Size(size.width - stroke, size.height - stroke)
            drawArc(track, -90f, 360f, false, Offset(inset, inset), sz, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(fill, -90f, 360f * progress.value, false, Offset(inset, inset), sz, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text("${(progress.value * 100).toInt()}%", fontWeight = FontWeight.Black, fontSize = 34.sp, color = s.primary)
    }
}

@Composable
private fun BreakdownBar(label: String, value: Double) {
    val s = MaterialTheme.colorScheme
    val v = value.toFloat().coerceIn(0f, 1f)
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text("${(v * 100).toInt()}%", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = s.primary)
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(s.primary.copy(alpha = 0.15f))) {
            Box(Modifier.fillMaxWidth(v.coerceAtLeast(0.02f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(s.primary))
        }
    }
}

@Composable
private fun MatchRow(index: Int, m: SharedMatch, showBoth: Boolean, them: String = "") {
    val trailing = if (showBoth && (m.myPlays > 0 || m.theirPlays > 0)) "${fmtCompact(m.myPlays)} · ${fmtCompact(m.theirPlays)}"
    else if (m.myPlays > 0) fmtCompact(m.myPlays) else ""
    val typeKey = when (m.type) {
        "track" -> "tracks"
        "album" -> "albums"
        else -> "artists"
    }
    var open by remember { mutableStateOf(false) }
    ItemTile(index, m.name, m.artist, trailing, m.imageUrl, null, type = typeKey, artist = m.artist) {
        // With both play counts the item first shows the side by side comparison (as in the original app).
        if (showBoth) open = true else DetailLauncher.open(typeKey, m.name, m.artist)
    }
    if (open) SharedItemSheet(m, typeKey, them) { open = false }
}

/** One shared item: both play counts as bars, a short takeaway and a way to its page. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SharedItemSheet(m: SharedMatch, typeKey: String, them: String, onDismiss: () -> Unit) {
    val s = MaterialTheme.colorScheme
    val settings = com.sanobld.laststats.AppContainer.instance.settings
    val me = settings.get(com.sanobld.laststats.data.local.Prefs.username)
    val maxPlays = maxOf(m.myPlays, m.theirPlays, 1)
    val insight = when {
        m.myPlays == 0 || m.theirPlays == 0 -> tx("ui_play_count_unavailable")
        m.myPlays.toDouble() / m.theirPlays > 1.3 ->
            tx("ui_you_listen_to_this_x_m", mapOf("x" to oneDecimal(m.myPlays.toDouble() / m.theirPlays), "theirUsern" to them))
        m.theirPlays.toDouble() / m.myPlays > 1.3 ->
            tx("ui_listens_to_this_x_more", mapOf("theirUsern" to them, "x" to oneDecimal(m.theirPlays.toDouble() / m.myPlays)))
        else -> tx("ui_you_both_listen_to_thi")
    }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = s.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val pic by com.sanobld.laststats.ui.components.rememberResolvedImage(typeKey, m.name, m.artist, m.imageUrl)
            M3ShapedBox(Modifier.size(112.dp), seed = m.name) { M3NetImage(pic, 112.dp, seed = m.name) }
            Spacer(Modifier.height(14.dp))
            if (m.myPlays > 0 && m.theirPlays > 0) {
                Text(tx("ui_you_both_love"), style = MaterialTheme.typography.labelMedium, color = s.primary, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(4.dp))
            }
            Text(
                m.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (m.artist.isNotEmpty() && typeKey != "artists") {
                Text(m.artist, style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(20.dp))
            CompareBar(me, m.myPlays, maxPlays, s.primary)
            Spacer(Modifier.height(12.dp))
            CompareBar(them, m.theirPlays, maxPlays, s.tertiary)
            Spacer(Modifier.height(16.dp))
            Text(insight, style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            androidx.compose.material3.Button(
                onClick = { onDismiss(); DetailLauncher.open(typeKey, m.name, m.artist) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(L.commonSeeMore, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun CompareBar(label: String, plays: Int, maxPlays: Int, color: androidx.compose.ui.graphics.Color) {
    val s = MaterialTheme.colorScheme
    val target = if (maxPlays > 0) (plays.toFloat() / maxPlays).coerceIn(0f, 1f) else 0f
    val v = remember { Animatable(0f) }
    LaunchedEffect(target) { v.animateTo(target, tween(700, easing = FastOutSlowInEasing)) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tx("ui_plays", mapOf("plays" to "$plays")), style = MaterialTheme.typography.labelLarge, color = s.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(s.surfaceContainerHighest)) {
            Box(Modifier.fillMaxWidth(v.value.coerceAtLeast(0.02f)).height(12.dp).clip(RoundedCornerShape(6.dp)).background(color))
        }
    }
}

private fun oneDecimal(v: Double): String {
    val r = kotlin.math.round(v * 10) / 10.0
    return if (r == kotlin.math.floor(r)) "${r.toLong()}.0" else r.toString()
}

/** The favourite shared artist, big: a large picture, who listens to it how much, one tap for the comparison. */
@Composable
private fun TopMatchCard(m: SharedMatch, me: String, them: String) {
    val s = MaterialTheme.colorScheme
    val typeKey = when (m.type) { "track" -> "tracks"; "album" -> "albums"; else -> "artists" }
    val pic by com.sanobld.laststats.ui.components.rememberResolvedImage(typeKey, m.name, m.artist, m.imageUrl)
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(shape).background(s.primaryContainer)
            .clickable { open = true }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        M3ShapedBox(Modifier.size(96.dp), seed = m.name) { M3NetImage(pic, 96.dp, seed = m.name) }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(m.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = s.onPrimaryContainer, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (m.artist.isNotEmpty() && typeKey != "artists") {
                Text(m.artist, style = MaterialTheme.typography.bodyMedium, color = s.onPrimaryContainer.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlaysPill(me, m.myPlays)
                PlaysPill(them, m.theirPlays)
            }
        }
    }
    if (open) SharedItemSheet(m, typeKey, them) { open = false }
}

@Composable
private fun PlaysPill(label: String, plays: Int) {
    val s = MaterialTheme.colorScheme
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(s.onPrimaryContainer.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = s.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 70.dp))
        Spacer(Modifier.width(6.dp))
        Text(fmtCompact(plays), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = s.onPrimaryContainer)
    }
}
