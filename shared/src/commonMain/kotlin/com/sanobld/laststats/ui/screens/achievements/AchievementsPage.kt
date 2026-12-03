package com.sanobld.laststats.ui.screens.achievements

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.nowSeconds
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.ScrobblesStore
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.model.AchievementInput
import com.sanobld.laststats.data.model.AchievementProgress
import com.sanobld.laststats.data.model.AchvCategory
import com.sanobld.laststats.data.model.UserProfile
import com.sanobld.laststats.data.model.tierLabel
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.domain.AchievementsEngine
import com.sanobld.laststats.domain.AchievementsExtras
import com.sanobld.laststats.ui.components.M3CookieBadge
import com.sanobld.laststats.ui.components.M3LinearProgress
import com.sanobld.laststats.ui.components.M3PressCard
import com.sanobld.laststats.ui.components.M3SegmentTile
import com.sanobld.laststats.ui.components.M3Spinner
import com.sanobld.laststats.ui.components.PageScaffold
import com.sanobld.laststats.ui.navigation.AchievementsLauncher
import com.sanobld.laststats.ui.navigation.NavController
import com.sanobld.laststats.ui.theme.m3Clickable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.toLocalDateTime

/** Lets any screen open the achievements page through [AchievementsLauncher]. */
@Composable
fun InstallAchievementsOpener(nav: NavController) {
    DisposableEffect(nav) {
        AchievementsLauncher.opener = { username ->
            nav.push("achievements:$username") { AchievementsPage(username, it) }
        }
        onDispose { AchievementsLauncher.opener = null }
    }
}

/** Rows slide up and fade in one after the other. */
@Composable
private fun StaggerIn(index: Int, content: @Composable () -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(320, delayMillis = (index.coerceAtMost(12)) * 40))
    }
    Box(Modifier.graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 24f }) { content() }
}

private class AchvData(val info: UserProfile, val list: List<AchievementProgress>, val isSelf: Boolean)

private suspend fun loadAchievements(service: LastFmService, username: String, me: String): AchvData? = try {
    val isSelf = username.isEmpty() || username.equals(me, ignoreCase = true)
    val info = service.getUserInfo(if (isSelf) null else username)
    if (info == null) null else {
        val now = nowSeconds()
        val total = info.playCount.toInt()
        val weekly = AchievementsEngine.weeklyAverage(total, info.registeredAt, now)
        val years = AchievementsEngine.yearsRegistered(info.registeredAt, now)
        // Streak and marathon need every timestamp, only known for the synced own account.
        var streak = 0
        var day = 0
        if (isSelf) {
            val r = withContext(Dispatchers.Default) {
                AchievementsEngine.computeStreakAndMarathon(
                    ScrobblesStore.getCachedYears().asSequence().flatMap { y -> (ScrobblesStore.getTimestamps(y) ?: emptyList()).asSequence() },
                )
            }
            streak = r.bestStreakDays
            day = r.bestDayScrobbles
        }
        var list = AchievementsEngine.computeAchievements(
            AchievementInput(
                totalScrobbles = total,
                artistCount = info.artistCount.toInt(),
                albumCount = info.albumCount.toInt(),
                trackCount = info.trackCount.toInt(),
                yearsRegistered = years,
                weeklyAvg = weekly,
                bestStreakDays = streak,
                bestDayScrobbles = day,
                friendsCount = AchievementsExtras.friendsCount(),
                comparisonsCount = AchievementsExtras.comparisonsCount(),
            ),
        )
        // Friends have no raw history, and social and comparison counts are about the own account.
        if (!isSelf) {
            list = list.filter {
                it.def.category != AchvCategory.Streak && it.def.category != AchvCategory.Marathon &&
                    it.def.category != AchvCategory.Social && it.def.category != AchvCategory.Comparisons
            }
        }
        AchvData(info, list, isSelf)
    }
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}

