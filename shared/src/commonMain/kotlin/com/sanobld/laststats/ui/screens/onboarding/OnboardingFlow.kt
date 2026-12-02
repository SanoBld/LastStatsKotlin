package com.sanobld.laststats.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.DataSource
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.M3Haptic
import com.sanobld.laststats.core.PlatformCaps
import com.sanobld.laststats.core.rememberHaptics
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.model.Friend
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.data.repository.FriendsRepository
import com.sanobld.laststats.system.BackgroundTasks
import com.sanobld.laststats.system.SystemHost
import com.sanobld.laststats.ui.components.M3ButtonKind
import com.sanobld.laststats.ui.components.M3CookieBadge
import com.sanobld.laststats.ui.components.M3LabelButton
import com.sanobld.laststats.ui.components.M3NetImage
import com.sanobld.laststats.ui.navigation.AppTab
import com.sanobld.laststats.ui.navigation.PlatformBackHandler
import com.sanobld.laststats.ui.theme.AccentSwatches
import com.sanobld.laststats.ui.theme.LocalReducedMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val STEP_COUNT = 6

/**
 * Welcome tour shown once after the first sign-in.
 * Six steps: style, dashboard, startup and platform, notifications, updates, favorite profiles.
 * Every choice is saved the moment it is made, so Skip and Finish only close the tour.
 */
