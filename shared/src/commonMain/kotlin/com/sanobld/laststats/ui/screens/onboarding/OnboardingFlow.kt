package com.sanobld.laststats.ui.screens.onboarding

import com.sanobld.laststats.ui.components.ExpressiveSwitch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CircleNotifications
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LensBlur
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState as collectFlowAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.DataSource
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.M3Haptic
import com.sanobld.laststats.core.PlatformCaps
import com.sanobld.laststats.core.rememberHaptics
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.CacheOwner
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.model.Friend
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.data.repository.FriendsRepository
import com.sanobld.laststats.data.repository.ScrobblesRepository
import com.sanobld.laststats.domain.LibraryMerge
import com.sanobld.laststats.domain.PrefetchService
import com.sanobld.laststats.system.BackgroundTasks
import com.sanobld.laststats.system.SystemHost
import com.sanobld.laststats.ui.components.BrandIcon
import com.sanobld.laststats.ui.components.M3ButtonKind
import com.sanobld.laststats.ui.components.M3Chip
import com.sanobld.laststats.ui.components.M3CookieBadge
import com.sanobld.laststats.ui.components.M3LabelButton
import com.sanobld.laststats.ui.components.M3LinearProgress
import com.sanobld.laststats.ui.components.M3LoadingIndicator
import com.sanobld.laststats.ui.components.M3NetImage
import com.sanobld.laststats.ui.components.M3Spinner
import com.sanobld.laststats.ui.navigation.AppTab
import com.sanobld.laststats.ui.navigation.PlatformBackHandler
import com.sanobld.laststats.ui.theme.AccentSwatches
import com.sanobld.laststats.ui.theme.ImageShape
import com.sanobld.laststats.ui.theme.ImageShapeCount
import com.sanobld.laststats.ui.theme.LocalReducedMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val PAGES = 11

/**
 * First download that runs behind the tour: the main data (30 %) and the scrobble history (70 %).
 * It lives in the app scope, so it keeps going when the tour is closed. One run per account.
 */
private object OnboardingSync {
    private val _done = MutableStateFlow(false)
    val done: StateFlow<Boolean> = _done

    private var job: Job? = null
    private var owner: String = ""