private fun categoryDescription(c: AchvCategory): String = when (c) {
    AchvCategory.Listening -> L.achvDescListening
    AchvCategory.Artists -> L.achvDescArtists
    AchvCategory.Albums -> L.achvDescAlbums
    AchvCategory.Tracks -> L.achvDescTracks
    AchvCategory.Loyalty -> L.achvDescLoyalty
    AchvCategory.Pace -> L.achvDescPace
    AchvCategory.Streak -> L.achvDescStreak
    AchvCategory.Marathon -> L.achvDescMarathon
    AchvCategory.Social -> L.achvDescSocial
    AchvCategory.Comparisons -> L.achvDescComparisons
}

/** Level, profile tier and one card per category. [username] is empty for the own account. */
@Composable
fun AchievementsPage(username: String, nav: NavController) {
    val settings = AppContainer.instance.settings
    val me by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val secret by settings.collectAsState(Prefs.secretKey)
    val sessionKey by settings.collectAsState(Prefs.sessionKey)
    val service = remember(me, apiKey, secret, sessionKey) { LastFmService(apiKey, me, secret, sessionKey) }
    var reload by remember { mutableStateOf(0) }
    var loading by remember(username, reload) { mutableStateOf(true) }
    var data by remember(username, reload) { mutableStateOf<AchvData?>(null) }

    LaunchedEffect(username, service, reload) {
        loading = true
        data = loadAchievements(service, username, me)
        loading = false
    }

    val d = data
    PageScaffold(
        title = if (d == null) L.achvTitle else "${L.achvTitle} · ${L.achvUnlocked(d.list.count { it.unlocked }, d.list.size)}",
        onBack = { nav.pop() },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { M3Spinner() }
                d == null -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(L.commonNoResults, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    TextButton(onClick = { reload++ }) { Text(L.commonRetry) }
                }
                else -> AchievementsContent(d, nav)
            }
        }
    }
}

