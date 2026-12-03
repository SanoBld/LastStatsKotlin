package com.sanobld.laststats.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.data.local.Prefs
import androidx.compose.runtime.collectAsState as collectFlowAsState
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.ui.screens.onboarding.OnboardingFlow
import com.sanobld.laststats.ui.screens.setup.SetupScreen
import com.sanobld.laststats.ui.theme.M3Transitions
import com.sanobld.laststats.ui.theme.M3Origin
import com.sanobld.laststats.ui.theme.LocalReducedMotion
import com.sanobld.laststats.ui.theme.blockPointerInput
import com.sanobld.laststats.ui.theme.LocalPageActive
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.TransformOrigin

/**
 * Root of the screens.
 *
 * Signed out (no username or no key): the sign-in flow.
 * Signed in: the tabs with a stack of pages above them.
 *
 * The person is signed in as soon as a username and a key are saved.
 * Logout removes them, so this switches back to sign-in by itself.
 */
@Composable
fun AppNavigation() {
    val settings = AppContainer.instance.settings
    val username by settings.collectAsState(Prefs.username)
    val apiKey by settings.collectAsState(Prefs.apiKey)
    val signedIn = username.isNotEmpty() && apiKey.isNotEmpty()
    val onboarding by AppContainer.instance.onboardingPending.collectFlowAsState()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        if (signedIn && onboarding) {
            OnboardingFlow()
        } else if (signedIn) {
            // A new account starts again on the saved start tab.
            key(username) { MainHost() }
        } else {
            SignedOutHost()
        }
    }
}

@Composable
private fun MainHost() {
    val settings = AppContainer.instance.settings
    val nav = remember {
        NavController(startTab = settings.get(Prefs.startupTab).coerceIn(0, AppTab.HISTORY_INDEX))
    }

    CompositionLocalProvider(LocalNavController provides nav) {
        com.sanobld.laststats.ui.screens.home.HomeEffects(nav)
        com.sanobld.laststats.ui.screens.detail.InstallDetailOpener(nav)
        com.sanobld.laststats.ui.screens.achievements.InstallAchievementsOpener(nav)
        com.sanobld.laststats.ui.screens.profile.InstallProfileOpener(nav)
        com.sanobld.laststats.ui.screens.compare.InstallTasteCompareOpener(nav)
        com.sanobld.laststats.ui.screens.folders.FolderSheetHost(nav)
        Box(Modifier.fillMaxSize()) {
            // Under an opaque page the tabs are neither drawn nor animated (saves GPU and battery).
            val covered = nav.coverIndex >= 0
            Box(Modifier.fillMaxSize().drawWithContent { if (!covered) drawContent() }) {
                CompositionLocalProvider(LocalPageActive provides !covered) {
                    AdaptiveScaffold(
                        selectedIndex = nav.selectedTab,
                        onSelect = { nav.selectTab(it) },
                        onEscape = { nav.pop() },
                    ) { index ->
                        TabContent(AppTab.entries[index])
                    }
                }
            }
            PageStack(nav)
        }
    }

    PlatformBackHandler(enabled = nav.canPop) { nav.pop() }
}

/**
 * Pages pushed above the tabs. Each one slides in. When it is popped it slides out,
 * and only then leaves the stack, so the exit animation always plays.
 */
@Composable
private fun PageStack(nav: NavController) {
    val reduced = LocalReducedMotion.current
    val cover = nav.coverIndex
    for ((index, entry) in nav.stack.withIndex()) {
        key(entry.id) {
            val hidden = index < cover
            val visible = remember { MutableTransitionState(false) }
            visible.targetState = !entry.closing
            // Where the page grows from: the tap that opened it, fixed for the life of the page.
            val fromItem = remember { M3Origin.fresh() }
            val origin = remember { if (fromItem) M3Origin.transformOrigin() else TransformOrigin.Center }
            AnimatedVisibility(
                visibleState = visible,
                enter = if (reduced) fadeIn() else M3Transitions.pageEnter(origin, fromItem),
                exit = if (reduced) fadeOut() else M3Transitions.pageExit(origin, fromItem),
            ) {
                Surface(
                    Modifier.fillMaxSize().drawWithContent { if (!hidden) drawContent() },
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    CompositionLocalProvider(LocalPageActive provides (!hidden && !entry.closing)) {
                        entry.route.content(nav)
                    }
                }
                // A closing page no longer takes taps (no double action while it leaves).
                if (entry.closing) Box(Modifier.fillMaxSize().blockPointerInput())
            }
            LaunchedEffect(visible.isIdle, visible.currentState) {
                entry.settled = visible.isIdle && visible.currentState
                if (visible.isIdle && !visible.currentState) nav.remove(entry.id)
            }
        }
    }
}

/** What each tab shows. Every tab screen is plugged in here as it is written. */
@Composable
internal fun TabContent(tab: AppTab) {
    when (tab) {
        AppTab.Dashboard -> com.sanobld.laststats.ui.screens.dashboard.DashboardPage()
        AppTab.Charts -> com.sanobld.laststats.ui.screens.charts.ChartsPage()
        AppTab.Rankings -> com.sanobld.laststats.ui.screens.rankings.RankingsPage()
        AppTab.Search -> com.sanobld.laststats.ui.screens.search.SearchPage()
        AppTab.History -> com.sanobld.laststats.ui.screens.history.HistoryPage()
        AppTab.Settings -> com.sanobld.laststats.ui.screens.settings.SettingsPage()
    }
}

/** Shown by a tab whose screen is not written yet. It shows the real tab name and icon. */
@Composable
private fun TabPending(tab: AppTab) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = tab.filled,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

/** Sign-in flow. */
@Composable
private fun SignedOutHost() {
    SetupScreen()
}
