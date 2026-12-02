package com.sanobld.laststats.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sanobld.laststats.core.L
import com.sanobld.laststats.data.model.NewsItem
import com.sanobld.laststats.data.model.UpdateInfo
import com.sanobld.laststats.ui.components.M3AppBar
import com.sanobld.laststats.ui.components.M3EmptyState
import com.sanobld.laststats.ui.components.M3PressCard

/** Detail map for one news item, as the detail page reads it. */
fun NewsItem.toDetail(): Map<String, String> = mapOf(
    "type" to "news", "newsType" to type, "title" to title, "body" to body,
    "url" to url, "date" to date, "emoji" to emoji,
)

/** Detail map for the update found at start-up. */
fun UpdateInfo.toDetail(): Map<String, String> = mapOf(
    "type" to "update", "title" to L.dashUpdateTitle(version, isBeta), "body" to notes,
    "url" to (if (hasDownload) downloadUrl.orEmpty() else releaseUrl),
)

/** News list. [seen] marks the rows that are already read. */
@Composable
fun NewsPage(
    items: List<NewsItem>,
    update: UpdateInfo?,
    seen: Set<String>,
    onBack: () -> Unit,
    onOpen: (Map<String, String>) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = scheme.surface) {
        Column(Modifier.fillMaxSize()) {
            M3AppBar(title = L.notifDetailTitle, onBack = onBack)
            if (items.isEmpty() && update == null) {
                M3EmptyState(Icons.Rounded.Notifications, L.notifDetailTitle)
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    if (update != null) {
                        item(key = "update") { Row2(update.toDetail(), unread = true, onOpen) }
                    }
                    items(items, key = { it.id }) { n -> Row2(n.toDetail(), unread = n.id !in seen, onOpen) }
                    item { Spacer(Modifier.size(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun Row2(detail: Map<String, String>, unread: Boolean, onOpen: (Map<String, String>) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    M3PressCard(Modifier.padding(top = 10.dp).fillMaxWidth(), radius = 20.dp, padding = 14.dp, onClick = { onOpen(detail) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val emoji = detail["emoji"].orEmpty()
            Box(Modifier.size(40.dp).clip(CircleShape).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                Text(if (emoji.isNotEmpty()) emoji else "•", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(detail["title"].orEmpty(), style = MaterialTheme.typography.bodyLarge, fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val date = detail["date"].orEmpty()
                if (date.isNotEmpty()) Text(date, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
            if (unread) Box(Modifier.size(10.dp).clip(CircleShape).background(scheme.primary))
        }
    }
}
