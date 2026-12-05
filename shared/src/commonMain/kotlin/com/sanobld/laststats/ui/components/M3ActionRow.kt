package com.sanobld.laststats.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import com.sanobld.laststats.ui.theme.toShape
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sanobld.laststats.ui.theme.CookieShape
import com.sanobld.laststats.ui.theme.LocalReducedMotion
import com.sanobld.laststats.core.M3Haptic
import com.sanobld.laststats.ui.theme.M3Motion
import com.sanobld.laststats.ui.theme.M3Switcher
import com.sanobld.laststats.ui.theme.m3Clickable
import com.sanobld.laststats.core.rememberHaptics

/** Round cookie button (56 dp), for example the heart. Off is a circle, on is a vivid cookie. */
@Composable
fun M3CircleButton(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    busy: Boolean = false,
    active: Boolean = false,
    tooltip: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    val buzz = rememberHaptics()
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val isDown = down && !reduced
    val enabled = onTap != null && !busy
    // Official M3 shapes: a circle at rest, a cookie when on (no more hand-made morph, which looked cut)
    val circle = remember { com.sanobld.laststats.ui.theme.MaterialShapes.Circle.toShape() }
    val cookie = remember { com.sanobld.laststats.ui.theme.MaterialShapes.Cookie9.toShape() }
    val turn by animateFloatAsState(if (active) 1f else 0f, M3Motion.spatialFast(), label = "turn")
    val scale by animateFloatAsState(if (isDown) 0.9f else 1f, M3Motion.spatialFast(), label = "scale")
    val bg by animateColorAsState(
        if (active) scheme.primary else scheme.primaryContainer, M3Motion.effectsFast(), label = "bg",
    )
    val fg = if (active) scheme.onPrimary else scheme.primary
    val shape = if (active) cookie else circle
    Box(
        modifier
            .size(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = 45f * turn
            }
            .alpha(if (onTap == null) 0.6f else 1f)
            .semantics {
                role = Role.Button
                if (tooltip != null) contentDescription = tooltip
            }
            .m3Clickable(
                onClick = { buzz(M3Haptic.Light); onTap?.invoke() },
                onLongClick = onLongPress?.let { l -> { buzz(M3Haptic.Medium); l() } },
                shape = shape,
                enabled = enabled || onLongPress != null,
                bounce = false,
            )
            .background(bg, shape),
        contentAlignment = Alignment.Center,
    ) {
        M3Switcher(if (busy) null else icon, durationMs = 250) { ic ->
            if (ic == null) {
                M3Spinner(Modifier.size(20.dp), color = fg)
            } else {
                Icon(ic, null, tint = fg, modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = -45f * turn })
            }
        }
    }
}

/**
 * Wide pill button (56 dp high), for example play / pause.
 * [progress] (0..1) fills the pill from the left, like a progress bar.
 */
