package com.sanobld.laststats.ui.screens.recap

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.model.RankedEntry
import com.sanobld.laststats.ui.theme.LocalReducedMotion
import com.sanobld.laststats.ui.theme.m3Clickable
import com.sanobld.laststats.ui.theme.rememberLoop

/** Packs opened during this visit of the year recap, so going back does not seal them again. */
internal object YrPackMemory {
    val opened = mutableStateMapOf<String, Boolean>()
    val picked = mutableStateMapOf<String, Int>()
}

/**
 * Collectible cards (as in the original app): a sealed pack holding the top 5.
 * Drag the top of the pack down (or tap it) to tear it open; the cards come out, one is
 * shown big with its stats, the others below can be tapped to bring them forward.
 * [stats] gives the four label/value lines of a card.
 */
@Composable
internal fun YrPack(
    key: String,
    year: Int,
    type: String,
    title: String,
    items: List<RankedEntry>,
    stats: (RankedEntry) -> List<Pair<String, String>>,
) {
    val opened = YrPackMemory.opened[key] == true
    fun open() {
        YrPackMemory.opened[key] = true
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AnimatedContent(
            targetState = opened,
            transitionSpec = {
                (fadeIn(tween(380)) + scaleIn(tween(420), initialScale = 0.85f)) togetherWith fadeOut(tween(220))
            },
            label = "yrPack",
        ) { isOpen ->
            if (!isOpen) {
                SealedPack(year, title, type, items.first()) { open() }
            } else {
                OpenedPack(key, type, items, stats)
            }
        }
    }
}

@Composable
private fun SealedPack(year: Int, title: String, type: String, top: RankedEntry, onOpen: () -> Unit) {
    val s = MaterialTheme.colorScheme
    val shimmer = rememberLoop(3200, enabled = !LocalReducedMotion.current)
    var pull by remember { mutableStateOf(0f) }
    val pullK by animateFloatAsState((pull / 140f).coerceIn(0f, 1f), label = "pull")
    val pulse = rememberLoop(2400, enabled = !LocalReducedMotion.current)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(tx("yr_pack_intro"), textAlign = TextAlign.Center, color = yrSoft(s), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .width(230.dp).height(330.dp)
                .graphicsLayer {
                    val k = 1f - kotlin.math.abs(pulse.value * 2f - 1f)
                    val sc = 1f + 0.015f * k
                    scaleX = sc
                    scaleY = sc
                    rotationZ = -2f + 4f * pullK
                }
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(s.primary, s.tertiary, s.primary)))
                .drawWithContent {
                    drawContent()
                    // Moving foil reflection
                    val x = size.width * (shimmer.value * 2f - 0.5f)
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
                            start = Offset(x - 120f, 0f), end = Offset(x + 120f, size.height),
                        ),
                    )
                }
                .m3Clickable(onOpen, shape = RoundedCornerShape(28.dp)),
        ) {
            // Crimped top strip: drag it down to tear the pack
            Box(
                Modifier.fillMaxWidth().height(58.dp)
                    .graphicsLayer { translationY = pullK * 26.dp.toPx(); alpha = 1f - 0.4f * pullK }
                    .background(Color.Black.copy(alpha = 0.18f))
                    .drawWithContent {
                        drawContent()
                        drawLine(
                            Color.White.copy(alpha = 0.55f), Offset(0f, size.height), Offset(size.width, size.height),
                            strokeWidth = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
                        )
                    }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (pull > 90f) onOpen() else pull = 0f },
                            onDragCancel = { pull = 0f },
                        ) { change, amount ->
                            change.consume()
                            pull = (pull + amount).coerceAtLeast(0f)
                            if (pull > 160f) onOpen()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.KeyboardDoubleArrowDown, null, tint = s.onPrimary.copy(alpha = 0.9f))
            }
            Column(
                Modifier.fillMaxSize().padding(top = 70.dp, start = 18.dp, end = 18.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(tx("yr_pack_cards").uppercase(), color = s.onPrimary.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    title, color = s.onPrimary, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.weight(1f))
                // The top item peeks out, blurred by the wrapping
                Box(Modifier.graphicsLayer { alpha = 0.55f }) {
                    YrImg(top.name, if (type == "artists") "" else top.artist, type, 96.dp, shapeIndex = 2)
                }
                Spacer(Modifier.weight(1f))
                Text("$year", color = s.onPrimary, style = MaterialTheme.typography.displaySmall)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(tx("yr_pack_hint"), textAlign = TextAlign.Center, color = yrSoft(s), fontSize = 13.sp)
    }
}

@Composable
private fun OpenedPack(key: String, type: String, items: List<RankedEntry>, stats: (RankedEntry) -> List<Pair<String, String>>) {
    val s = MaterialTheme.colorScheme
    val picked = (YrPackMemory.picked[key] ?: 0).coerceIn(0, items.lastIndex)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            targetState = picked,
            transitionSpec = { (fadeIn(tween(260)) + scaleIn(tween(320), initialScale = 0.92f)) togetherWith fadeOut(tween(160)) },
            label = "yrCard",
        ) { i ->
            BigCard(i + 1, type, items[i], stats(items[i]))
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEachIndexed { i, r ->
                val on = i == picked
                val lift by animateFloatAsState(if (on) 1f else 0f, label = "lift")
                Box(
                    Modifier
                        .graphicsLayer {
                            translationY = -lift * 6.dp.toPx()
                            rotationZ = (i - items.size / 2) * 3f * (1f - lift)
                        }
                        .size(54.dp, 72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (on) s.primary else s.surfaceContainerHigh)
                        .border(2.dp, if (on) s.primary else Color.Transparent, RoundedCornerShape(12.dp))
                        .m3Clickable({ YrPackMemory.picked[key] = i }, shape = RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    YrImg(r.name, if (type == "artists") "" else r.artist, type, 44.dp, shapeIndex = 2)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape)
                            .background(if (on) s.onPrimary else s.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${i + 1}", fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (on) s.primary else s.onPrimary)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(tx("yr_card_tap"), textAlign = TextAlign.Center, color = yrSoft(s), fontSize = 12.sp)
    }
}

@Composable
private fun BigCard(rank: Int, type: String, r: RankedEntry, lines: List<Pair<String, String>>) {
    val s = MaterialTheme.colorScheme
    Column(
        Modifier.width(260.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.verticalGradient(listOf(s.primaryContainer, s.surfaceContainerHigh)))
            .border(2.dp, s.primary.copy(alpha = 0.5f), RoundedCornerShape(32.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(12.dp)).background(s.primary).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text("#$rank", color = s.onPrimary, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        YrImg(r.name, if (type == "artists") "" else r.artist, type, 150.dp, shapeIndex = if (type == "artists") 2 else 0)
        Spacer(Modifier.height(12.dp))
        Text(
            r.name, textAlign = TextAlign.Center, color = s.onPrimaryContainer,
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        if (type != "artists" && r.artist.isNotEmpty()) {
            Text(r.artist, color = yrSoft(s), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        for (row in lines.chunked(2)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((label, value) in row) {
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(s.surface.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(label, color = yrSoft(s), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(value, color = s.onSurface, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
