package com.sanobld.laststats.ui.screens.setup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.model.NewsItem
import com.sanobld.laststats.ui.components.BrandIcon
import com.sanobld.laststats.ui.components.M3CookieBadge
import com.sanobld.laststats.ui.components.M3PressCard
import com.sanobld.laststats.ui.theme.ImageShape
import com.sanobld.laststats.ui.theme.m3Clickable

/**
 * What the sign-in screen shows when nobody is signed in (and not when an account is added
 * from the settings): the project news and the restore of a backup.
 */
class SetupHome(
    val news: List<NewsItem>,
    val unread: Int,
    val onOpenNews: () -> Unit,
)

/** Slim banner above the title: the latest news; a tap opens the news page. */
@Composable
internal fun NewsBanner(home: SetupHome, modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    val latest = home.news.firstOrNull()
    Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(s.surfaceContainerHigh)
            .m3Clickable(onClick = home.onOpenNews, shape = CircleShape, role = Role.Button)
            .padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.clip(CircleShape).background(if (home.unread > 0) s.primary else s.secondaryContainer)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Campaign, null, Modifier.size(16.dp),
                    tint = if (home.unread > 0) s.onPrimary else s.onSecondaryContainer,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (home.unread > 0) tx("su_news_new") else tx("su_news"),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                    color = if (home.unread > 0) s.onPrimary else s.onSecondaryContainer,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            latest?.let { (if (it.emoji.isNotEmpty()) it.emoji + " " else "") + it.title } ?: tx("su_news_all"),
            Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.labelLarge, color = s.onSurface,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = s.onSurfaceVariant)
    }
}

/** Big title and one line on what the app does. */
@Composable
internal fun SetupHero(big: Boolean) {
    val s = MaterialTheme.colorScheme
    Text(
        tx("su_hero_t"),
        style = if (big) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.ExtraBold,
        color = s.onSurface,
        lineHeight = if (big) 52.sp else 42.sp,
    )
    Spacer(Modifier.height(10.dp))
    Text(tx("su_hero_s"), style = MaterialTheme.typography.bodyLarge, color = s.onSurfaceVariant)
}

/**
 * A still preview of what the app shows, drawn with the app's own colours and shapes:
 * plays with a bar chart, top artists in Material shapes, the listening calendar.
 */
