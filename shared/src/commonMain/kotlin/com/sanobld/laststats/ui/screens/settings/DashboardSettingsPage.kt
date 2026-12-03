package com.sanobld.laststats.ui.screens.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState as collectFlowAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.HeaderImageStore
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.system.SystemHost
import com.sanobld.laststats.ui.components.M3Overlay
import com.sanobld.laststats.ui.navigation.NavController
import com.sanobld.laststats.ui.screens.dashboard.DefaultStatCards
import com.sanobld.laststats.ui.screens.dashboard.discoverSourceLabel
import kotlinx.coroutines.launch

private val PersonalIds = listOf("foryou", "onthisday", "fresh", "genre", "deeper", "forgotten", "albums", "country")
private val GlobalIds = listOf(
    "gt_week", "gt_month", "gt_year",
    "ga_week", "ga_month", "ga_year",
    "gb_week", "gb_month", "gb_year",
)
private val DefaultDiscover = listOf(
    "foryou", "fresh", "genre", "deeper", "forgotten", "albums", "country",
    "gt_week", "gt_month", "ga_week", "ga_month",
)

// Cards that open a detail page when tapped on the dashboard.
private val TappableStatCards = setOf(
    "top_artist", "top_album", "top_track", "last_track",
    "top_artist_week", "top_album_week", "top_track_week",
    "favorites_count",
)

private fun sourceIcon(s: String): ImageVector = when (s) {
    "foryou" -> Icons.Rounded.AutoAwesome
    "onthisday" -> Icons.Rounded.History
    "fresh" -> Icons.Rounded.CalendarMonth
    "genre" -> Icons.Rounded.Category
    "deeper" -> Icons.Rounded.TravelExplore
    "forgotten" -> Icons.Rounded.Replay
    "albums" -> Icons.Rounded.Album
    "country" -> Icons.Rounded.Flag
    else -> when {
        s.startsWith("gt") -> Icons.Rounded.MusicNote
        s.startsWith("ga") -> Icons.Rounded.Mic
        else -> Icons.Rounded.Album
    }
}