    fun start(username: String, apiKey: String) {
        val container = AppContainer.instance
        if (owner == username && (job?.isActive == true || _done.value)) return
        owner = username
        _done.value = false
        job?.cancel()
        job = container.appScope.launch {
            try {
                CacheOwner.ensure(container.settings, container.cacheOwnerName())
                container.storageReady.first { it }
                val service = LastFmService(apiKey = apiKey, username = username)
                PrefetchService.prefetchAllWithProgress(service, force = true)
                if (ScrobblesRepository.isFirstLoad) {
                    ScrobblesRepository.loadAll(service)
                } else {
                    ScrobblesRepository.syncNew(service)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The home screen retries the download by itself.
            }
            _done.value = true
        }
    }
}

/**
 * Welcome tour shown once after the first sign-in: eleven steps (the first one connects the other service and offers the merge), every choice saved at once.
 * Skip and Finish only close the tour. The first download runs behind it with its progress shown on top.
 */
@Composable
fun OnboardingFlow() {
    val container = AppContainer.instance
    val settings = container.settings
    val scheme = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    var page by remember { mutableStateOf(0) }

    val username by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val syncDone by OnboardingSync.done.collectFlowAsState()
    val prefetch by PrefetchService.progress.collectFlowAsState()
    val scrobbles by ScrobblesRepository.progress.collectFlowAsState()

    LaunchedEffect(username, apiKey) {
        if (username.isNotEmpty() && apiKey.isNotEmpty()) OnboardingSync.start(username, apiKey)
    }

    // The bar never goes back while the two downloads take turns.
    var shown by remember { mutableStateOf(0f) }
    val raw = (prefetch.fraction * 0.3 + (if (scrobbles.finished) 1.0 else scrobbles.fraction).coerceIn(0.0, 1.0) * 0.7)
        .toFloat().coerceIn(0f, 1f)
    if (syncDone) shown = 1f else if (raw > shown) shown = raw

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

    PlatformBackHandler(enabled = page > 0) { page -= 1 }

    Box(
        Modifier.fillMaxSize().background(scheme.surface).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.fillMaxSize().widthIn(max = 600.dp)) {
            M3LinearProgress(
                value = (page + 1).toFloat() / PAGES,
                minHeight = 6.dp,
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (syncDone) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("100%", color = scheme.primary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                } else {
                    M3LoadingIndicator(size = 28.dp)
                    Spacer(Modifier.size(8.dp))
                    Text("${(shown * 100).toInt()}%", color = scheme.primary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.size(12.dp))
                Text(
                    "${page + 1}/$PAGES",
                    color = scheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                M3LabelButton(label = L.onboardSkip, onClick = { finish() }, kind = M3ButtonKind.Text, height = 40.dp)
            }

            AnimatedContent(
                targetState = page,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    if (reduced) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { it / 8 * dir } + fadeIn(tween(260, delayMillis = 60))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 8 * dir } + fadeOut(tween(140)))
                    }
                },
                label = "onboardingPage",
            ) { index ->
                when (index) {
                    0 -> ServicesStep(syncDone)
                    1 -> AppearanceStep()
                    2 -> CoversStep()
                    3 -> NotificationsStep()
                    4 -> DashboardStep()
                    5 -> LibraryStep()
                    6 -> StartupStep()
                    7 -> MusicPlatformStep()
                    8 -> SyncBatteryStep()
                    9 -> UpdatesStep()
                    else -> FavoritesStep()
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (page > 0) {
                    M3LabelButton(
                        label = L.onboardBack,
                        onClick = { page -= 1 },
                        kind = M3ButtonKind.Tonal,
                        icon = Icons.Rounded.ArrowBack,
                    )
                }
                Spacer(Modifier.weight(1f))
                M3LabelButton(
                    label = if (page == PAGES - 1) L.onboardFinish else L.onboardNext,
                    onClick = { if (page == PAGES - 1) finish() else page += 1 },
                    icon = if (page == PAGES - 1) Icons.Rounded.Check else Icons.Rounded.ArrowForward,
                )
            }
        }
    }
}

// ── Shared pieces ────────────────────────────────────────────────────────────

/** Fade and slide-up entrance. */
@Composable
private fun OnbReveal(delayMs: Int = 0, content: @Composable () -> Unit) {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            delay(delayMs.toLong())
            progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
    }
    Box(
        Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 18.dp.toPx()
        },
    ) {
        content()
    }
}

