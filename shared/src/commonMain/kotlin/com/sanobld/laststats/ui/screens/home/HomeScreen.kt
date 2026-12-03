package com.sanobld.laststats.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.data.local.CacheOwner
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState as collectPref
import com.sanobld.laststats.data.model.UpdateInfo
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.data.repository.ScrobblesRepository
import com.sanobld.laststats.domain.PrefetchService
import com.sanobld.laststats.system.NotificationRouter
import com.sanobld.laststats.system.UpdateStartup
import com.sanobld.laststats.ui.navigation.NavController
import com.sanobld.laststats.ui.screens.dashboard.NotificationDetailPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

/** Update found at start-up. The news page shows it. */
object HomeUpdate {
    private val _info = MutableStateFlow<UpdateInfo?>(null)
    val info: StateFlow<UpdateInfo?> = _info

    fun set(value: UpdateInfo?) {
        _info.value = value
    }
}

/**
 * Work that starts with the home screen and draws nothing: library sync, the update check
 * and the page opened by a tapped notification.
 */
@Composable
fun HomeEffects(nav: NavController) {
    val container = AppContainer.instance
    val settings = container.settings
    val username by settings.collectPref(Prefs.username)
    val apiKey by settings.collectPref(Prefs.apiKey)
    val secret by settings.collectPref(Prefs.secretKey)
    val sessionKey by settings.collectPref(Prefs.sessionKey)

    // Library sync: first load or only the new scrobbles
    LaunchedEffect(username, apiKey) {
        if (username.isEmpty() || apiKey.isEmpty()) return@LaunchedEffect
        try {
            container.storageReady.first { it }
            CacheOwner.ensure(settings, container.cacheOwnerName())
            val service = LastFmService(apiKey, username, secret, sessionKey)
            if (ScrobblesRepository.isFirstLoad) ScrobblesRepository.loadAll(service) else ScrobblesRepository.syncNew(service)
            PrefetchService.prefetchAll(service)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // The dashboard shows saved data and its own error state.
        }
    }

    // Update check once per start
    LaunchedEffect(Unit) {
        try {
            HomeUpdate.set(UpdateStartup.run())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            HomeUpdate.set(null)
        }
    }

    // A tapped notification opens its detail page
    val opened by NotificationRouter.open.collectAsState()
    LaunchedEffect(opened) {
        val data = opened ?: return@LaunchedEffect
        NotificationRouter.consume()
        nav.push("notification_detail") { n ->
            NotificationDetailPage(
                data = data,
                onBack = { n.pop() },
                onOpenRecap = { period -> com.sanobld.laststats.ui.screens.recap.openRecapStory(n, period) },
            )
        }
    }
}