/** Header picture, animations, visible sections, Discover filters, chart and stat cards. */
@Composable
fun DashboardSettingsPage(nav: NavController) {
    val settings = AppContainer.instance.settings
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { HeaderImageStore.load(settings) }
    val headerBytes by HeaderImageStore.bytes.collectFlowAsState()

    val headerSource by settings.collectAsState(Prefs.headerSource)
    val headerPeriod by settings.collectAsState(Prefs.headerPeriod)
    val headerAnimation by settings.collectAsState(Prefs.headerAnimation)
    val headerBlur by settings.collectAsState(Prefs.headerBlur)
    val customUrl by settings.collectAsState(Prefs.headerCustomUrl)
    val musicAnim by settings.collectAsState(Prefs.headerMusicAnim)
    val fallbackType by settings.collectAsState(Prefs.headerFallbackType)
    val fallbackPeriod by settings.collectAsState(Prefs.headerFallbackPeriod)
    val fallbackUrl by settings.collectAsState(Prefs.headerFallbackUrl)
    val dashMotion by settings.collectAsState(Prefs.dashMotion)

    val showNowPlay by settings.collectAsState(Prefs.showNowPlaying)
    val showStats by settings.collectAsState(Prefs.showStats)
    val showDiscover by settings.collectAsState(Prefs.showDiscover)
    val showRecent by settings.collectAsState(Prefs.showRecent)
    val showFriends by settings.collectAsState(Prefs.showFriends)
    val showFavorites by settings.collectAsState(Prefs.showFavoritesStat)
    val sessionKey by settings.collectAsState(Prefs.sessionKey)

    val smart by settings.collectAsState(Prefs.discoverSmart)
    val infinite by settings.collectAsState(Prefs.infiniteScroll)
    val storedSources by settings.collectAsState(Prefs.discoverSources)
    val solo by settings.collectAsState(Prefs.discoverSolo)
    val chart by settings.collectAsState(Prefs.dashboardChart)
    val storedCards by settings.collectAsState(Prefs.statCards)
    val storedOrder by settings.collectAsState(Prefs.sectionOrder)

    val sources = if (settings.contains(Prefs.discoverSources)) storedSources else DefaultDiscover
    val cards = storedCards.ifEmpty { DefaultStatCards }
    val order = SettingsLogic.migrateSectionOrder(storedOrder)

    var blurDraft by remember { mutableFloatStateOf(headerBlur.toFloat()) }
    var sheet by remember { mutableStateOf<String?>(null) }

    fun filtersSummary(group: List<String>): String {
        val on = sources.filter { it in group }.map { discoverSourceLabel(it) }
        return if (on.isEmpty()) "—" else on.joinToString(", ")
    }

    val isTop = headerSource in listOf("top_track", "top_album", "top_artist")
    val fbTop = fallbackType in listOf("top_track", "top_album", "top_artist")

    SettingsPageFrame(nav, L.settingsDashboardSection) {
        SettingsSection(L.settingsHeaderImage) {
            row {
                SettingChoiceRow(
                    icon = Icons.Rounded.Wallpaper,
                    title = L.settingsHeaderSource,
                    options = buildHeaderSources().map { ChoiceOption(it.id, it.label) },
                    value = headerSource,
                    onChanged = { settings.put(Prefs.headerSource, it) },
                )
            }
            if (headerSource == "custom") {
                row {
                    SettingActionRow(
                        icon = Icons.Rounded.AddPhotoAlternate,
                        title = tx("hdr_pick_t"),
                        subtitle = if (headerBytes == null) tx("hdr_pick_s") else tx("hdr_pick_set"),
                        onClick = {
                            scope.launch {
                                val file = SystemHost.files.pickFile(listOf("image/*")) ?: return@launch
                                val r = HeaderImageStore.save(settings, file.bytes)
                                if (r != null) M3Overlay.toast(tx(if (r == "size") "hdr_too_big" else "hdr_invalid"))
                            }
                        },
                    )
                }
                if (headerBytes != null) {
                    row {
                        SettingActionRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = tx("hdr_remove_t"),
                            danger = true,
                            onClick = { HeaderImageStore.remove(settings) },
                        )
                    }
                }
                row {
                    SettingTextRow(
                        icon = Icons.Rounded.Link,
                        title = L.settingsHeaderCustomUrl,
                        hint = L.settingsHeaderCustomUrlHint,
                        value = customUrl,
                        onChanged = { settings.put(Prefs.headerCustomUrl, it) },
                    )
                }
            }
            if (isTop) {
                row {
                    SettingChoiceRow(
                        icon = Icons.Rounded.DateRange,
                        title = L.settingsHeaderPeriod,
                        options = buildHeaderPeriods().map { ChoiceOption(it.first, it.second) },
                        value = headerPeriod,
                        onChanged = { settings.put(Prefs.headerPeriod, it) },
                    )
                }
            }
            if (headerSource == "nowplaying") {
                row {
                    SettingChoiceRow(
                        icon = Icons.Rounded.MusicOff,
                        title = L.dashFallbackWhenNoMusic,
                        options = listOf(
                            ChoiceOption("none", L.fallbackTypeNothing),
                            ChoiceOption("top_track", L.fallbackTypeTopTrack),
                            ChoiceOption("top_album", L.fallbackTypeTopAlbum),
                            ChoiceOption("top_artist", L.fallbackTypeTopArtist),
                            ChoiceOption("custom_url", L.fallbackTypeCustomImage),
                        ),
                        value = fallbackType,
                        onChanged = {
                            settings.put(Prefs.headerFallbackType, it)
                            settings.put(Prefs.headerFallbackEnabled, it != "none")
                        },
                    )
                }
                if (fbTop) {
                    row {
                        SettingChoiceRow(
                            icon = Icons.Rounded.DateRange,
                            title = L.dashFallbackPeriodLabel,
                            options = listOf(
                                ChoiceOption("7day", L.fallbackPeriod1Week),
                                ChoiceOption("1month", L.fallbackPeriod1Month),
                                ChoiceOption("overall", L.fallbackPeriodAllTime),
                            ),
                            value = fallbackPeriod,
                            onChanged = { settings.put(Prefs.headerFallbackPeriod, it) },
                        )
                    }
                }
                if (fallbackType == "custom_url") {
                    row {
                        SettingTextRow(
                            icon = Icons.Rounded.Image,
                            title = L.settingsHeaderFallbackUrlLabel,
                            hint = L.settingsHeaderCustomUrlHint,
                            value = fallbackUrl,
                            onChanged = { settings.put(Prefs.headerFallbackUrl, it) },
                        )
                    }
                }
            }
        }

        SettingsSection(L.dashAnimationBlurSection) {
            row {
                SettingChoiceRow(
                    icon = Icons.Rounded.Animation,
                    title = L.settingsHeaderAnimation,
                    options = buildHeaderAnimations().map { ChoiceOption(it.id, it.label) },
                    value = headerAnimation,
                    onChanged = { settings.put(Prefs.headerAnimation, it) },
                )
            }
            row {
                SettingSliderRow(
                    icon = Icons.Rounded.BlurOn,
                    title = L.settingsHeaderBlur,
                    valueLabel = if (blurDraft < 1f) L.settingsHeaderBlurNone else "${blurDraft.toInt()}",
                    value = blurDraft,
                    min = 0f,
                    max = 20f,
                    divisions = 20,
                    onChanged = { blurDraft = it },
                    onChangeEnd = { settings.put(Prefs.headerBlur, it.toDouble()) },
                )
            }
            row {
                SettingSwitchRow(
                    Icons.Rounded.GraphicEq, L.dashMusicAnimationTitle, musicAnim,
                    { settings.put(Prefs.headerMusicAnim, it) },
                    subtitle = if (musicAnim) "${L.dashMusicAnimationSub}\n${L.dashMusicAnimationInfo}" else L.dashMusicAnimationSub,
                )
            }
            row {
                SettingSwitchRow(
                    Icons.Rounded.MovieFilter, tx("dash_motion_t"), dashMotion,
                    { settings.put(Prefs.dashMotion, it) },
                    subtitle = tx("dash_motion_s"),
                )
            }
        }

        SettingsSection(L.settingsVisibleSections) {
            row {
                SettingActionRow(
                    icon = Icons.Rounded.SwapVert,
                    title = L.dashReorderSections,
                    onClick = { sheet = "order" },
                )
            }
            row {
                SettingSwitchRow(Icons.Rounded.PlayCircle, L.settingsNowPlayingSection, showNowPlay, { settings.put(Prefs.showNowPlaying, it) })
            }
            row {
                SettingSwitchRow(Icons.Rounded.BarChart, L.settingsStatsSection, showStats, { settings.put(Prefs.showStats, it) })
            }
            row {
                SettingSwitchRow(
                    Icons.Rounded.Explore, L.dashDiscoverTitle, showDiscover,
                    { settings.put(Prefs.showDiscover, it) },
                    subtitle = L.dashDiscoverSub,
                )
            }
            row {
                SettingSwitchRow(Icons.Rounded.History, L.dashRecentPlaysLabel, showRecent, { settings.put(Prefs.showRecent, it) })
            }
            row {
                SettingSwitchRow(
                    Icons.Rounded.People, L.settingsFriendsSection, showFriends,
                    { settings.put(Prefs.showFriends, it) },
                    subtitle = L.settingsFriendsSectionSub,
                )
            }
            row {
                val enabled = sessionKey.isNotEmpty()
                SettingSwitchRow(
                    Icons.Rounded.Favorite, L.settingsFavoritesSection, enabled && showFavorites,
                    if (enabled) ({ v -> settings.put(Prefs.showFavoritesStat, v) }) else null,
                    modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
                    subtitle = if (enabled) L.settingsFavoritesSectionSub else L.settingsFavoritesNeedsKey,
                )
            }
        }

        if (showDiscover) {
            SettingsSection(L.dashDiscoverTitle) {
                row {
                    SettingSwitchRow(
                        Icons.Rounded.AutoGraph, L.discoverSmartTitle, smart,
                        { settings.put(Prefs.discoverSmart, it) },
                        subtitle = L.discoverSmartSub,
                    )
                }
                row {
                    SettingSwitchRow(
                        Icons.Rounded.Loop, L.dashInfiniteTitle, infinite,
                        { settings.put(Prefs.infiniteScroll, it) },
                        subtitle = L.dashInfiniteSub,
                    )
                }
                row {
                    SettingActionRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = L.dashFiltersOf(L.discoverForYou),
                        subtitle = filtersSummary(PersonalIds),
                        onClick = { sheet = "personal" },
                    )
                }
                row {
                    SettingActionRow(
                        icon = Icons.Rounded.Public,
                        title = L.dashFiltersOf(L.discoverGlobalTrends),
                        subtitle = filtersSummary(GlobalIds),
                        onClick = { sheet = "global" },
                    )
                }
            }
        }

        SettingsSection(L.settingsDashboardChartSection) {
            row {
                SettingChoiceRow(
                    icon = Icons.Rounded.Insights,
                    title = L.settingsDashboardChartSection,
                    options = listOf(
                        ChoiceOption("calendar", L.dashChartCalendarLabel),
                        ChoiceOption("monthly", L.dashChartMonthlyLabel),
                    ),
                    value = chart,
                    onChanged = { settings.put(Prefs.dashboardChart, it) },
                )
            }
        }

        SettingsSection(L.dashStatCardsSectionLabel) {
            row {
                SettingActionRow(
                    icon = Icons.Rounded.GridView,
                    title = L.dashStatCardsHeading,
                    subtitle = "${cards.size} / ${AllStatCards.size}",
                    onClick = { sheet = "cards" },
                )
            }
        }

        RestartBanner()
        Spacer(Modifier.height(4.dp))
    }

    when (val s = sheet) {
        "order" -> SectionOrderSheet(
            order = order,
            onSave = { settings.put(Prefs.sectionOrder, it); sheet = null },
            onDismiss = { sheet = null },
        )
        "cards" -> PickSortSheet(
            title = L.dashStatCardsSectionLabel,
            items = AllStatCards.map { PickItem(it.first, statCardLabel(it.first), icon = it.second, hint = it.first in TappableStatCards) },
            selected = cards,
            onSave = { settings.put(Prefs.statCards, it.selected); sheet = null },
            onDismiss = { sheet = null },
        )
        "personal", "global" -> {
            val personal = s == "personal"
            val group = if (personal) PersonalIds else GlobalIds
            PickSortSheet(
                title = L.dashFiltersOf(if (personal) L.discoverForYou else L.discoverGlobalTrends),
                items = group.map { PickItem(it, discoverSourceLabel(it), icon = sourceIcon(it)) },
                selected = sources.filter { it in group },
                solo = solo.toSet(),
                allowSolo = true,
                note = if (smart) L.dashSortSmartNote else null,
                onSave = { res ->
                    val otherPersonal = sources.filter { it in PersonalIds }
                    val otherGlobal = sources.filter { it in GlobalIds }
                    val next = if (personal) res.selected + otherGlobal else otherPersonal + res.selected
                    val nextSolo = solo.filter { it !in group } + res.solo
                    settings.put(Prefs.discoverSources, next)
                    settings.put(Prefs.discoverSolo, nextSolo)
                    sheet = null
                },
                onDismiss = { sheet = null },
            )
        }
    }
}