@Composable
fun OnboardingFlow() {
    val container = AppContainer.instance
    val scheme = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    var step by remember { mutableStateOf(0) }

    fun finish() {
        container.setOnboardingPending(false)
        try {
            BackgroundTasks.scheduleAll()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The tasks are scheduled again at the next start.
        }
    }

    PlatformBackHandler(enabled = step > 0) {
        step -= 1
    }

    Box(
        Modifier.fillMaxSize().background(scheme.surface).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.fillMaxSize().widthIn(max = 560.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (i in 0 until STEP_COUNT) {
                        Box(
                            Modifier
                                .size(width = if (i == step) 22.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(if (i <= step) scheme.primary else scheme.outlineVariant),
                        )
                    }
                }
                if (step < STEP_COUNT - 1) {
                    M3LabelButton(
                        label = L.onboardSkip,
                        onClick = { finish() },
                        kind = M3ButtonKind.Text,
                        height = 40.dp,
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        fadeIn(tween(260, delayMillis = 90)) togetherWith fadeOut(tween(160))
                    }
                },
                label = "onboardingStep",
            ) { index ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (index) {
                        0 -> AppearanceStep()
                        1 -> DashboardStep()
                        2 -> StartupStep()
                        3 -> NotificationsStep()
                        4 -> UpdatesStep()
                        else -> FavoritesStep()
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    M3LabelButton(
                        label = L.onboardBack,
                        onClick = { step -= 1 },
                        kind = M3ButtonKind.Tonal,
                        modifier = Modifier.weight(1f),
                    )
                }
                M3LabelButton(
                    label = if (step == STEP_COUNT - 1) L.onboardFinish else L.onboardNext,
                    onClick = {
                        if (step == STEP_COUNT - 1) finish() else step += 1
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// ── Shared pieces ────────────────────────────────────────────────────────────

@Composable
private fun StepHeader(icon: ImageVector, title: String, sub: String) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        M3CookieBadge(color = scheme.primaryContainer, size = 72.dp, lobes = 8) {
            Icon(icon, contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(34.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            sub,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@Composable
private fun ToggleRow(
    title: String,
    sub: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(scheme.surfaceContainer)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = {
                    haptic(M3Haptic.Selection)
                    onChange(it)
                },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.5f),
            )
            if (!sub.isNullOrEmpty()) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh)
            .clickable {
                haptic(M3Haptic.Selection)
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ── Step 1: style ────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceStep() {
    val settings = AppContainer.instance.settings
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    val theme by settings.collectAsState(Prefs.theme)
    val accent by settings.collectAsState(Prefs.accent)
    val oled by settings.collectAsState(Prefs.oledMode)
    val dynamic by settings.collectAsState(Prefs.useDynamicColor)
    val artwork by settings.collectAsState(Prefs.artworkColorTheme)

    StepHeader(Icons.Rounded.Palette, L.onboardAppearanceTitle, L.onboardAppearanceSub)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        ChoiceChip(L.settingsThemeAuto, theme == "system") { settings.put(Prefs.theme, "system") }
        ChoiceChip(L.settingsThemeLight, theme == "light") { settings.put(Prefs.theme, "light") }
        ChoiceChip(L.settingsThemeDark, theme == "dark") { settings.put(Prefs.theme, "dark") }
    }

    val dynamicOn = PlatformCaps.dynamicColor && dynamic
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        for ((key, color) in AccentSwatches) {
            val selected = accent == key
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = if (dynamicOn) 0.35f else 1f))
                    .border(
                        width = if (selected) 3.dp else 0.dp,
                        color = scheme.onSurface,
                        shape = CircleShape,
                    )
                    .clickable(enabled = !dynamicOn) {
                        haptic(M3Haptic.Selection)
                        settings.put(Prefs.accent, key)
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
    }

    SectionLabel(L.onboardPreview)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(scheme.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(L.onboardPreviewText, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            M3LabelButton(label = L.onboardPreviewButton, onClick = {}, height = 44.dp)
            M3LabelButton(label = L.onboardPreviewOutline, onClick = {}, kind = M3ButtonKind.Outlined, height = 44.dp)
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(scheme.primaryContainer)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(L.onboardPreviewBubble, color = scheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
        }
    }

    SectionLabel(L.onboardDisplay)
    ToggleRow(L.onboardOledTitle, L.onboardOledSub, oled) { settings.put(Prefs.oledMode, it) }
    if (PlatformCaps.dynamicColor) {
        ToggleRow(L.settingsDynamicColor, L.onboardDynamicColorSub, dynamic) { settings.put(Prefs.useDynamicColor, it) }
    }
    ToggleRow(L.onboardArtworkColorTitle, L.onboardArtworkColorSub, artwork) { settings.put(Prefs.artworkColorTheme, it) }
}

// ── Step 2: dashboard ────────────────────────────────────────────────────────

@Composable
private fun DashboardStep() {
    val settings = AppContainer.instance.settings
    val nowPlaying by settings.collectAsState(Prefs.showNowPlaying)
    val recent by settings.collectAsState(Prefs.showRecent)
    val stats by settings.collectAsState(Prefs.showStats)
    val friends by settings.collectAsState(Prefs.showFriends)
    val discover by settings.collectAsState(Prefs.showDiscover)
    val favorites by settings.collectAsState(Prefs.showFavoritesStat)
    val sessionKey by settings.collectAsState(Prefs.sessionKey)

    StepHeader(Icons.Rounded.Dashboard, L.onboardDashTitle, L.onboardDashSub)
    ToggleRow(L.commonNowPlayingLong, null, nowPlaying) { settings.put(Prefs.showNowPlaying, it) }
    ToggleRow(L.dashRecentPlaysLabel, null, recent) { settings.put(Prefs.showRecent, it) }
    ToggleRow(L.dashStats, null, stats) { settings.put(Prefs.showStats, it) }
    ToggleRow(L.dashFriends, null, friends) { settings.put(Prefs.showFriends, it) }
    ToggleRow(L.dashDiscoverTitle, null, discover) { settings.put(Prefs.showDiscover, it) }
    if (DataSource.lb || sessionKey.isNotEmpty()) {
        ToggleRow(tx("fav_section_title"), null, favorites) { settings.put(Prefs.showFavoritesStat, it) }
    }
}

// ── Step 3: startup tab and music platforms ──────────────────────────────────

private val platformKeys = listOf("spotify", "ytmusic", "other")

@Composable
private fun StartupStep() {
    val settings = AppContainer.instance.settings
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    val startup by settings.collectAsState(Prefs.startupTab)
    val platform by settings.collectAsState(Prefs.musicPlatform)

    // An empty value or "all" means every link shows, so every platform counts as picked.
    val picked: Set<String> = remember(platform) {
        val parts = platform.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.contains("all")) platformKeys.toSet() else parts.toSet()
    }

    StepHeader(Icons.Rounded.Tune, L.onboardStartupTitle, L.onboardStartupSub)
    for (index in 0..AppTab.HISTORY_INDEX) {
        val tab = AppTab.entries[index]
        val selected = startup == index
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(if (selected) scheme.primaryContainer else scheme.surfaceContainer)
                .clickable {
                    haptic(M3Haptic.Selection)
                    settings.put(Prefs.startupTab, index)
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                if (selected) tab.filled else tab.outlined,
                contentDescription = null,
                tint = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            )
            Text(
                tab.label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
            )
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = scheme.onPrimaryContainer)
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    StepHeader(Icons.Rounded.MusicNote, L.onboardPlatformTitle, L.onboardPlatformSub)
    val labels = mapOf("spotify" to L.platformSpotify, "ytmusic" to L.platformYtMusic, "other" to L.platformOther)
    for (key in platformKeys) {
        val on = picked.contains(key)
        ToggleRow(labels.getValue(key), null, on) { enable ->
            val next = if (enable) picked + key else picked - key
            // At least one platform stays picked, otherwise no link would show.
            if (next.isNotEmpty()) {
                settings.put(
                    Prefs.musicPlatform,
                    if (next.size == platformKeys.size) "all" else platformKeys.filter { next.contains(it) }.joinToString(","),
                )
            }
        }
    }
}

// ── Step 4: notifications ────────────────────────────────────────────────────

@Composable
private fun NotificationsStep() {
    val settings = AppContainer.instance.settings
    val scope = rememberCoroutineScope()
    val daily by settings.collectAsState(Prefs.notifDailyEnabled)
    val weekly by settings.collectAsState(Prefs.notifWeeklyEnabled)
    val milestone by settings.collectAsState(Prefs.notifMilestoneEnabled)
    val grand by settings.collectAsState(Prefs.notifGrandEnabled)
    val news by settings.collectAsState(Prefs.notifNewsEnabled)
    val badge by settings.collectAsState(Prefs.showNewsBadge)

    // Turning something on asks the system for the permission once, where the platform needs it.
    fun <T> save(pref: com.sanobld.laststats.data.local.Pref<T>, value: T, turnedOn: Boolean) {
        settings.put(pref, value)
        val host = SystemHost.notifications
        if (turnedOn && host.supported && !host.hasPermission()) {
            scope.launch {
                try {
                    host.requestPermission()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // The person can allow it later in the system settings.
                }
            }
        }
    }

    StepHeader(Icons.Rounded.Notifications, L.onboardNotifTitle, L.onboardNotifSub)

    SectionLabel(L.onboardRecaps)
    ToggleRow(L.onboardDailyRecapTitle, L.onboardDailyRecapSub, daily) { save(Prefs.notifDailyEnabled, it, it) }
    ToggleRow(L.onboardWeeklyRecapTitle, L.onboardWeeklyRecapSub, weekly) { save(Prefs.notifWeeklyEnabled, it, it) }

    SectionLabel(L.onboardMilestonesSection)
    ToggleRow(L.onboardMilestonesTitle, L.onboardMilestonesSub, milestone) { save(Prefs.notifMilestoneEnabled, it, it) }
    ToggleRow(L.onboardGrandMilestonesTitle, L.onboardGrandMilestonesSub, grand) { save(Prefs.notifGrandEnabled, it, it) }

    SectionLabel(L.onboardNewsTitle)
    ToggleRow(L.onboardNewsTitle, L.onboardNewsSub, news) { save(Prefs.notifNewsEnabled, it, it) }
    ToggleRow(L.onboardNewsBadgeTitle, L.onboardNewsBadgeSub, badge) { settings.put(Prefs.showNewsBadge, it) }
}

// ── Step 5: updates and haptics ──────────────────────────────────────────────

@Composable
private fun UpdatesStep() {
    val settings = AppContainer.instance.settings
    val auto by settings.collectAsState(Prefs.autoUpdateCheck)
    val beta by settings.collectAsState(Prefs.betaChannel)
    val haptics by settings.collectAsState(Prefs.hapticFeedback)

    StepHeader(Icons.Rounded.SystemUpdate, L.onboardUpdatesTitle, L.onboardUpdatesSub)
    ToggleRow(L.onboardUpdatesTitle, L.onboardUpdatesSub, auto) { settings.put(Prefs.autoUpdateCheck, it) }
    ToggleRow(L.onboardBetaTitle, L.onboardBetaSub, beta, enabled = auto) { settings.put(Prefs.betaChannel, it) }
    if (PlatformCaps.name != "desktop") {
        ToggleRow(L.onboardHapticTitle, L.onboardHapticSub, haptics) { settings.put(Prefs.hapticFeedback, it) }
    }
}

// ── Step 6: favorite profiles ────────────────────────────────────────────────

private sealed interface FriendsState {
    data object Loading : FriendsState
    data class Failed(val message: String) : FriendsState
    data class Ready(val list: List<Friend>) : FriendsState
}

private sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Failed(val message: String) : SearchState
    data class Ready(val list: List<Friend>) : SearchState
}

@Composable
private fun FavoritesStep() {
    val settings = AppContainer.instance.settings
    val favFriends by settings.collectAsState(Prefs.favFriends)
    val favProfiles by settings.collectAsState(Prefs.favProfiles)
    val username by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val selected = remember(favFriends, favProfiles) { (favFriends + favProfiles).distinct() }

    var friends by remember { mutableStateOf<FriendsState>(FriendsState.Loading) }
    var reload by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var searchReload by remember { mutableStateOf(0) }
    var search by remember { mutableStateOf<SearchState>(SearchState.Idle) }

    fun service() = LastFmService(apiKey = apiKey, username = username)

    LaunchedEffect(reload, username, apiKey) {
        friends = FriendsState.Loading
        friends = try {
            val me = username.trim().lowercase()
            FriendsState.Ready(service().getFriends(limit = 50, withRecentTrack = false).filter { it.name.trim().lowercase() != me })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FriendsState.Failed(e.message ?: e.toString())
        }
    }

    LaunchedEffect(query, searchReload) {
        val q = query.trim()
        if (q.length < 2) {
            search = SearchState.Idle
            return@LaunchedEffect
        }
        search = SearchState.Loading
        delay(450)
        search = try {
            SearchState.Ready(service().searchUsers(q, limit = 15))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SearchState.Failed(e.message ?: e.toString())
        }
    }

    StepHeader(Icons.Rounded.People, L.onboardFavTitle, L.onboardFavSub)

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        placeholder = { Text(L.onboardFavSearchHint) },
    )

    if (selected.isNotEmpty()) {
        SectionLabel(L.onboardFavSelected)
        for (name in selected) {
            FriendRow(name = name, real = "", image = "", favorite = true) { removeFavorite(name) }
        }
    } else if (query.trim().length < 2) {
        Text(
            L.onboardFavEmpty,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }

    if (query.trim().length >= 2) {
        when (val s = search) {
            SearchState.Idle, SearchState.Loading -> Loading()
            is SearchState.Failed -> Failure(s.message) { searchReload += 1 }
            is SearchState.Ready -> if (s.list.isEmpty()) {
                EmptyNote(L.onboardFavNoResults)
            } else {
                for (f in s.list) {
                    FriendRow(f.name, f.realName, f.image.best, favorite = selected.contains(f.name)) {
                        toggleProfile(f.name, selected.contains(f.name))
                    }
                }
            }
        }
    } else {
        SectionLabel(L.onboardFavFriendsTitle)
        when (val s = friends) {
            FriendsState.Loading -> Loading()
            is FriendsState.Failed -> Failure(s.message) { reload += 1 }
            is FriendsState.Ready -> if (s.list.isEmpty()) {
                EmptyNote(L.onboardFavNoFriends)
            } else {
                for (f in s.list) {
                    FriendRow(f.name, f.realName, f.image.best, favorite = selected.contains(f.name)) {
                        if (selected.contains(f.name)) removeFavorite(f.name) else FriendsRepository.setFavorite(f.name, true)
                    }
                }
            }
        }
    }
}

private fun removeFavorite(name: String) = FriendsRepository.setFavorite(name, false)

private fun toggleProfile(name: String, isFavorite: Boolean) {
    if (isFavorite) removeFavorite(name) else FriendsRepository.setProfileFavorite(name, true)
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyNote(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Failure(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            message,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        M3LabelButton(label = L.commonRetry, onClick = onRetry, kind = M3ButtonKind.Tonal, height = 44.dp)
    }
}

@Composable
private fun FriendRow(name: String, real: String, image: String, favorite: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(scheme.surfaceContainer)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        M3NetImage(url = image, size = 44.dp, seed = name)
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (real.isNotEmpty() && real != name) {
                Text(real, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = {
            haptic(M3Haptic.Light)
            onToggle()
        }) {
            Icon(
                if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = null,
                tint = if (favorite) scheme.primary else scheme.onSurfaceVariant,
            )
        }
    }
}
