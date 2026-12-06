package com.sanobld.laststats.ui.screens.settings

import com.sanobld.laststats.core.launchSafely
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SyncDisabled
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.ScrobblesStore
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.data.repository.ScrobblesRepository
import com.sanobld.laststats.system.BackgroundTasks
import com.sanobld.laststats.ui.components.M3LinearProgress
import com.sanobld.laststats.ui.components.M3Loader
import com.sanobld.laststats.ui.components.M3Spinner
import com.sanobld.laststats.ui.navigation.NavController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val frequencyOptions = listOf(1, 3, 6, 12, 24)
private val friendsIntervalOptions = listOf(12, 24, 48)

private fun two(n: Int) = n.toString().padStart(2, '0')

private fun fmtStamp(sec: Long): String {
    val d = Instant.fromEpochSeconds(sec).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${d.year}-${two(d.monthNumber)}-${two(d.dayOfMonth)} ${two(d.hour)}:${two(d.minute)}:${two(d.second)}"
}

/** Background scrobble sync, manual sync with live progress, and the friends library sync. */
@Composable
fun SyncPage(nav: NavController) {
    val container = AppContainer.instance
    val settings = container.settings
    val friendsStore = container.friendsLibrary
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    val enabled by settings.collectAsState(Prefs.scrobbleSyncEnabled)
    val freqH by settings.collectAsState(Prefs.scrobbleSyncFreqHours)
    val intervalH by settings.collectAsState(Prefs.friendsSyncIntervalHours)
    val favFriends by settings.collectAsState(Prefs.favFriends)
    val favProfiles by settings.collectAsState(Prefs.favProfiles)
    val progress by ScrobblesRepository.progress.collectFlowAsState()
    val libraries by friendsStore.libraries.collectFlowAsState()
    val syncingSet by friendsStore.syncing.collectFlowAsState()

    var lastFmFriends by remember { mutableStateOf<List<String>>(emptyList()) }
    var resyncingAll by remember { mutableStateOf(false) }
    var resyncDone by remember { mutableStateOf(0) }
    var resyncTotal by remember { mutableStateOf(0) }

    fun service(): LastFmService? {
        val user = settings.get(Prefs.username)
        val key = settings.get(Prefs.apiKey)
        if (user.isEmpty() || key.isEmpty()) return null
        return LastFmService(apiKey = key, username = user)
    }

    LaunchedEffect(Unit) {
        val svc = service() ?: return@LaunchedEffect
        try {
            lastFmFriends = svc.getFriends(limit = 200, withRecentTrack = false).map { it.name }.filter { it.isNotEmpty() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // offline: keep the favourites list
        }
    }

    val friendNames: List<String> = run {
        val merged = LinkedHashMap<String, String>()
        for (n in favFriends + favProfiles + lastFmFriends) {
            if (n.isNotEmpty() && !merged.containsKey(n.lowercase())) merged[n.lowercase()] = n
        }
        merged.values.sortedBy { it.lowercase() }
    }

    val syncing = progress.isLoading
    val lastTs = ScrobblesStore.lastCachedTimestamp()
    val lastSyncStr = if (lastTs > 0) fmtStamp(lastTs) else L.syncNeverLabel
    val totalCached = ScrobblesStore.getTotalScrobbleCount()

    SettingsPageFrame(nav, L.syncPageTitle) {
        SettingsStatusCard(
            on = enabled,
            iconOn = Icons.Rounded.Sync,
            iconOff = Icons.Rounded.SyncDisabled,
            title = tx(if (enabled) "st_sync_on" else "st_sync_off"),
            subtitle = tx(if (enabled) "st_sync_on_s" else "st_sync_off_s"),
        )

        SettingsSection(L.syncAutoTitle) {
            row {
                SettingSwitchRow(
                    icon = Icons.Rounded.Sync,
                    title = L.syncAutoTitle,
                    subtitle = L.syncAutoSubtitle,
                    value = enabled,
                    onChanged = { v ->
                        settings.put(Prefs.scrobbleSyncEnabled, v)
                        BackgroundTasks.scheduleAll()
                    },
                )
            }
            if (enabled) {
                row {
                    SettingChoiceRow(
                        icon = Icons.Rounded.Update,
                        title = L.syncFrequencyLabel,
                        options = frequencyOptions.map {
                            ChoiceOption("$it", if (it == 24) L.syncFrequencyDaily else L.syncFrequencyHours(it))
                        },
                        value = "$freqH",
                        onChanged = { v ->
                            settings.put(Prefs.scrobbleSyncFreqHours, v.toInt())
                            BackgroundTasks.scheduleAll()
                        },
                    )
                }
            }
        }

        SettingsSection(L.syncManualTitle) {
            row {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(L.syncLastSyncLabel, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Text(lastSyncStr, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(L.syncTotalScrobblesLabel, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Text("$totalCached", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    AnimatedContent(syncing, modifier = Modifier.fillMaxWidth().animateContentSize(), label = "sync") { running ->
                        Column(Modifier.fillMaxWidth()) {
                            if (running) {
                                M3LinearProgress(
                                    modifier = Modifier.fillMaxWidth(),
                                    value = if (progress.totalYears > 0) progress.fraction.toFloat() else 0.06f,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "${L.syncInProgress} ${progressLabel(progress.mode.name, progress.currentYear, progress.yearIndex, progress.totalYears, progress.loaded, progress.total)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            } else {
                                SettingActionGroup(
                                    listOf(
                                        ActionGroupItem(
                                            label = L.syncNowButton,
                                            icon = Icons.Rounded.Sync,
                                            primary = true,
                                            onClick = {
                                                val svc = service()
                                                if (svc != null && !ScrobblesRepository.isRunning) {
                                                    scope.launchSafely {
                                                        if (ScrobblesRepository.isFirstLoad) ScrobblesRepository.loadAll(svc)
                                                        else ScrobblesRepository.syncNew(svc)
                                                    }
                                                }
                                            },
                                        ),
                                    ),
                                )
                                if (progress.finished) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        when {
                                            progress.failed -> com.sanobld.laststats.core.tx("ui_error")
                                            progress.newCount > 0 -> L.syncNewScrobblesFound(progress.newCount)
                                            else -> L.syncUpToDateMsg
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (progress.failed) scheme.error else scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SettingsSection(tx("ui_friends_sync")) {
            row {
                SettingChoiceRow(
                    icon = Icons.Rounded.Update,
                    title = tx("ui_sync_frequency"),
                    options = friendsIntervalOptions.map { ChoiceOption("$it", if (it == 24) tx("ui_daily") else "${it}h") },
                    value = "$intervalH",
                    onChanged = { v -> friendsStore.syncIntervalHours = v.toInt() },
                )
            }
            row {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    if (resyncingAll) {
                        M3LinearProgress(
                            modifier = Modifier.fillMaxWidth(),
                            value = if (resyncTotal > 0) resyncDone.toFloat() / resyncTotal else 0f,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${L.syncInProgress} $resyncDone / $resyncTotal",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    } else {
                        SettingActionGroup(
                            listOf(
                                ActionGroupItem(
                                    label = tx("ui_resync_everyone"),
                                    icon = Icons.Rounded.Sync,
                                    primary = true,
                                    onClick = {
                                        val svc = service()
                                        if (svc != null && friendNames.isNotEmpty()) {
                                            val all = friendNames.toList()
                                            scope.launch {
                                                resyncingAll = true
                                                resyncDone = 0
                                                resyncTotal = all.size
                                                try {
                                                    for (u in all) {
                                                        friendsStore.syncFriend(u, svc)
                                                        resyncDone++
                                                    }
                                                } finally {
                                                    resyncingAll = false
                                                }
                                            }
                                        }
                                    },
                                ),
                            ),
                        )
                    }
                    if (friendNames.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.height(8.dp))
                        friendNames.forEach { u ->
                            val key = u.lowercase()
                            val busy = key in syncingSet
                            val has = libraries.containsKey(key)
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(u, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                if (busy) {
                                    Box(Modifier.size(16.dp)) { M3Spinner() }
                                    Spacer(Modifier.width(12.dp))
                                } else {
                                    IconButton(
                                        onClick = {
                                            val svc = service()
                                            if (svc != null) scope.launch { friendsStore.syncFriend(u, svc) }
                                        },
                                    ) {
                                        Icon(
                                            if (has) Icons.Rounded.Refresh else Icons.Rounded.Download,
                                            null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(L.syncNotifNote, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
}

/** Short text under the progress bar, e.g. "2021 · 3/9". */
private fun progressLabel(mode: String, year: Int, yearIndex: Int, totalYears: Int, loaded: Int, total: Int): String {
    val count = if (total > 0) "$loaded / $total" else if (loaded > 0) "$loaded" else ""
    return if (mode == "Full" && totalYears > 0) {
        val head = "$year · ${yearIndex + 1}/$totalYears"
        if (count.isEmpty()) head else "$head · $count"
    } else {
        count
    }
}