@Composable
private fun AchievementsContent(d: AchvData, nav: NavController) {
    val scheme = MaterialTheme.colorScheme
    val total = d.info.playCount.toInt()
    val unlocked = d.list.count { it.unlocked }
    val myTier = AchievementsEngine.profileTier(unlocked)
    val level = AchievementsEngine.accountLevel(total)
    val from = AchievementsEngine.levelThreshold(level)
    val to = AchievementsEngine.levelThreshold(level + 1)
    val ratio = if (to > from) (total - from).toFloat() / (to - from) else 0f
    val avatar = d.info.image.real
    val byCat = AchievementsEngine.byCategory(d.list).filter { it.value.isNotEmpty() }
    val cats = byCat.keys.toList()

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 32.dp),
    ) {
        M3PressCard(
            color = scheme.primaryContainer,
            padding = 20.dp,
            onClick = if (d.isSelf) ({ nav.push("level_history") { LevelHistoryPage(it) } }) else null,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AchvTierBadge(myTier, 76.dp, avatarUrl = avatar)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tx("lvl", mapOf("n" to "$level")),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (d.isSelf) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.ChevronRight, null, tint = scheme.onPrimaryContainer)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    M3LinearProgress(
                        value = ratio.coerceIn(0f, 1f),
                        minHeight = 8.dp,
                        color = scheme.primary,
                        backgroundColor = scheme.onPrimaryContainer.copy(alpha = 0.15f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "$total / $to",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        cats.forEachIndexed { i, cat ->
            StaggerIn(i) {
                M3SegmentTile(i, cats.size) {
                    CategoryCard(cat, byCat.getValue(cat)) {
                        nav.push("achievements_cat:$cat") { CategoryDetailPage(cat, byCat.getValue(cat), it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(category: AchvCategory, items: List<AchievementProgress>, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val summary = AchievementsEngine.summarizeCategory(items)
    val icon = items.first().def.icon
    Row(
        Modifier.fillMaxWidth().m3Clickable(onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AchvTierBadge(summary.tier, 48.dp, icon = icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(categoryLabel(category), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                categoryDescription(category),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        val next = summary.next
        Text(
            if (next == null) "${summary.current} · ${tierLabel(summary.tier)}" else "${summary.current} / ${next.def.threshold}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = scheme.onSecondaryContainer,
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(scheme.secondaryContainer)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Icon(Icons.Rounded.ChevronRight, null, tint = scheme.onSurfaceVariant)
    }
}

/** Every milestone of one category. A tap opens the badge viewer. */
@Composable
private fun CategoryDetailPage(category: AchvCategory, items: List<AchievementProgress>, nav: NavController) {
    var viewer by remember { mutableStateOf<AchievementProgress?>(null) }
    val icon = items.first().def.icon
    PageScaffold(title = categoryLabel(category), onBack = { nav.pop() }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 32.dp),
            ) {
                Text(
                    categoryDescription(category),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
                )
                items.forEachIndexed { i, a ->
                    StaggerIn(i) {
                        // An unlocked milestone uses the primary container, like a selected row.
                        M3SegmentTile(i, items.size, selected = a.unlocked) {
                            MilestoneTile(a, icon) { viewer = a }
                        }
                    }
                }
            }
        }
    }
    val v = viewer
    if (v != null) AchvCardViewer(v, icon) { viewer = null }
}

@Composable
private fun MilestoneTile(a: AchievementProgress, icon: ImageVector, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ratio = (a.current.toFloat() / a.def.threshold).coerceIn(0f, 1f)
    val fg = if (a.unlocked) scheme.onPrimaryContainer else scheme.onSurface
    val soft = if (a.unlocked) scheme.onPrimaryContainer.copy(alpha = 0.75f) else scheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().m3Clickable(onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AchvTierBadge(a.def.tier, 48.dp, icon = icon, dim = !a.unlocked)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tierLabel(a.def.tier),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (a.unlocked) fg else scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            M3LinearProgress(
                value = ratio,
                minHeight = 8.dp,
                color = scheme.primary,
                backgroundColor = if (a.unlocked) scheme.onPrimaryContainer.copy(alpha = 0.15f) else scheme.surfaceContainerHighest,
            )
            Spacer(Modifier.height(6.dp))
            Text("${a.current} / ${a.def.threshold}", style = MaterialTheme.typography.labelMedium, color = soft)
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            if (a.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock, null,
            tint = if (a.unlocked) scheme.primary else scheme.onSurfaceVariant,
        )
    }
}

/** Day each level was reached, newest first. Needs the full local history, so own account only. */
@Composable
private fun LevelHistoryPage(nav: NavController) {
    val scheme = MaterialTheme.colorScheme
    val history by produceState<List<Pair<Int, Long>>?>(null) {
        value = withContext(Dispatchers.Default) {
            val all = ScrobblesStore.getCachedYears().flatMap { y -> ScrobblesStore.getTimestamps(y) ?: emptyList() }.sorted()
            val out = ArrayList<Pair<Int, Long>>()
            var last = 0
            for (i in all.indices) {
                val lvl = AchievementsEngine.accountLevel(i + 1)
                if (lvl > last) {
                    out.add(lvl to all[i])
                    last = lvl
                }
            }
            out.reversed()
        }
    }
    PageScaffold(title = tx("lvl_history"), onBack = { nav.pop() }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
            val list = history
            when {
                list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { M3Spinner() }
                list.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(tx("ui_not_enough_data_yet_sy"), textAlign = TextAlign.Center, color = scheme.onSurfaceVariant)
                }
                else -> LazyColumn(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                    itemsIndexed(list) { i, (level, ts) ->
                        StaggerIn(i) {
                            M3SegmentTile(i, list.size) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    M3CookieBadge(color = scheme.primaryContainer, size = 44.dp) {
                                        Text("$level", color = scheme.onPrimaryContainer, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Text(tx("ui_level", mapOf("level" to "$level")), modifier = Modifier.weight(1f))
                                    Text(dateLabel(ts), color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun dateLabel(ts: Long): String {
    val d = kotlinx.datetime.Instant.fromEpochSeconds(ts)
        .toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()).date
    return "${d.dayOfMonth.toString().padStart(2, '0')}/${d.monthNumber.toString().padStart(2, '0')}/${d.year}"
}
