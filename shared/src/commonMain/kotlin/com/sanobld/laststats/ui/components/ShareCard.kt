package com.sanobld.laststats.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.laststats.ui.theme.CookieShape

/** The LastStats logo (three bars and a dot), drawn from the same geometry as the SVG. */
@Composable
fun AppLogo(size: Dp = 24.dp, color: Color = MaterialTheme.colorScheme.onSurface, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 1024f
        fun bar(x: Float, y: Float, w: Float, h: Float) {
            drawRoundRect(color, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(36f * u, 36f * u))
        }
        bar(349f, 374f, 72f, 290f)
        bar(476f, 299f, 72f, 440f)
        bar(603f, 399f, 72f, 240f)
        drawCircle(color, 48f * u, Offset(512f * u, 843f * u))
    }
}

/** Soft decorative cookie shape for card corners. */
@Composable
fun ShareBlob(size: Dp, color: Color, modifier: Modifier = Modifier, lobes: Int = 8, amplitude: Float = 0.07f) {
    Box(modifier.size(size).background(color, CookieShape(lobes, amplitude)))
}

/** Small corner mark: "LastStats" and the logo. Put it bottom right or top left. */
@Composable
fun ShareMark(color: Color, modifier: Modifier = Modifier, k: Float = 1.15f) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text("LastStats", color = color, fontSize = (11f * k).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.width((5f * k).dp))
        // The logo has wide empty side margins: keep only 40 % of its width so the gap stays small
        val logoSize = (30f * k).dp
        Box(
            Modifier.layout { measurable, constraints ->
                val p = measurable.measure(constraints)
                val w = (p.width * 0.4f).toInt()
                layout(w, p.height) { p.place(-(p.width - w) / 2, 0) }
            },
        ) { AppLogo(logoSize, color) }
    }
}

