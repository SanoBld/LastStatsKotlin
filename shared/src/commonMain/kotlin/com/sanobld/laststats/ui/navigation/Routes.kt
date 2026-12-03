package com.sanobld.laststats.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import com.sanobld.laststats.core.L

/** Top level screens. Settings is a tab only in the wide layout (side rail). */
enum class AppTab(val outlined: ImageVector, val filled: ImageVector) {
    Dashboard(Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
    Search(Icons.Outlined.Search, Icons.Rounded.Search),
    Rankings(Icons.Outlined.EmojiEvents, Icons.Rounded.EmojiEvents),
    Charts(Icons.Outlined.AutoGraph, Icons.Rounded.AutoGraph),
    History(Icons.Outlined.History, Icons.Rounded.History),
    Settings(Icons.Outlined.Settings, Icons.Rounded.Settings);

    val label: String
        get() = when (this) {
            Dashboard -> L.navDashboard
            Search -> L.navSearch
            Rankings -> L.navRankings
            Charts -> L.navCharts
            History -> L.navHistory
            Settings -> L.navSettings
        }

    companion object {
        /** Tabs shown in the bottom bar (every tab but Settings). */
        const val NARROW_COUNT = 5
        const val HISTORY_INDEX = 4
        const val SEARCH_INDEX = 1
    }
}

/** A page pushed over the tabs. [key] stops the same page from being pushed twice in a row. */
class PageRoute(
    val key: String,
    val content: @Composable (NavController) -> Unit,
)

/**
 * The navigation state: the selected tab and a stack of pages pushed above it.
 * A popped page keeps its place until its exit animation ends, then [remove] drops it.
 */
@Stable
class NavController(startTab: Int = 0) {
    @Stable
    class Entry(val id: Long, val route: PageRoute) {
        var closing by mutableStateOf(false)

        /** True once the page has fully entered (opaque, covering everything below it). */
        var settled by mutableStateOf(false)
    }

    private val _stack = mutableStateListOf<Entry>()
    private var nextId = 0L

    /** Pages from the bottom to the top. A closing page is still listed until its animation ends. */
    val stack: List<Entry> get() = _stack

    var selectedTab by mutableIntStateOf(startTab.coerceIn(0, AppTab.entries.size - 1))
        private set

    /** True when at least one page sits above the tabs and is not already closing. */
    val canPop: Boolean get() = _stack.any { !it.closing }

    /** Index in [stack] of the highest page that fully covers what is below, or -1. */
    val coverIndex: Int get() = _stack.indexOfLast { it.settled && !it.closing }

    fun push(key: String, content: @Composable (NavController) -> Unit) {
        val top = _stack.lastOrNull { !it.closing }
        if (top != null && top.route.key == key) return
        _stack.add(Entry(nextId++, PageRoute(key, content)))
    }

    /** Closes the top page. False when there is none. */
    fun pop(): Boolean {
        val top = _stack.lastOrNull { !it.closing } ?: return false
        top.closing = true
        return true
    }

    fun popToRoot() {
        for (e in _stack) e.closing = true
    }

    internal fun remove(id: Long) {
        _stack.removeAll { it.id == id }
    }

    fun selectTab(index: Int) {
        selectedTab = index.coerceIn(0, AppTab.entries.size - 1)
        popToRoot()
    }

    fun selectTab(tab: AppTab) = selectTab(tab.ordinal)
}

val LocalNavController = staticCompositionLocalOf<NavController> {
    error("NavController is not provided")
}

@Composable
fun currentNav(): NavController = LocalNavController.current
