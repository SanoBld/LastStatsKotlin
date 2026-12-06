package com.sanobld.laststats.ui.screens.dashboard

import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import com.sanobld.laststats.core.launchSafely
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState as collectFlowAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.laststats.ui.navigation.currentNav
import com.sanobld.laststats.ui.navigation.AchievementsLauncher
import com.sanobld.laststats.ui.navigation.AppTab
import com.sanobld.laststats.ui.navigation.openSettings
import com.sanobld.laststats.ui.navigation.ProfileLauncher
import com.sanobld.laststats.ui.screens.qr.openQrScanner
import com.sanobld.laststats.ui.screens.recap.openRecapStory
import com.sanobld.laststats.ui.screens.recap.openYearRecap
import com.sanobld.laststats.ui.screens.settings.ConnectionsPage
import com.sanobld.laststats.ui.screens.settings.SettingsLogic
import com.sanobld.laststats.data.local.StorageManager
import androidx.compose.material.icons.rounded.Celebration
import kotlinx.coroutines.launch
import com.sanobld.laststats.ui.screens.home.HomeUpdate
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.DataSource
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.fmtCompact
import com.sanobld.laststats.core.fmtTrackDateLocal
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.data.repository.FriendEntry
import com.sanobld.laststats.domain.AchievementsEngine
import com.sanobld.laststats.domain.GreetingEngine
import com.sanobld.laststats.ui.components.M3EmptyState
import com.sanobld.laststats.ui.components.M3LabelButton
import com.sanobld.laststats.ui.components.M3NetImage
import com.sanobld.laststats.ui.components.M3PressCard
import com.sanobld.laststats.ui.components.M3Refresh
import com.sanobld.laststats.ui.components.showTrackMenu
import com.sanobld.laststats.ui.theme.m3Clickable
import com.sanobld.laststats.ui.components.SkeletonLayout
import com.sanobld.laststats.ui.components.SkeletonList
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Home tab: header, stat cards, now playing, recent plays, friends and period highlights. */
@Composable
fun DashboardPage() {
    val container = AppContainer.instance
    val settings = container.settings
    val username by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val secret by settings.collectAsState(Prefs.secretKey)
    val sessionKey by settings.collectAsState(Prefs.sessionKey)
    val scope = rememberCoroutineScope()
    val vm = remember(username, apiKey, secret, sessionKey) {
        DashboardViewModel(LastFmService(apiKey, username, secret, sessionKey), username, scope)
    }
    // "Colour from the music": the theme takes the main colour of the cover that is playing
    val useMusicColour by settings.collectAsState(Prefs.useNowPlayingColor)
    val npState by vm.state.collectFlowAsState()
    val np = npState.nowPlaying
    LaunchedEffect(useMusicColour, np?.name, np?.artist) {
        if (!useMusicColour) {
            container.state.setAccentOverride(null)
            return@LaunchedEffect
        }
        if (np == null) {
            if (!settings.get(Prefs.keepLastArtworkColor)) {
                val fb = settings.get(Prefs.nowPlayingFallbackColor)
                container.state.setAccentOverride(if (fb.isNotEmpty()) com.sanobld.laststats.ui.theme.accentFromString(fb) else null)
            }
            return@LaunchedEffect
        }
        val url = try {
            com.sanobld.laststats.data.remote.ImageService.resolveTrack(np.name, np.artist, np.image.real.ifEmpty { null })
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            np.image.real
        }
        val c = com.sanobld.laststats.ui.theme.ArtworkColor.seedOf(url)
        if (c != null) {
            container.state.setAccentOverride(c)
            settings.put(Prefs.lastArtworkColor, com.sanobld.laststats.ui.theme.colorToHex(c))
        }
    }
    DisposableEffect(vm) {
        vm.start()
        onDispose { vm.stop() }
    }
    val state by vm.state.collectFlowAsState()

    AnimatedContent(
        targetState = when {
            state.loading -> 0
            state.error != null -> 1
            else -> 2
        },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "dash",
    ) { phase ->
        when (phase) {
            0 -> SkeletonList(layout = SkeletonLayout.Charts, header = true)
            1 -> DashboardError(message = state.error.orEmpty(), onRetry = { vm.refresh() })
            else -> DashboardContent(state, vm.service, onRefresh = { vm.refresh().join() }, onNewsSeen = vm::markNewsSeen)
        }
    }
}