/** Rank number inside a cookie shape. */
@Composable
fun ShareRank(n: Int, modifier: Modifier = Modifier, size: Dp = 26.dp) {
    val s = MaterialTheme.colorScheme
    val first = n == 1
    Box(
        modifier.size(size).background(if (first) s.primary else s.primaryContainer, CookieShape(8, 0.07f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$n",
            fontSize = (size.value * 0.5f).sp,
            fontWeight = FontWeight.Black,
            color = if (first) s.onPrimary else s.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

/** Section label (like "ARTISTS") with a small shape in front. */
@Composable
fun ShareLabel(text: String, modifier: Modifier = Modifier, k: Float = 1f) {
    val s = MaterialTheme.colorScheme
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        ShareBlob((12f * k).dp, s.primary, lobes = 6, amplitude = 0.18f)
        Spacer(Modifier.width((8f * k).dp))
        Text(
            text.uppercase(),
            color = s.primary,
            fontSize = (11f * k).sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            maxLines = 1,
        )
    }
}

/** Stat tile: big value and a small label. */
@Composable
fun ShareTile(label: String, value: String, modifier: Modifier = Modifier, k: Float = 1f) {
    val s = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape((18f * k).dp))
            .background(s.primaryContainer.copy(alpha = 0.7f))
            .padding(vertical = (6f * k).dp, horizontal = (6f * k).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        // Tight line heights: the number and its label always fit in the tile
        Text(
            value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = s.onPrimaryContainer,
            fontSize = (18f * k).sp,
            lineHeight = (20f * k).sp,
            fontWeight = FontWeight.Black,
        )
        Spacer(Modifier.height((2f * k).dp))
        // One line only: the label gets smaller to fit the tile
        FitLabel(label, s.onPrimaryContainer.copy(alpha = 0.8f), 10f * k)
    }
}

/** One-line text that shrinks until it fits its width. */
@Composable
private fun FitLabel(text: String, color: Color, sizeSp: Float) {
    var size = sizeSp
    androidx.compose.foundation.layout.BoxWithConstraints {
        // Rough estimate: a glyph is about 0.55 of the font size wide
        val avail = maxWidth.value
        val need = text.length * sizeSp * 0.55f
        if (need > avail && avail > 0f) size = (sizeSp * avail / need).coerceAtLeast(sizeSp * 0.5f)
        Text(
            text,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            color = color,
            fontSize = size.sp,
            lineHeight = (size * 1.15f).sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Frame around the content of a share image. [width] is the full image width.
 * Everything scales with it (the base design is 1080 wide), so text stays readable at any size.
 */
@Composable
fun ShareCardFrame(
    width: Dp,
    title: String,
    footer: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    accent: Color? = null,
    solid: Boolean = false,
    /** Where the data and pictures come from, written small at the bottom (as in the original app). */
    sources: String = "",
    content: @Composable () -> Unit,
) {
    val s = MaterialTheme.colorScheme
    val k = width.value / 1080f
    val tone = accent ?: s.primary
    val markK = 1.15f * width.value / 360f
    if (solid) {
        Box(
            modifier.width(width).clip(RoundedCornerShape((84f * k).dp)).background(shareSolidColor(s)),
        ) {
            Blob(s.primary.copy(alpha = 0.12f), 330f * k, Alignment.TopEnd, 90f * k, -90f * k)
            Blob(s.tertiary.copy(alpha = 0.11f), 300f * k, Alignment.BottomStart, -80f * k, 110f * k, lobes = 12)
            Blob(s.secondary.copy(alpha = 0.08f), 220f * k, Alignment.TopEnd, 120f * k, 520f * k, lobes = 6, amplitude = 0.12f)
            Column(Modifier.padding((64f * k).dp, (64f * k).dp, (64f * k).dp, (56f * k).dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShareMark(s.onSurfaceVariant, k = markK)
                    Spacer(Modifier.weight(1f))
                    if (!badge.isNullOrEmpty()) BadgePill(badge, k, s.primary, s.onPrimary)
                }
                Spacer(Modifier.height((40f * k).dp))
                TitleText(title, 52f * k, s.onSurface)
                Spacer(Modifier.height((36f * k).dp))
                content()
                if (footer.isNotEmpty()) {
                    Spacer(Modifier.height((36f * k).dp))
                    FooterText(footer, 20f * k, s.onSurfaceVariant)
                }
                if (sources.isNotEmpty()) {
                    Spacer(Modifier.height((14f * k).dp))
                    FooterText(sources, 16f * k, s.onSurfaceVariant.copy(alpha = 0.7f))
                }
            }
        }
        return
    }
    val badgeBg = if (accent == null) s.primaryContainer else tone
    val badgeFg = if (accent == null) s.onPrimaryContainer else if (tone.luminance() < 0.5f) Color.White else Color.Black
    Box(
        modifier
            .width(width)
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(s.primaryContainer.copy(alpha = 0.55f), s.surface),
                ),
            )
            .padding((28f * k).dp),
    ) {
        Box(Modifier.clip(RoundedCornerShape((40f * k).dp)).background(s.surfaceContainerHigh)) {
            Blob(s.primary.copy(alpha = 0.10f), 240f * k, Alignment.TopEnd, 70f * k, -70f * k)
            Blob(s.tertiary.copy(alpha = 0.10f), 220f * k, Alignment.BottomStart, -60f * k, 90f * k, lobes = 12)
            Column(Modifier.padding((36f * k).dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShareMark(s.onSurfaceVariant, k = markK)
                    Spacer(Modifier.weight(1f))
                    if (!badge.isNullOrEmpty()) BadgePill(badge, k, badgeBg, badgeFg)
                }
                Spacer(Modifier.height((30f * k).dp))
                TitleText(title, 44f * k, s.onSurface)
                Spacer(Modifier.height((26f * k).dp))
                content()
                if (footer.isNotEmpty()) {
                    Spacer(Modifier.height((24f * k).dp))
                    FooterText(footer, 18f * k, s.onSurfaceVariant)
                }
                if (sources.isNotEmpty()) {
                    Spacer(Modifier.height((10f * k).dp))
                    FooterText(sources, 14f * k, s.onSurfaceVariant.copy(alpha = 0.7f))
                }
            }
        }
    }
}

/** Flat background colour of the poster style. */
fun shareSolidColor(s: ColorScheme): Color = s.primaryContainer.copy(alpha = 0.45f).compositeOver(s.surface)

@Composable
private fun BadgePill(text: String, k: Float, bg: Color, fg: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(bg)
            .padding(horizontal = (22f * k).dp, vertical = (11f * k).dp),
    ) {
        Text(text, fontSize = (20f * k).sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
    }
}

@Composable
private fun TitleText(text: String, sizeSp: Float, color: Color) {
    Text(
        text,
        style = TextStyle(
            fontSize = sizeSp.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = (sizeSp * 1.1f).sp,
            letterSpacing = (-0.5f).sp,
            color = color,
            textAlign = TextAlign.Center,
        ),
    )
}

@Composable
private fun FooterText(text: String, sizeSp: Float, color: Color) {
    Text(text, fontSize = sizeSp.sp, fontWeight = FontWeight.SemiBold, color = color, textAlign = TextAlign.Center)
}

/** A blob anchored to a corner. [dx] and [dy] move it in dp (positive = right and down). */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.Blob(
    color: Color,
    size: Float,
    align: Alignment,
    dx: Float,
    dy: Float,
    lobes: Int = 8,
    amplitude: Float = 0.07f,
) {
    ShareBlob(
        size.dp,
        color,
        modifier = Modifier.align(align).offset(dx.dp, dy.dp),
        lobes = lobes,
        amplitude = amplitude,
    )
}