/** Scaffold of one step: a header card, then the content. */
@Composable
private fun Step(icon: ImageVector, title: String, subtitle: String, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
    ) {
        OnbReveal {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(scheme.primaryContainer)
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                M3CookieBadge(color = scheme.primary, size = 56.dp) {
                    Icon(icon, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.size(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onPrimaryContainer,
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        OnbReveal(delayMs = 90) {
            Column(Modifier.fillMaxWidth()) { content() }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
    )
}

/** Switch tile used by every step. */
@Composable
private fun OnbSwitch(
    title: String,
    value: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    sub: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    Row(
        modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (value) scheme.secondaryContainer.copy(alpha = 0.55f) else scheme.surfaceContainerLow)
            .toggleable(
                value = value,
                role = Role.Switch,
                onValueChange = {
                    haptic(M3Haptic.Selection)
                    onChange(it)
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = scheme.primary)
            Spacer(Modifier.size(16.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            if (!sub.isNullOrEmpty()) {
                Text(sub, fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.size(12.dp))
        ExpressiveSwitch(checked = value, onCheckedChange = null)
    }
}

/** Selectable tile (start-up tab, music platform). */
@Composable
private fun OnbChoice(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    leading: @Composable (Color) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    val tint = if (selected) scheme.onPrimary else scheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .clip(RoundedCornerShape(if (selected) 28.dp else 20.dp))
            .background(if (selected) scheme.primary else scheme.surfaceContainerLow)
            .clickable {
                haptic(M3Haptic.Selection)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading(tint)
        Spacer(Modifier.size(16.dp))
        Text(
            title,
            modifier = Modifier.weight(1f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) scheme.onPrimary else scheme.onSurface,
        )
        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.onPrimary)
    }
}

/** Equal-width segmented control. */
@Composable
private fun Segmented(options: List<Triple<String, ImageVector, String>>, selected: String, onSelect: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).border(1.dp, scheme.outline, RoundedCornerShape(50)),
    ) {
        for ((value, icon, label) in options) {
            val on = value == selected
            Row(
                Modifier
                    .weight(1f)
                    .background(if (on) scheme.secondaryContainer else Color.Transparent)
                    .clickable {
                        haptic(M3Haptic.Selection)
                        onSelect(value)
                    }
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (on) Icons.Rounded.Check else icon,
                    contentDescription = null,
                    tint = if (on) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (on) scheme.onSecondaryContainer else scheme.onSurface,
                )
            }
        }
    }
}

// ── Step 1: the other service and the merge ─────────────────────────────────

@Composable
private fun ServicesStep(historyReady: Boolean) {
    val settings = AppContainer.instance.settings
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val lfmUser by settings.collectAsState(Prefs.mergeLfmUser)
    val lbUser by settings.collectAsState(Prefs.lbUsername)
    val lbToken by settings.collectAsState(Prefs.lbToken)
    val mainUser by settings.collectAsState(Prefs.username)
    val both = remember(lfmUser, lbUser, lbToken, mainUser) { DataSource.canMerge(settings) }
    val toLb = !DataSource.lb
    val other = if (DataSource.lb) "Last.fm" else "ListenBrainz"
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Step(
        Icons.Rounded.MergeType,
        if (both) tx("merge_title") else tx("merge_add_other", mapOf("other" to other)),
        if (both) tx("conn_other_on") else tx("merge_add_other_s"),
    ) {
        if (!both) {
            Text(
                if (toLb) tx("merge_lb_help") else tx("merge_lfm_help"),
                color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            )
            if (toLb) {
                M3LabelButton(
                    label = tx("merge_lb_get"),
                    onClick = {
                        try {
                            uri.openUri("https://listenbrainz.org/settings/")
                        } catch (_: Exception) {
                        }
                    },
                    kind = M3ButtonKind.Text,
                    height = 40.dp,
                )
            }
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.OutlinedTextField(
                value = input,
                onValueChange = { input = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(if (toLb) tx("merge_lb_token") else tx("merge_lfm_user")) },
                isError = error != null,
                supportingText = error?.let { e -> { Text(e) } },
            )
            Spacer(Modifier.height(12.dp))
            M3LabelButton(
                label = tx("merge_connect"),
                enabled = !busy && input.isNotBlank(),
                onClick = {
                    focus.clearFocus()
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            error = com.sanobld.laststats.ui.screens.settings.connectOtherService(settings, toLb, input)
                            if (error == null) input = ""
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            error = e.message ?: tx("merge_error")
                        } finally {
                            busy = false
                        }
                    }
                },
            )
        } else {
            val job = com.sanobld.laststats.ui.screens.settings.MergeJob
            Text(tx("conn_both_on"), fontWeight = FontWeight.Bold, color = scheme.primary)
            Spacer(Modifier.height(12.dp))
            when {
                job.loading -> {
                    Text(
                        tx("merge_loading", mapOf("n" to "${job.years.size}", "t" to "${job.total}")),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(tx("merge_background"), fontSize = 12.sp, color = scheme.onSurfaceVariant)
                }
                job.done -> {
                    val found = job.years.sumOf { it.missing.size }
                    Text(
                        if (found == 0) tx("merge_nothing") else tx("merge_found", mapOf("n" to "$found", "other" to other)),
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
                    )
                    if (found > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(tx("onb_svc_pick"), fontSize = 12.sp, color = scheme.onSurfaceVariant)
                    }
                }
                else -> {
                    Text(tx("merge_open_s"), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    M3LabelButton(
                        label = tx("merge_ask_yes"),
                        enabled = historyReady,
                        onClick = { job.start() },
                        icon = Icons.Rounded.MergeType,
                    )
                    if (!historyReady) {
                        Spacer(Modifier.height(6.dp))
                        Text(tx("onb_svc_wait"), fontSize = 12.sp, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ── Step 1: appearance ───────────────────────────────────────────────────────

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
    val nowPlayingColor by settings.collectAsState(Prefs.useNowPlayingColor)
    val dynamicOn = PlatformCaps.dynamicColor && dynamic

    Step(Icons.Rounded.Palette, L.onboardAppearanceTitle, L.onboardAppearanceSub) {
        Label(L.settingsTheme)
        Segmented(
            listOf(
                Triple("system", Icons.Rounded.BrightnessAuto, L.settingsThemeAuto),
                Triple("light", Icons.Rounded.LightMode, L.settingsThemeLight),
                Triple("dark", Icons.Rounded.DarkMode, L.settingsThemeDark),
            ),
            selected = theme,
        ) { settings.put(Prefs.theme, it) }
        Spacer(Modifier.height(22.dp))

        if (PlatformCaps.dynamicColor) {
            OnbSwitch(
                title = L.settingsDynamicColor,
                sub = if (PlatformCaps.name == "desktop") tx("my_desktop_s") else L.onboardDynamicColorSub,
                value = dynamic,
                onChange = { settings.put(Prefs.useDynamicColor, it) },
            )
        }
        if (!dynamicOn) {
            Spacer(Modifier.height(10.dp))
            Label(L.settingsAccentColor)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for ((key, color) in AccentSwatches) {
                    val selected = accent == key
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(if (selected) 3.dp else 0.dp, scheme.onSurface, CircleShape)
                            .clickable {
                                haptic(M3Haptic.Selection)
                                settings.putAll {
                                    Prefs.accent.write(it, key)
                                    Prefs.useDynamicColor.write(it, false)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Label(L.onboardPreview)
        FlowRow(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(scheme.surfaceContainerHighest)
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            M3LabelButton(label = L.onboardPreviewButton, onClick = {}, kind = M3ButtonKind.Tonal, height = 48.dp)
            M3LabelButton(label = L.onboardPreviewOutline, onClick = {}, height = 48.dp)
            Text(L.onboardPreviewText, color = scheme.primary, fontWeight = FontWeight.Bold)
            Box(
                Modifier.clip(RoundedCornerShape(16.dp)).background(scheme.secondaryContainer).padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(L.onboardPreviewBubble, color = scheme.onSecondaryContainer, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(22.dp))
        Label(L.onboardDisplay)
        OnbSwitch(
            title = L.onboardOledTitle,
            sub = L.onboardOledSub,
            icon = Icons.Rounded.Contrast,
            value = oled,
            onChange = { settings.put(Prefs.oledMode, it) },
        )
        OnbSwitch(
            title = L.onboardArtworkColorTitle,
            sub = L.onboardArtworkColorSub,
            icon = Icons.Rounded.Image,
            value = nowPlayingColor,
            onChange = { on ->
                settings.putAll {
                    Prefs.useNowPlayingColor.write(it, on)
                    if (on) Prefs.useDynamicColor.write(it, false)
                }
            },
        )
    }
}

// ── Step 2: covers, images and animations ────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoversStep() {
    val settings = AppContainer.instance.settings
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    val shape by settings.collectAsState(Prefs.imageShape)
    val living by settings.collectAsState(Prefs.livingArtwork)
    val motion by settings.collectAsState(Prefs.motionArtwork)
    val labels by settings.collectAsState(Prefs.navLabels)
    val blur by settings.collectAsState(Prefs.motionBlur)
    val isMix = shape == "mix"

    Step(Icons.Rounded.PhotoLibrary, tx("onb_cov_t"), tx("onb_cov_s")) {
        Text(
            tx("shape_title"),
            fontWeight = FontWeight.ExtraBold,
            color = scheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        OnbSwitch(
            title = tx("shape_mix"),
            sub = tx("shape_covers"),
            icon = Icons.Rounded.AutoAwesomeMosaic,
            value = isMix,
            onChange = { settings.put(Prefs.imageShape, if (it) "mix" else "shape:0") },
        )
        if (!isMix) {
            FlowRow(
                Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (i in 0 until ImageShapeCount) {
                    val selected = shape == "shape:$i"
                    Box(
                        Modifier
                            .size(if (selected) 56.dp else 48.dp)
                            .clip(ImageShape(i))
                            .background(if (selected) scheme.primary else scheme.secondaryContainer)
                            .clickable {
                                haptic(M3Haptic.Selection)
                                settings.put(Prefs.imageShape, "shape:$i")
                            },
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OnbSwitch(tx("set_living_t"), living, { settings.put(Prefs.livingArtwork, it) }, icon = Icons.Rounded.ViewInAr, sub = tx("set_living_s"))
        OnbSwitch(tx("set_motion_t"), motion, { settings.put(Prefs.motionArtwork, it) }, icon = Icons.Rounded.MovieFilter, sub = tx("set_motion_s"))
        OnbSwitch(L.apShowTabLabels, labels, { settings.put(Prefs.navLabels, it) }, icon = Icons.Rounded.Label, sub = L.apShowTabLabelsSub)
        OnbSwitch(tx("set_mblur_t"), blur, { settings.put(Prefs.motionBlur, it) }, icon = Icons.Rounded.LensBlur, sub = tx("set_mblur_s"))
    }
}

// ── Step 3: notifications ────────────────────────────────────────────────────

@Composable
private fun NotificationsStep() {
    val settings = AppContainer.instance.settings
    val scope = rememberCoroutineScope()
    val news by settings.collectAsState(Prefs.notifNewsEnabled)
    val badge by settings.collectAsState(Prefs.showNewsBadge)
    val haptic by settings.collectAsState(Prefs.hapticFeedback)
    val daily by settings.collectAsState(Prefs.notifDailyEnabled)
    val weekly by settings.collectAsState(Prefs.notifWeeklyEnabled)
    val milestones by settings.collectAsState(Prefs.notifMilestoneEnabled)
    val grand by settings.collectAsState(Prefs.notifGrandEnabled)
    val achievements by settings.collectAsState(Prefs.achievementsEnabled)

    // Saves the choice, asks the system for the permission when it is turned on, then plans the tasks again.
    fun set(pref: com.sanobld.laststats.data.local.BoolPref, on: Boolean) {
        settings.put(pref, on)
        scope.launch {
            try {
                val host = SystemHost.notifications
                if (on && host.supported && !host.hasPermission()) host.requestPermission()
                BackgroundTasks.scheduleAll()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The person can allow notifications later in the system settings.
            }
        }
    }

    Step(Icons.Outlined.Notifications, L.onboardNotifTitle, L.onboardNotifSub) {
        OnbSwitch(L.onboardNewsTitle, news, { set(Prefs.notifNewsEnabled, it) }, icon = Icons.Rounded.Campaign, sub = L.onboardNewsSub)
        OnbSwitch(L.onboardNewsBadgeTitle, badge, { set(Prefs.showNewsBadge, it) }, icon = Icons.Rounded.CircleNotifications, sub = L.onboardNewsBadgeSub)
        if (PlatformCaps.name != "desktop") {
            OnbSwitch(L.onboardHapticTitle, haptic, { set(Prefs.hapticFeedback, it) }, icon = Icons.Rounded.Vibration, sub = L.onboardHapticSub)
        }
        Spacer(Modifier.height(22.dp))
        Label(L.onboardRecaps)
        OnbSwitch(L.onboardDailyRecapTitle, daily, { set(Prefs.notifDailyEnabled, it) }, icon = Icons.Rounded.Today, sub = L.onboardDailyRecapSub)
        OnbSwitch(L.onboardWeeklyRecapTitle, weekly, { set(Prefs.notifWeeklyEnabled, it) }, icon = Icons.Rounded.DateRange, sub = L.onboardWeeklyRecapSub)
        Spacer(Modifier.height(22.dp))
        Label(L.onboardMilestonesSection)
        OnbSwitch(L.onboardMilestonesTitle, milestones, { set(Prefs.notifMilestoneEnabled, it) }, icon = Icons.Rounded.Flag, sub = L.onboardMilestonesSub)
        OnbSwitch(L.onboardGrandMilestonesTitle, grand, { set(Prefs.notifGrandEnabled, it) }, icon = Icons.Rounded.EmojiEvents, sub = L.onboardGrandMilestonesSub)
        Spacer(Modifier.height(22.dp))
        Label(tx("ui_achievements"))
        OnbSwitch(tx("set_achv_t"), achievements, { set(Prefs.achievementsEnabled, it) }, icon = Icons.Rounded.EmojiEvents, sub = tx("set_achv_s"))
    }
}

// ── Step 4: dashboard ────────────────────────────────────────────────────────

@Composable
private fun DashboardStep() {
    val settings = AppContainer.instance.settings
    val nowPlaying by settings.collectAsState(Prefs.showNowPlaying)
    val stats by settings.collectAsState(Prefs.showStats)
    val recent by settings.collectAsState(Prefs.showRecent)
    val discover by settings.collectAsState(Prefs.showDiscover)
    val friends by settings.collectAsState(Prefs.showFriends)
    val chart by settings.collectAsState(Prefs.dashboardChart)

    Step(Icons.Rounded.DashboardCustomize, L.onboardDashTitle, L.onboardDashSub) {
        OnbSwitch(tx("dash_nowplay"), nowPlaying, { settings.put(Prefs.showNowPlaying, it) }, icon = Icons.Rounded.PlayCircleOutline)
        OnbSwitch(tx("dash_stats"), stats, { settings.put(Prefs.showStats, it) }, icon = Icons.Rounded.BarChart)
        OnbSwitch(tx("dash_recent"), recent, { settings.put(Prefs.showRecent, it) }, icon = Icons.Rounded.History)
        OnbSwitch(tx("dash_discover"), discover, { settings.put(Prefs.showDiscover, it) }, icon = Icons.Rounded.Explore)
        OnbSwitch(tx("dash_friends"), friends, { settings.put(Prefs.showFriends, it) }, icon = Icons.Rounded.People)
        Spacer(Modifier.height(20.dp))
        Label(tx("dash_chart"))
        Segmented(
            listOf(
                Triple("calendar", Icons.Rounded.CalendarMonth, tx("dash_calendar")),
                Triple("monthly", Icons.Rounded.BarChart, tx("dash_monthly")),
            ),
            selected = chart,
        ) { settings.put(Prefs.dashboardChart, it) }
    }
}

// ── Step 5: library ──────────────────────────────────────────────────────────

@Composable
private fun LibraryStep() {
    val settings = AppContainer.instance.settings
    val scope = rememberCoroutineScope()
    val merge by settings.collectAsState(Prefs.mergeVersions)
    val split by settings.collectAsState(Prefs.splitCollabs)

    Step(Icons.Rounded.MergeType, tx("lib_step_t"), tx("lib_step_s")) {
        OnbSwitch(
            tx("lib_merge_t"), merge,
            { v -> scope.launch { LibraryMerge.setMerge(v) } },
            icon = Icons.Rounded.MergeType, sub = tx("lib_merge_s"),
        )
        OnbSwitch(
            tx("lib_split_t"), split,
            { v -> scope.launch { LibraryMerge.setSplit(v) } },
            icon = Icons.Rounded.CallSplit, sub = tx("lib_split_s"),
        )
    }
}

// ── Step 6: start-up tab ─────────────────────────────────────────────────────

@Composable
private fun StartupStep() {
    val settings = AppContainer.instance.settings
    val startup by settings.collectAsState(Prefs.startupTab)

    Step(Icons.Rounded.RocketLaunch, L.onboardStartupTitle, L.onboardStartupSub) {
        for (index in 0..AppTab.HISTORY_INDEX) {
            val tab = AppTab.entries[index]
            OnbChoice(
                title = tab.label,
                selected = startup == index,
                onClick = { settings.put(Prefs.startupTab, index) },
            ) { tint -> Icon(tab.filled, contentDescription = null, tint = tint) }
        }
    }
}

// ── Step 7: music platform ───────────────────────────────────────────────────

@Composable
private fun MusicPlatformStep() {
    val settings = AppContainer.instance.settings
    val stored by settings.collectAsState(Prefs.musicPlatform)
    val current = if (stored.isEmpty()) "all" else stored
    val home = if (DataSource.lb) "listenbrainz" else "lastfm"

    Step(Icons.Rounded.Headphones, L.onboardPlatformTitle, L.onboardPlatformSub) {
        OnbChoice(L.settingsShowAllPlatformLinks, current == "all", { settings.put(Prefs.musicPlatform, "all") }) { tint ->
            Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        OnbChoice(
            if (DataSource.lb) "ListenBrainz" else L.platformLastfm,
            current == "lastfm",
            { settings.put(Prefs.musicPlatform, "lastfm") },
        ) { tint -> BrandIcon(asset = home, fallback = Icons.Rounded.BarChart, size = 22.dp, color = tint) }
        OnbChoice(L.platformSpotify, current == "spotify", { settings.put(Prefs.musicPlatform, "spotify") }) { tint ->
            BrandIcon(asset = "spotify", fallback = Icons.Rounded.GraphicEq, size = 22.dp, color = tint)
        }
        OnbChoice(L.platformYtMusic, current == "ytmusic", { settings.put(Prefs.musicPlatform, "ytmusic") }) { tint ->
            BrandIcon(asset = "ytmusic", fallback = Icons.Rounded.MusicVideo, size = 22.dp, color = tint)
        }
    }
}

// ── Step 8: sync and battery ─────────────────────────────────────────────────

private val syncFrequencies = listOf(1, 3, 6, 12, 24)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SyncBatteryStep() {
    val settings = AppContainer.instance.settings
    val sync by settings.collectAsState(Prefs.scrobbleSyncEnabled)
    val freq by settings.collectAsState(Prefs.scrobbleSyncFreqHours)
    val eco by settings.collectAsState(Prefs.ecoModeAuto)

    fun plan() {
        try {
            BackgroundTasks.scheduleAll()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Planned again at the next start.
        }
    }

    Step(Icons.Rounded.BatteryChargingFull, tx("onb_sync_t"), tx("onb_sync_s")) {
        OnbSwitch(
            tx("onb_autosync_t"), sync,
            {
                settings.put(Prefs.scrobbleSyncEnabled, it)
                plan()
            },
            icon = Icons.Rounded.Sync, sub = tx("onb_autosync_s"),
        )
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            if (sync) {
                Spacer(Modifier.height(12.dp))
                Text(
                    tx("onb_freq"),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (h in syncFrequencies) {
                        M3Chip(
                            label = if (h == 1) tx("onb_every_1h") else tx("onb_every_h", mapOf("h" to "$h")),
                            selected = freq == h,
                            onSelected = {
                                settings.put(Prefs.scrobbleSyncFreqHours, h)
                                plan()
                            },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        OnbSwitch(
            tx("ui_turn_on_below_a_batter"), eco,
            { settings.put(Prefs.ecoModeAuto, it) },
            icon = Icons.Rounded.BatteryAlert, sub = tx("ui_switches_on_by_itself_"),
        )
    }
}

// ── Step 9: updates ──────────────────────────────────────────────────────────

@Composable
private fun UpdatesStep() {
    val settings = AppContainer.instance.settings
    val auto by settings.collectAsState(Prefs.autoUpdateCheck)
    val beta by settings.collectAsState(Prefs.betaChannel)

    Step(Icons.Rounded.SystemUpdate, L.onboardUpdatesTitle, L.onboardUpdatesSub) {
        OnbSwitch(L.settingsAutoUpdate, auto, { settings.put(Prefs.autoUpdateCheck, it) }, icon = Icons.Outlined.Notifications)
        OnbSwitch(L.onboardBetaTitle, beta, { settings.put(Prefs.betaChannel, it) }, icon = Icons.Outlined.Science, sub = L.onboardBetaSub)
    }
}

// ── Step 10: favorite profiles ───────────────────────────────────────────────

private sealed interface FriendsState {
    data object Loading : FriendsState
    data class Ready(val list: List<Friend>) : FriendsState
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FavoritesStep() {
    val settings = AppContainer.instance.settings
    val scheme = MaterialTheme.colorScheme
    val username by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val favs by settings.collectAsState(Prefs.favProfiles)

    var friends by remember { mutableStateOf<FriendsState>(FriendsState.Loading) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Friend>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(username, apiKey) {
        friends = FriendsState.Loading
        friends = try {
            FriendsState.Ready(LastFmService(apiKey = apiKey, username = username).getFriends(limit = 30, withRecentTrack = false))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            FriendsState.Ready(emptyList())
        }
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.isEmpty()) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(400)
        results = try {
            LastFmService(apiKey = apiKey, username = username).searchUsers(q, limit = 10)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        searching = false
    }

    fun toggle(name: String) = FriendsRepository.setProfileFavorite(name, !favs.contains(name))

    Step(Icons.Rounded.Favorite, L.onboardFavTitle, L.onboardFavSub) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(L.onboardFavSearchHint) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (searching) {
                { M3Spinner(Modifier.size(18.dp)) }
            } else {
                null
            },
        )
        if (query.trim().isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            if (!searching && results.isEmpty()) {
                Text(L.onboardFavNoResults, color = scheme.onSurfaceVariant)
            } else {
                for (f in results) UserTile(f, favs.contains(f.name)) { toggle(f.name) }
            }
        }

        Spacer(Modifier.height(20.dp))
        Label(L.onboardFavFriendsTitle)
        when (val s = friends) {
            FriendsState.Loading -> M3Spinner(Modifier.padding(vertical = 8.dp).size(18.dp))
            is FriendsState.Ready -> if (s.list.isEmpty()) {
                Text(L.onboardFavNoFriends, color = scheme.onSurfaceVariant)
            } else {
                for (f in s.list) UserTile(f, favs.contains(f.name)) { toggle(f.name) }
            }
        }

        Spacer(Modifier.height(20.dp))
        if (favs.isNotEmpty()) {
            Label(L.onboardFavSelected)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (name in favs) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable { toggle(name) }
                            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BrandIcon(
                            asset = if (DataSource.lb) "listenbrainz" else "lastfm",
                            fallback = Icons.Rounded.BarChart,
                            size = 16.dp,
                            color = scheme.primary,
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.size(6.dp))
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            Text(L.onboardFavEmpty, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun UserTile(user: Friend, selected: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    if (user.name.isEmpty()) return
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) scheme.primaryContainer else scheme.surfaceContainerLow)
            .clickable {
                haptic(M3Haptic.Selection)
                onToggle()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val avatar = user.image.best
        if (avatar.isNotEmpty() && !user.image.best.contains("2a96cbd8b46e442fc41c2b86b821562f")) {
            M3NetImage(url = avatar, size = 32.dp, seed = user.name, modifier = Modifier.clip(CircleShape))
        } else {
            BrandIcon(
                asset = if (DataSource.lb) "listenbrainz" else "lastfm",
                fallback = Icons.Rounded.BarChart,
                size = 22.dp,
                color = scheme.primary,
            )
        }
        Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                user.name,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (user.realName.isNotEmpty()) {
                Text(
                    user.realName,
                    fontSize = 12.sp,
                    color = if (selected) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            if (selected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = null,
            tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
        )
    }
}