@Composable
private fun DashboardError(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        M3EmptyState(icon = Icons.Rounded.ErrorOutline, message = message)
        Spacer(Modifier.height(8.dp))
        M3LabelButton(label = L.commonRetry, onClick = onRetry)
    }
}

@Composable
private fun DashboardContent(state: DashboardState, service: LastFmService, onRefresh: suspend () -> Unit, onNewsSeen: (Collection<String>) -> Unit) {
    val nav = currentNav()
    val update by HomeUpdate.info.collectFlowAsState()
    val showBadge by AppContainer.instance.settings.collectAsState(Prefs.showNewsBadge)
    val container = AppContainer.instance
    val settings = container.settings
    val scheme = MaterialTheme.colorScheme
    val showNow by settings.collectAsState(Prefs.showNowPlaying)
    val showStats by settings.collectAsState(Prefs.showStats)
    val showRecent by settings.collectAsState(Prefs.showRecent)
    val showFriends by settings.collectAsState(Prefs.showFriends)
    val cards by settings.collectAsState(Prefs.statCards)
    val showFavorites by settings.collectAsState(Prefs.showFavoritesStat)
    val nickname by settings.collectAsState(Prefs.displayName)
    val achievements by settings.collectAsState(Prefs.achievementsEnabled)
    val showDiscover by settings.collectAsState(Prefs.showDiscover)
    val infinite by settings.collectAsState(Prefs.infiniteScroll)
    val smart by settings.collectAsState(Prefs.discoverSmart)
    val solo by settings.collectAsState(Prefs.discoverSolo)
    val savedSources by settings.collectAsState(Prefs.discoverSources)
    val discoverSources = remember(savedSources) { loadDiscoverSources() }
    val favoritesEnabled = DataSource.lb || settings.get(Prefs.sessionKey).isNotEmpty()
    val savedOrder by settings.collectAsState(Prefs.sectionOrder)
    val order = remember(savedOrder) { SettingsLogic.migrateSectionOrder(savedOrder) }
    var showMenu by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    val menuScope = rememberCoroutineScope()
    val headerUrl = rememberHeaderImageUrl(state, service)
    LaunchedEffect(state.nowPlaying?.name, state.nowPlaying?.artist) { com.sanobld.laststats.system.WidgetService.pushNowPlaying(state.nowPlaying) }
    val ids = cards.ifEmpty { DefaultStatCards }
    val statCards = remember(state, ids, favoritesEnabled, showFavorites) { buildStatCards(ids, state, favoritesEnabled, showFavorites) }
    val user = state.user
    val name = user?.name.orEmpty()
    val bigName = nickname.ifEmpty { name }

    M3Refresh(onRefresh = { onRefresh() }) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp + com.sanobld.laststats.ui.navigation.LocalBottomBarSpace.current)) {
            item(key = "header") {
                val openNews = {
                    nav.push("news") { n ->
                        NewsPage(
                            items = state.news,
                            update = update,
                            seen = AppContainer.instance.settings.get(Prefs.newsSeen).toSet(),
                            onSeen = { ids -> onNewsSeen(ids) },
                            onBack = { n.pop() },
                            onOpen = { d -> n.push("notification_detail") { n2 -> NotificationDetailPage(d, onBack = { n2.pop() }, onOpenRecap = { period -> com.sanobld.laststats.ui.screens.recap.openRecapStory(n2, period) }) } },
                        )
                    }
                }
                Header(
                    state, bigName, realName = if (nickname.isEmpty()) user?.realName.orEmpty() else "", showLevel = achievements,
                    bell = (state.unreadNews > 0 || update != null) && showBadge, unread = state.unreadNews + (if (update != null) 1 else 0), onBell = openNews,
                    headerUrl = headerUrl, onAvatar = { showMenu = true }, onYearRecap = { openYearRecap(nav) },
                )
            }
            if (state.offline) {
                item(key = "offline") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(20.dp)).background(scheme.errorContainer).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.CloudOff, null, tint = scheme.onErrorContainer, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(tx("dash_offline_cache"), color = scheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (showNow && state.nowPlaying != null) {
                item(key = "now") {
                    com.sanobld.laststats.ui.theme.M3Reveal(once = "dash:now", delayMs = 90) {
                        Column {
                            SectionTitle(tx("dash_nowplay"))
                            NowPlayingCard(state.nowPlaying)
                        }
                    }
                }
            }
            for (id in order) {
                when (id) {
                    "stats" -> {
                if (showStats) {
                    item(key = "stats") {
                        com.sanobld.laststats.ui.theme.M3Reveal(once = "dash:stats", delayMs = 120 + 30 * order.indexOf("stats").coerceAtLeast(0)) {
                        Column {
                        SectionTitle(tx("dash_stats"))
                        if (statCards.isEmpty()) {
                            M3EmptyState(Icons.Rounded.Equalizer, L.dashStats)
                        } else {
                            StatGrid(statCards)
                        }
                        }
                        }
                    }
                }
                    }
                    "recent" -> {
                if (showRecent) {
                    item(key = "recent_title") { com.sanobld.laststats.ui.theme.M3Reveal(once = "dash:recent", delayMs = 120 + 30 * order.indexOf("recent").coerceAtLeast(0)) { SectionTitle(tx("dash_recent")) } }
                    if (state.recent.isEmpty()) {
                        item(key = "recent_empty") { M3EmptyState(Icons.Rounded.Equalizer, tx("dash_recent")) }
                    } else {
                        itemsIndexed(state.recent.take(10), key = { i, it -> "r_${i}_" + it.name + it.artist + it.playedAt }) { i, t ->
                            com.sanobld.laststats.ui.theme.M3Reveal(once = "dash:recent:$i", delayMs = 120 + 30 * order.indexOf("recent").coerceAtLeast(0) + 40 + i * 35) {
                            RecentRow(t.name, t.artist, t.image.real, t.nowPlaying, fmtTrackDateLocal(t.playedAt, t.playedAtText)) {
                                com.sanobld.laststats.ui.navigation.DetailLauncher.open("tracks", t.name, t.artist)
                            }
                            }
                        }
                    }
                }
                    }
                    "discover" -> {
                if (showDiscover) {
                    item(key = "discover") {
                        com.sanobld.laststats.ui.theme.M3Reveal(once = "dash:discover", delayMs = 120 + 30 * order.indexOf("discover").coerceAtLeast(0)) {
                        Column {
                        Spacer(Modifier.height(20.dp))
                        DiscoverSection(
                            service = service, topArtist = state.topArtist?.name.orEmpty(), country = user?.country.orEmpty(),
                            sources = discoverSources, infiniteScroll = infinite, smartOrder = smart, soloSources = solo,
                            onOpen = { type, name, artist -> com.sanobld.laststats.ui.navigation.DetailLauncher.open(type, name, artist) },
                        )
                        }
                        }
                    }
                }
                    }
                    "friends" -> {
                if (showFriends) {
                    item(key = "friends") {
                        com.sanobld.laststats.ui.theme.M3Reveal(once = "dash:friends", delayMs = 120 + 30 * order.indexOf("friends").coerceAtLeast(0)) {
                        Column {
                        SectionTitle(if (DataSource.lb) L.dashFriendsActivity else L.dashFriends)
                        if (state.friends.isEmpty()) {
                            Text(L.dashNoFriends, Modifier.padding(horizontal = 20.dp), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        } else {
                            FriendsRow(state.friends)
                        }
                        }
                        }
                    }
                }
                    }
                    "chart" -> item(key = "chart") { com.sanobld.laststats.ui.theme.M3Reveal(once = "dash:chart", delayMs = 120 + 30 * order.indexOf("chart").coerceAtLeast(0)) { DashChartSection(service) } }
                }
            }
        }
    }
    val uname = settings.get(Prefs.username)
    if (showMenu) {
        ProfileMenu(
            state, uname, state.unreadNews + (if (update != null) 1 else 0),
            onDismiss = { showMenu = false },
            onPick = { id ->
                showMenu = false
                when (id) {
                    "news" -> {
                        nav.push("news") { n ->
                            NewsPage(
                                items = state.news,
                                update = update,
                                seen = AppContainer.instance.settings.get(Prefs.newsSeen).toSet(),
                            onSeen = { ids -> onNewsSeen(ids) },
                                onBack = { n.pop() },
                                onOpen = { d -> n.push("notification_detail") { n2 -> NotificationDetailPage(d, onBack = { n2.pop() }, onOpenRecap = { period -> openRecapStory(n2, period) }) } },
                            )
                        }
                    }
                    "recap" -> openRecapStory(nav, 1)
                    "year_recap" -> openYearRecap(nav)
                    "achievements" -> AchievementsLauncher.open()
                    "qrscan" -> nav.openQrScanner { ProfileLauncher.open(it) }
                    "connections" -> nav.push("connections") { n -> ConnectionsPage(n, uname) }
                    "refresh" -> menuScope.launch { onRefresh() }
                    "reset" -> showReset = true
                    "settings" -> nav.openSettings()
                    "my_profile", "profile" -> ProfileLauncher.open(uname)
                }
            },
        )
    }
    if (showReset) {
        ResetCacheDialog(
            onConfirm = {
                showReset = false
                menuScope.launchSafely {
                    StorageManager.clearAllCaches()
                    onRefresh()
                }
            },
            onDismiss = { showReset = false },
        )
    }
}