@Composable
internal fun SetupShowcase(modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 228.dp) {
    val s = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Plays of the year with monthly bars
        Column(
            Modifier.weight(1.1f).fillMaxHeight().clip(RoundedCornerShape(32.dp)).background(s.primary).padding(18.dp),
        ) {
            Icon(Icons.Rounded.GraphicEq, null, Modifier.size(22.dp), tint = s.onPrimary)
            Spacer(Modifier.height(10.dp))
            Text(tx("su_demo_plays"), style = MaterialTheme.typography.labelLarge, color = s.onPrimary.copy(alpha = 0.8f))
            Text("24 815", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = s.onPrimary)
            Spacer(Modifier.weight(1f))
            val bar = s.onPrimary
            val heights = floatArrayOf(0.35f, 0.5f, 0.42f, 0.7f, 0.55f, 0.8f, 0.62f, 1f, 0.74f, 0.58f, 0.86f, 0.66f)
            Canvas(Modifier.fillMaxWidth().height(64.dp)) {
                val gap = 4.dp.toPx()
                val w = (size.width - gap * (heights.size - 1)) / heights.size
                heights.forEachIndexed { i, h ->
                    val bh = size.height * h
                    drawRoundRect(
                        color = bar.copy(alpha = if (i == 7) 1f else 0.45f),
                        topLeft = Offset(i * (w + gap), size.height - bh),
                        size = Size(w, bh),
                        cornerRadius = CornerRadius(w / 2f, w / 2f),
                    )
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top artists, each in a Material shape
            Column(
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(s.tertiaryContainer).padding(14.dp),
            ) {
                Text(tx("su_demo_top"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = s.onTertiaryContainer)
                Spacer(Modifier.weight(1f))
                Box(Modifier.fillMaxWidth().height(44.dp)) {
                    val colors = listOf(s.tertiary, s.primary, s.secondary)
                    val shapes = listOf(0, 6, 4)
                    for (i in 0 until 3) {
                        Box(
                            Modifier.offset(x = (i * 30).dp).size(44.dp).clip(ImageShape(shapes[i])).background(colors[i]),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${i + 1}", fontWeight = FontWeight.ExtraBold, color = s.surface, fontSize = 16.sp)
                        }
                    }
                }
            }
            // Listening calendar
            Column(
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(s.secondaryContainer).padding(14.dp),
            ) {
                Text(tx("su_demo_calendar"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = s.onSecondaryContainer)
                Spacer(Modifier.weight(1f))
                val dot = s.secondary
                Canvas(Modifier.fillMaxWidth().height(40.dp)) {
                    val rows = 4
                    val cols = 10
                    val gap = 3.dp.toPx()
                    val cell = minOf((size.width - gap * (cols - 1)) / cols, (size.height - gap * (rows - 1)) / rows)
                    for (r in 0 until rows) for (c in 0 until cols) {
                        // Fixed pattern: looks like a real month of listening
                        val v = ((r * 7 + c * 3 + (r * c) % 5) % 6) / 5f
                        drawRoundRect(
                            color = dot.copy(alpha = 0.15f + 0.85f * v),
                            topLeft = Offset(c * (cell + gap), r * (cell + gap)),
                            size = Size(cell, cell),
                            cornerRadius = CornerRadius(cell / 3f, cell / 3f),
                        )
                    }
                }
            }
        }
    }
}

/** Small pills under the preview: what else the app does. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FeaturePills(modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    val items: List<Pair<ImageVector, String>> = listOf(
        Icons.Rounded.AutoAwesome to tx("su_feat_recaps"),
        Icons.Rounded.EmojiEvents to tx("su_feat_ranks"),
        Icons.Rounded.Widgets to tx("su_feat_widgets"),
        Icons.Rounded.MergeType to tx("su_feat_merge"),
        Icons.Rounded.CloudOff to tx("su_feat_offline"),
    )
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((icon, label) in items) {
            Row(
                Modifier.clip(CircleShape).border(1.dp, s.outlineVariant, CircleShape).padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, Modifier.size(16.dp), tint = s.primary)
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = s.onSurface)
            }
        }
    }
}

/**
 * One service to sign in with. [main] is the recommended one: filled with the main colour.
 * [warn] marks the badge as a warning (Last.fm API is paid).
 */
@Composable
internal fun ServiceCard(
    asset: String,
    fallback: ImageVector,
    title: String,
    badge: String,
    subtitle: String,
    main: Boolean,
    warn: Boolean,
    onClick: () -> Unit,
) {
    val s = MaterialTheme.colorScheme
    val bg = if (main) s.primaryContainer else s.surfaceContainerHigh
    val fg = if (main) s.onPrimaryContainer else s.onSurface
    val sub = if (main) s.onPrimaryContainer.copy(alpha = 0.8f) else s.onSurfaceVariant
    M3PressCard(color = bg, padding = 16.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            M3CookieBadge(color = if (main) s.primary else s.secondaryContainer, size = 52.dp) {
                BrandIcon(asset, fallback, size = 26.dp, color = if (main) s.onPrimary else s.onSecondaryContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = fg)
                if (badge.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.clip(CircleShape)
                            .background(
                                when {
                                    warn -> s.errorContainer
                                    main -> s.primary
                                    else -> s.secondaryContainer
                                },
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                            color = when {
                                warn -> s.onErrorContainer
                                main -> s.onPrimary
                                else -> s.onSecondaryContainer
                            },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = sub)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.ChevronRight, null, tint = sub)
        }
    }
}

/** The app mark used in the top bar: equalizer in a cookie. */
@Composable
internal fun SetupMark(size: androidx.compose.ui.unit.Dp = 36.dp) {
    val s = MaterialTheme.colorScheme
    M3CookieBadge(color = s.primary, size = size, lobes = 9) {
        Icon(Icons.Rounded.GraphicEq, null, Modifier.size(size * 0.55f), tint = s.onPrimary)
    }
}