@Composable
fun M3PillButton(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    busy: Boolean = false,
    progress: Float = 0f,
    active: Boolean = false,
    tooltip: String? = null,
    label: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    val buzz = rememberHaptics()
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val isDown = down && !reduced
    val enabled = onTap != null && !busy
    val rest = M3Corners.all(if (active) 16.dp else 28.dp)
    val pressed = M3Corners.all(if (active) 10.dp else 18.dp)
    val shape = animateM3Shape(if (isDown) pressed else rest)
    val scale by animateFloatAsState(if (isDown) 0.95f else 1f, M3Motion.spatialFast(), label = "scale")
    // Tonal at rest, the accent colour once it plays (Material You toggle: on = accent)
    val bg by animateColorAsState(
        if (active) scheme.primary else scheme.secondaryContainer, M3Motion.effectsFast(), label = "bg",
    )
    val fg = if (active) scheme.onPrimary else scheme.onSecondaryContainer
    val fill by animateFloatAsState(progress.coerceIn(0f, 1f), M3Motion.effectsFast(), label = "fill")
    Box(
        Modifier
            .fillMaxWidth()
            .then(modifier)
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (onTap == null) 0.6f else 1f)
            .semantics {
                role = Role.Button
                if (tooltip != null) contentDescription = tooltip
            }
            .m3Clickable(
                onClick = { buzz(M3Haptic.Light); onTap?.invoke() },
                shape = shape,
                enabled = enabled,
                bounce = false,
            )
            .background(bg, shape)
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        // Loading: a soft light sweeps across the pill again and again
        androidx.compose.animation.AnimatedVisibility(
            visible = busy && !reduced,
            enter = androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.fadeOut(),
            modifier = Modifier.matchParentSize(),
        ) {
            val sweep = androidx.compose.animation.core.rememberInfiniteTransition(label = "sweep")
            val x by sweep.animateFloat(
                -0.4f, 1.4f,
                androidx.compose.animation.core.infiniteRepeatable<Float>(
                    androidx.compose.animation.core.tween<Float>(1300, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                ),
                label = "x",
            )
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val c = size.width * x
                val half = size.width * 0.35f
                drawRect(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        0f to Color.Transparent, 0.5f to fg.copy(alpha = 0.22f), 1f to Color.Transparent,
                        startX = c - half, endX = c + half,
                    ),
                )
            }
        }
        // Progress fills the whole pill from the left (as before), clipped by the pill's shape
        if (fill > 0f) {
            // While it plays, the edge of the fill is a moving wave (still edge when motion is reduced)
            val wave = androidx.compose.animation.core.rememberInfiniteTransition(label = "wave")
            val ph by wave.animateFloat(
                0f, 6.2832f,
                androidx.compose.animation.core.infiniteRepeatable<Float>(androidx.compose.animation.core.tween<Float>(1400, easing = androidx.compose.animation.core.LinearEasing)),
                label = "ph",
            )
            val amp by animateFloatAsState(if (active && !reduced) 1f else 0f, M3Motion.effectsFast(), label = "amp")
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val edge = size.width * fill
                val a = 5.dp.toPx() * amp
                val path = androidx.compose.ui.graphics.Path()
                path.moveTo(0f, 0f)
                path.lineTo(edge, 0f)
                val steps = 24
                for (i in 0..steps) {
                    val y = size.height * i / steps
                    val x = edge + a * kotlin.math.sin(ph + y / size.height * 6.2832f * 1.2f)
                    path.lineTo(x, y)
                }
                path.lineTo(0f, size.height)
                path.close()
                drawPath(path, fg.copy(alpha = 0.2f))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            M3Switcher(if (busy) null else icon, durationMs = 250) { ic ->
                if (ic == null) {
                    // Expressive loading shape (morphs between Material shapes)
                    M3LoadingIndicator(size = 30.dp, color = fg)
                } else {
                    Icon(ic, null, tint = fg, modifier = Modifier.size(28.dp))
                }
            }
            if (label != null) {
                androidx.compose.foundation.layout.Spacer(Modifier.width(10.dp))
                androidx.compose.material3.Text(label, color = fg, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
            }
            // Small dancing bars while the song plays
            androidx.compose.animation.AnimatedVisibility(
                visible = active && !busy,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandHorizontally(),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkHorizontally(),
            ) {
                Row(Modifier.padding(start = 12.dp)) { PlayingBars(fg, still = reduced) }
            }
        }
    }
}

/** Round button and wide pill on one row. Any of the two can be null. */
@Composable
fun M3ActionRow(
    modifier: Modifier = Modifier,
    circle: (@Composable () -> Unit)? = null,
    pill: (@Composable () -> Unit)? = null,
) {
    if (circle == null && pill == null) return
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        circle?.invoke()
        if (circle != null && pill != null) Spacer(Modifier.width(8.dp))
        if (pill != null) {
            Box(Modifier.weight(1f)) { pill() }
        }
    }
}


/** Four rounded bars that bounce like an equalizer (shown while a song plays). */
@Composable
fun PlayingBars(color: Color, modifier: Modifier = Modifier, still: Boolean = false) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "bars")
    val ph by t.animateFloat(
        0f, 6.2832f,
        androidx.compose.animation.core.infiniteRepeatable<Float>(androidx.compose.animation.core.tween<Float>(1100, easing = androidx.compose.animation.core.LinearEasing)),
        label = "barsPh",
    )
    androidx.compose.foundation.Canvas(modifier.size(22.dp, 20.dp)) {
        val n = 4
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (n - 1)) / n
        val speeds = floatArrayOf(1f, 2f, 1f, 3f)
        val shifts = floatArrayOf(0f, 1.7f, 3.4f, 0.9f)
        for (i in 0 until n) {
            val k = if (still) 0.6f else 0.3f + 0.7f * (0.5f + 0.5f * kotlin.math.sin(ph * speeds[i] + shifts[i]))
            val h = size.height * k
            drawRoundRect(
                color, androidx.compose.ui.geometry.Offset(i * (w + gap), size.height - h),
                androidx.compose.ui.geometry.Size(w, h), androidx.compose.ui.geometry.CornerRadius(w / 2, w / 2),
            )
        }
    }
}