@Composable
private fun Header(state: DashboardState, bigName: String, realName: String, showLevel: Boolean, bell: Boolean, unread: Int, onBell: () -> Unit, headerUrl: String, onAvatar: () -> Unit, onYearRecap: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val user = state.user
    val now = remember(state.greetSeed) { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }
    val registered = user?.registeredAt ?: 0L
    val registeredDate = if (registered > 0) Instant.fromEpochSeconds(registered).toLocalDateTime(TimeZone.currentSystemDefault()).date else null
    val greeting = remember(state, bigName, now) {
        GreetingEngine.choose(
            name = bigName, now = now, registeredUnix = registered, registeredAt = registeredDate,
            total = state.total, avgPerDay = state.avgPerDay, nowPlaying = state.nowPlaying != null,
            friends = state.friends.map { GreetingEngine.FriendCount(it.username, it.playCount) },
            countryCode = "", seed = state.greetSeed,
        )
    }
    val topInset = androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxWidth().height(176.dp + topInset)) {
        HeaderBackground(headerUrl, state.nowPlaying)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))))
        if (yearRecapSeason()) {
            // Bubble that pops in with a bounce (Metrolist style) from January 1st, midnight
            val pop = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(350)
                pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 380f))
            }
            val wiggle = com.sanobld.laststats.ui.theme.rememberLoop(2400)
            Row(
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)
                    .graphicsLayer {
                        val k = pop.value
                        scaleX = k
                        scaleY = k
                        alpha = k.coerceIn(0f, 1f)
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)
                        rotationZ = kotlin.math.sin(wiggle.value * 2f * kotlin.math.PI.toFloat()) * 2.5f
                    }
                    .shadow(6.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(scheme.primary).clickable(onClick = onYearRecap).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Celebration, null, tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                val y = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year - 1
                Text(tx("yr_bubble", mapOf("year" to "$y")), color = scheme.onPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (bell) {
            // Bell with a real M3 badge sitting on its corner
            Box(
                Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 18.dp).size(44.dp).clip(CircleShape)
                    .background(scheme.primaryContainer.copy(alpha = 0.85f)).clickable(onClick = onBell),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.BadgedBox(
                    badge = {
                        androidx.compose.material3.Badge(containerColor = scheme.primary, contentColor = scheme.onPrimary) {
                            Text(if (unread > 9) "9+" else unread.toString())
                        }
                    },
                ) {
                    Icon(Icons.Rounded.Notifications, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                }
            }
        }
        // Room on the right for the bell, so a long greeting never runs under it
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = if (bell) 68.dp else 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            val avatar = user?.image?.real.orEmpty()
            // The profile picture in the same Material You shape as every other picture
            Box(Modifier.m3Clickable(onAvatar, shape = CircleShape)) {
                // Always the Material cookie (index 0) in "mix" mode; a single shape picked in the settings still wins
                M3NetImage(
                    url = avatar, size = 64.dp, seed = bigName, shapeIndex = 0,
                    fallback = {
                        Box(Modifier.fillMaxSize().background(scheme.primary.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    },
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(tx(greeting.key, greeting.args), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (realName.isNotEmpty()) Text(realName, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                if (showLevel) {
                    val level = AchievementsEngine.accountLevel(state.total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                    Text(tx("ui_lvl", mapOf("level" to level.toString())), color = Color.White, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(50)).background(scheme.primary.copy(alpha = 0.85f)).padding(horizontal = 10.dp, vertical = 3.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun NowPlayingCard(t: com.sanobld.laststats.data.model.Track) {
    val scheme = MaterialTheme.colorScheme
    M3PressCard(
        Modifier.padding(horizontal = 16.dp), color = scheme.primaryContainer, padding = 12.dp,
        onLongClick = { showTrackMenu(name = t.name, artist = t.artist) },
        onClick = { com.sanobld.laststats.ui.navigation.DetailLauncher.open("tracks", t.name, t.artist) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Last.fm often sends no cover for the song playing: look it up like everywhere else
            val art by com.sanobld.laststats.ui.components.rememberResolvedImage("tracks", t.name, t.artist, t.image.real)
            M3NetImage(url = art, size = 64.dp, seed = t.name + t.artist)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t.artist, style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (t.album.isNotEmpty()) Text(t.album, style = MaterialTheme.typography.bodySmall, color = scheme.onPrimaryContainer.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.Equalizer, null, tint = scheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun StatGrid(cards: List<StatCardData>) {
    val nav = com.sanobld.laststats.ui.navigation.currentNav()
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // A card left alone on the last line takes the whole width, no empty hole beside it
                row.forEach { c -> DashStatCard(c, Modifier.weight(1f), onClick = openTarget(c.target, nav)) }
            }
        }
    }
}

@Composable
private fun RecentRow(name: String, artist: String, image: String, playing: Boolean, date: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp)
            .m3Clickable(onClick = onClick, onLongClick = { showTrackMenu(name = name, artist = artist) }, shape = RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Same resolver as the history page: ListenBrainz and plain Last.fm rows often come without a cover.
        val art by com.sanobld.laststats.ui.components.rememberResolvedImage("tracks", name, artist, image)
        M3NetImage(url = art, size = 48.dp, seed = name + artist)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (playing) Icon(Icons.Rounded.Equalizer, null, tint = scheme.primary)
        else if (date.isNotEmpty()) Text(date, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
    }
}

@Composable
private fun FriendsRow(friends: List<FriendEntry>) {
    val scheme = MaterialTheme.colorScheme
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(friends, key = { it.username }) { f ->
            // Listening now: the whole card takes the accent colour (as in the original app).
            val listening = f.isOnline
            val fg = if (listening) scheme.onPrimary else scheme.onSurface
            val soft = if (listening) scheme.onPrimary.copy(alpha = 0.8f) else scheme.onSurfaceVariant
            val track = if (listening) f.nowPlayingTrack.ifEmpty { tx("friend_listening") } else f.lastTrack.ifEmpty { tx("friend_offline") }
            val artist = if (listening) f.nowPlayingArtist else f.lastArtist
            M3PressCard(
                Modifier.width(150.dp),
                color = if (listening) scheme.primary else scheme.surfaceContainerHigh,
                radius = 28.dp, padding = 14.dp,
                onClick = { com.sanobld.laststats.ui.navigation.ProfileLauncher.open(f.username) },
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(60.dp)) {
                        // Just the picture in its Material You shape (no circle behind it)
                        M3NetImage(
                            url = f.avatarUrl, size = 60.dp, seed = f.username,
                            fallback = {
                                Box(
                                    Modifier.fillMaxSize().background(if (listening) scheme.onPrimary.copy(alpha = 0.2f) else scheme.primary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        f.username.take(1).uppercase().ifEmpty { "?" },
                                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold,
                                        color = if (listening) scheme.onPrimary else scheme.primary,
                                    )
                                }
                            },
                        )
                        Box(
                            Modifier.align(Alignment.BottomEnd).size(16.dp).clip(CircleShape)
                                .background(if (listening) scheme.primary else scheme.surfaceContainerHigh)
                                .padding(2.dp).clip(CircleShape)
                                .background(if (listening) scheme.onPrimary else scheme.outline),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        f.username, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fg,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        track, style = MaterialTheme.typography.bodySmall, color = fg,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    if (artist.isNotEmpty()) {
                        Text(
                            artist, style = MaterialTheme.typography.labelSmall, color = soft,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // Which service: a friend of the second service, or the same person on both
                    val lbMain = com.sanobld.laststats.core.DataSource.lb
                    val tag = when {
                        f.alsoAs.isNotEmpty() -> "Last.fm + ListenBrainz"
                        f.source == "other" -> if (lbMain) "Last.fm" else "ListenBrainz"
                        else -> ""
                    }
                    if (tag.isNotEmpty()) {
                        Text(
                            tag, Modifier.padding(top = 3.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                                .background(if (listening) scheme.onPrimary.copy(alpha = 0.18f) else scheme.secondaryContainer)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall, color = if (listening) scheme.onPrimary else scheme.onSecondaryContainer,
                            maxLines = 1,
                        )
                    }
                    // ListenBrainz gives no play count for friends: nothing rather than "0 plays".
                    if (f.playCount > 0) {
                        Text(
                            fmtCompact(f.playCount) + " " + L.commonPlays, Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.labelSmall, color = if (listening) scheme.onPrimary else scheme.primary,
                        )
                    }
                }
            }
        }
    }
}

/** The tap action of a stat card: the detail page of the item, or the favourites page. */
private fun openTarget(target: StatTarget?, nav: com.sanobld.laststats.ui.navigation.NavController): (() -> Unit)? = when (target) {
    null -> null
    is StatTarget.Artist -> ({ com.sanobld.laststats.ui.navigation.DetailLauncher.open("artists", target.name, "") })
    is StatTarget.Album -> ({ com.sanobld.laststats.ui.navigation.DetailLauncher.open("albums", target.name, target.artist) })
    is StatTarget.Track -> ({ com.sanobld.laststats.ui.navigation.DetailLauncher.open("tracks", target.name, target.artist) })
    StatTarget.Favorites -> ({ nav.push("favorites") { com.sanobld.laststats.ui.screens.favorites.FavoritesPage(it) } })
}
