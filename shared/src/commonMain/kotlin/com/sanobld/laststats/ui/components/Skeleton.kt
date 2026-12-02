package com.sanobld.laststats.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.ui.theme.ImageShape
import com.sanobld.laststats.ui.theme.LocalReducedMotion
import com.sanobld.laststats.ui.theme.M3Motion
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Makes everything inside it pulse softly. No pulse when motion is reduced. */
@Composable
fun SkeletonPulse(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val reduced = LocalReducedMotion.current
    if (reduced) {
        Box(modifier) { content() }
        return
    }
    val t = rememberInfiniteTransition(label = "pulse")
    val a by t.animateFloat(
        initialValue = 1f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(1100, easing = M3Motion.EaseInOut), RepeatMode.Reverse),
        label = "alpha",
    )
    Box(modifier.graphicsLayer { alpha = a }) { content() }
}

/** One grey rounded box. [width] null fills the width. */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    width: Dp? = null,
    height: Dp = 14.dp,
    radius: Dp = 10.dp,
) {
    Box(
        modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .height(height)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), RoundedCornerShape(radius)),
    )
}

/** A big pulsing card with the loader on top. Good for a chart or a picture while it loads. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, height: Dp = 160.dp, radius: Dp = 16.dp) {
    Box(modifier, contentAlignment = Alignment.Center) {
        SkeletonPulse { SkeletonBox(height = height, radius = radius) }
        M3Loader(size = 44.dp, shrink = true)
    }
}

/** Which page the grey background imitates. */
enum class SkeletonLayout { List, Charts, Ranking, History, Search, Favorites, Detail }

private object Sk {
    @Composable
    fun bone(w: Dp? = null, h: Dp = 14.dp, r: Dp = 10.dp, modifier: Modifier = Modifier) {
        val s = MaterialTheme.colorScheme
        Box(
            modifier
                .then(if (w != null) Modifier.width(w) else Modifier.fillMaxWidth())
                .height(h)
                .background(s.onSurface.copy(alpha = 0.13f), RoundedCornerShape(r)),
        )
    }

    @Composable
    fun card(h: Dp?, color: Color? = null, r: Dp = 16.dp, modifier: Modifier = Modifier) {
        val s = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(r)
        Box(
            modifier
                .fillMaxWidth()
                .then(if (h != null) Modifier.height(h) else Modifier)
                .background(color ?: s.surfaceContainerHighest.copy(alpha = 0.7f), shape)
                .border(1.dp, s.outlineVariant.copy(alpha = 0.3f), shape),
        )
    }

    @Composable
    fun title(w: Dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            bone(20.dp, 20.dp, 10.dp)
            Spacer(Modifier.width(8.dp))
            bone(w, 14.dp, 7.dp)
        }
    }

    @Composable
    fun chips(n: Int) {
        Row {
            for (i in 0 until n) {
                if (i > 0) Spacer(Modifier.width(8.dp))
                bone((64 + (i % 2) * 14).dp, 32.dp, 16.dp)
            }
        }
    }

    @Composable
    fun row(img: Dp = 48.dp, rank: Boolean = false, trailing: Boolean = false, round: Boolean = false) {
        Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (rank) {
                bone(22.dp, 14.dp, 7.dp)
                Spacer(Modifier.width(10.dp))
            }
            bone(img, img, if (round) img / 2 else 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                bone(150.dp, 13.dp, 6.dp)
                Spacer(Modifier.height(6.dp))
                bone(90.dp, 10.dp, 5.dp)
            }
            if (trailing) bone(36.dp, 12.dp, 6.dp)
        }
    }

    @Composable
    fun pair(h: Dp) {
        Row {
            Box(Modifier.weight(1f)) { card(h) }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) { card(h) }
        }
    }

    @Composable
    fun left(content: @Composable () -> Unit) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) { content() }
    }

    @Composable
    fun layout(kind: SkeletonLayout, s: ColorScheme, rows: Int) {
        val gap = Modifier.height(12.dp)
        when (kind) {
            SkeletonLayout.Charts -> Column {
                chips(4)
                Spacer(Modifier.height(16.dp))
                card(200.dp, color = s.primaryContainer.copy(alpha = 0.35f))
                Spacer(Modifier.height(10.dp))
                pair(90.dp)
                Spacer(Modifier.height(10.dp))
                pair(90.dp)
                Spacer(Modifier.height(20.dp))
                left { title(110.dp) }
                Spacer(gap)
                card(160.dp)
                Spacer(gap)
                card(160.dp, color = s.secondaryContainer.copy(alpha = 0.4f))
            }
            SkeletonLayout.Ranking -> Column {
                left { chips(3) }
                Spacer(Modifier.height(16.dp))
                for (i in 0 until rows + 2) row(img = 52.dp, rank = true, trailing = true)
            }
            SkeletonLayout.History -> Column {
                card(56.dp, color = s.secondaryContainer.copy(alpha = 0.4f))
                Spacer(Modifier.height(18.dp))
                left { bone(110.dp, 12.dp, 6.dp) }
                Spacer(gap)
                for (i in 0 until 4) row(img = 46.dp, trailing = true)
                Spacer(Modifier.height(8.dp))
                left { bone(90.dp, 12.dp, 6.dp) }
                Spacer(gap)
                for (i in 0 until rows) row(img = 46.dp, trailing = true)
            }
            SkeletonLayout.Search -> Column {
                card(56.dp, r = 28.dp)
                Spacer(Modifier.height(14.dp))
                left { chips(3) }
                Spacer(Modifier.height(20.dp))
                left { title(100.dp) }
                Spacer(gap)
                for (i in 0 until rows) row(img = 48.dp, round = i % 3 == 0)
            }
            SkeletonLayout.Favorites -> Column {
                card(52.dp, r = 26.dp)
                Spacer(Modifier.height(16.dp))
                for (r in 0 until 3) {
                    Row {
                        Box(Modifier.weight(1f).aspectRatio(1.25f)) { card(null, modifier = Modifier.fillMaxSize()) }
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f).aspectRatio(1.25f)) { card(null, modifier = Modifier.fillMaxSize()) }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            SkeletonLayout.Detail -> Column {
                card(230.dp, color = s.primaryContainer.copy(alpha = 0.35f), r = 24.dp)
                Spacer(Modifier.height(16.dp))
                left { bone(200.dp, 20.dp, 8.dp) }
                Spacer(Modifier.height(8.dp))
                left { bone(120.dp, 12.dp, 6.dp) }
                Spacer(Modifier.height(18.dp))
                Row {
                    Box(Modifier.weight(1f)) { card(70.dp) }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) { card(70.dp) }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) { card(70.dp) }
                }
                Spacer(Modifier.height(20.dp))
                left { title(100.dp) }
                Spacer(gap)
                for (i in 0 until 4) row(img = 44.dp)
            }
            SkeletonLayout.List -> Column {
                for (i in 0 until rows) row(img = 48.dp)
            }
        }
    }
}

/**
 * Full page loading background: grey shapes laid out like the page that is loading,
 * with the loader in the middle. [header] is the old flag for [SkeletonLayout.Charts].
 */
@Composable
fun SkeletonList(
    modifier: Modifier = Modifier,
    rows: Int = 8,
    header: Boolean = false,
    layout: SkeletonLayout? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val kind = layout ?: if (header) SkeletonLayout.Charts else SkeletonLayout.List
    Box(modifier.fillMaxSize()) {
        SkeletonPulse(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 900.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                ) {
                    Sk.layout(kind, scheme, rows)
                }
            }
        }
        M3Loader(Modifier.fillMaxSize())
    }
}

// ── Loading indicator: a soft shape that turns and morphs ────────────────────

private const val LOADER_STEPS = 140

// Only the soft rounded shapes of the app: squircle and oval.
private val loaderShapeIds = intArrayOf(5, 7)
private val loaderRadiiCache = HashMap<Int, FloatArray>()

/** Samples a shape into one radius per angle, so two shapes can be blended point by point. */
private fun loaderRadii(index: Int): FloatArray = loaderRadiiCache.getOrPut(index) {
    val side = 100f
    val path = ImageShape(index).createOutline(Size(side, side), LayoutDirection.Ltr, Density(1f)).asPath()
    val measure = PathMeasure()
    measure.setPath(path, false)
    val length = measure.length
    val bins = FloatArray(LOADER_STEPS)
    var d = 0f
    val twoPi = (PI * 2).toFloat()
    while (d < length) {
        val p = measure.getPosition(d) - Offset(side / 2, side / 2)
        var a = atan2(p.y, p.x)
        if (a < 0) a += twoPi
        val k = floor(a / twoPi * LOADER_STEPS).toInt() % LOADER_STEPS
        val dist = p.getDistance()
        if (dist > bins[k]) bins[k] = dist
        d += 0.4f
    }
    for (k in 0 until LOADER_STEPS) {
        if (bins[k] == 0f) bins[k] = bins[(k + LOADER_STEPS - 1) % LOADER_STEPS]
    }
    var mx = 0f
    for (v in bins) mx = max(mx, v)
    if (mx <= 0f) mx = 1f
    FloatArray(LOADER_STEPS) { bins[it] / mx }
}

/**
 * The loader of the whole app. [color] null draws the shape in a round container;
 * a colour draws only the shape (for buttons). [progress] drives the turn from outside (pull to refresh).
 */
@Composable
fun M3LoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color? = null,
    progress: (() -> Float)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    val turn = rememberInfiniteTransition(label = "loader")
    val auto by turn.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    val container = if (color == null) scheme.primaryContainer else null
    val shapeColor = color ?: scheme.primary
    val description = tx("a11y_loading")
    Canvas(modifier.size(size).semantics { contentDescription = description }) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = min(this.size.width, this.size.height) / 2f
        if (container != null) drawCircle(container, r, c)
        val t = progress?.invoke() ?: if (reduced) 0f else auto
        val n = loaderShapeIds.size
        val f = t * n
        val i = floor(f).toInt() % n
        val local = f - floor(f)
        // Hold the shape for a moment, then morph into the next one.
        val m = if (local < 0.35f) 0f else M3Motion.EaseInOutCubic.transform((local - 0.35f) / 0.65f)
        val rad = r * (if (container == null) 0.95f else 0.58f)
        val ra = loaderRadii(loaderShapeIds[i])
        val rb = loaderRadii(loaderShapeIds[(i + 1) % n])
        val path = Path()
        for (k in 0 until LOADER_STEPS) {
            val th = k.toFloat() / LOADER_STEPS * (PI * 2).toFloat()
            val rs = ra[k] * (1 - m) + rb[k] * m
            val x = cos(th) * rad * rs
            val y = sin(th) * rad * rs
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        withTransform({
            translate(c.x, c.y)
            rotate(t * 360f, Offset.Zero)
        }) {
            drawPath(path, shapeColor)
        }
    }
}

/** Small loader that takes the size of the box around it (32 dp when there is none). */
@Composable
fun M3Spinner(modifier: Modifier = Modifier, color: Color? = null) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val tight = minWidth == maxWidth && minHeight == maxHeight
        val size = if (tight) min(maxWidth.value, maxHeight.value).dp else 32.dp
        M3LoadingIndicator(size = size, color = color)
    }
}

/** Soft box with a small loader. For pictures that are still loading. */
@Composable
fun M3ImagePlaceholder(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        val w = if (maxWidth.value.isFinite() && maxWidth.value < 10000f) maxWidth.value else 48f
        val h = if (maxHeight.value.isFinite() && maxHeight.value < 10000f) maxHeight.value else 48f
        val size = (min(w, h) * 0.5f).coerceIn(16f, 56f).dp
        M3LoadingIndicator(size = size)
    }
}

/**
 * One loader for the whole app: same shape, same size and the same fade and scale entrance on every page.
 * [shrink] true takes only the space of its content (inside a card or dialog).
 */
@Composable
fun M3Loader(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    label: (@Composable () -> Unit)? = null,
    color: Color? = null,
    shrink: Boolean = false,
) {
    val v = remember { Animatable(0f) }
    LaunchedEffect(Unit) { v.animateTo(1f, tween(260, easing = M3Motion.EmphasizedDecelerate)) }
    val inner: @Composable () -> Unit = {
        Column(
            Modifier.graphicsLayer {
                alpha = v.value.coerceIn(0f, 1f)
                val sc = 0.8f + 0.2f * v.value
                scaleX = sc
                scaleY = sc
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            M3LoadingIndicator(size = size, color = color)
            if (label != null) {
                Spacer(Modifier.height(16.dp))
                label()
            }
        }
    }
    if (shrink) {
        Box(modifier) { inner() }
    } else {
        Box(modifier, contentAlignment = Alignment.Center) { inner() }
    }
}

/** One progress bar for the whole app: rounded pill, 6 or 8 dp, value changes are animated. */
@Composable
fun M3LinearProgress(
    modifier: Modifier = Modifier,
    value: Float? = null,
    minHeight: Dp = 6.dp,
    color: Color? = null,
    backgroundColor: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val h = if (minHeight >= 8.dp) 8.dp else 6.dp
    val fg = color ?: scheme.primary
    val bg = backgroundColor ?: scheme.primary.copy(alpha = 0.15f)
    if (value == null) {
        androidx.compose.material3.LinearProgressIndicator(
            modifier = modifier.fillMaxWidth().height(h).clip(CircleShape),
            color = fg,
            trackColor = bg,
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    } else {
        val v by animateFloatAsState(
            value.coerceIn(0f, 1f), tween(400, easing = M3Motion.EmphasizedDecelerate), label = "progress",
        )
        androidx.compose.material3.LinearProgressIndicator(
            progress = { v },
            modifier = modifier.fillMaxWidth().height(h).clip(CircleShape),
            color = fg,
            trackColor = bg,
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

/**
 * Pull to refresh with the app's own loader. Pull down at the top: the loader fades in and turns a little
 * more with every bit you pull. Let go past the mark: it spins while [onRefresh] runs, then fades out.
 */
@Composable
fun M3Refresh(
    onRefresh: suspend () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val trigger = with(density) { 80.dp.toPx() }
    val maxPull = trigger * 1.6f
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    var pull by remember { mutableFloatStateOf(0f) }
    var refreshing by remember { mutableStateOf(false) }
    val visible = remember { Animatable(0f) }
    val spin = remember { Animatable(0f) }

    fun setPull(v: Float) {
        pull = v
        if (v > 6f) {
            scope.launch { if (visible.value < 1f) visible.animateTo(1f, tween(220)) }
            scope.launch { spin.snapTo((v / trigger * 0.75f).coerceIn(0f, 1f)) }
        } else if (visible.value > 0f) {
            scope.launch { visible.animateTo(0f, tween(220)) }
        }
    }

    fun release() {
        pull = 0f
        scope.launch { visible.animateTo(0f, tween(220)) }
    }

    fun run() {
        refreshing = true
        pull = trigger
        scope.launch {
            val spinner = launch {
                if (!reduced) {
                    while (true) {
                        spin.snapTo(0f)
                        spin.animateTo(1f, tween(3600, easing = LinearEasing))
                    }
                }
            }
            try {
                onRefresh()
            } finally {
                visible.animateTo(0f, tween(220))
                spinner.cancel()
                pull = 0f
                refreshing = false
            }
        }
    }

    val connection = remember(trigger, maxPull) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Pushing back up while pulled: use the movement to shrink the pull first.
                if (!refreshing && source == NestedScrollSource.UserInput && pull > 0f && available.y < 0f) {
                    val used = max(available.y, -pull)
                    setPull(pull + used)
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // The list is at the top and the finger keeps pulling down.
                if (!refreshing && source == NestedScrollSource.UserInput && available.y > 0f) {
                    setPull((pull + available.y * 0.6f).coerceIn(0f, maxPull))
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!refreshing && pull > 0f) {
                    if (pull >= trigger) run() else release()
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Box(modifier.nestedScroll(connection)) {
        content()
        val v = M3Motion.EaseOut.transform(visible.value.coerceIn(0f, 1f))
        if (v > 0f) {
            Box(
                Modifier
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = v
                        val dy = if (refreshing) 28.dp.toPx() else (pull * 0.6f).coerceIn(0f, 56.dp.toPx())
                        translationY = dy - 20.dp.toPx()
                        val sc = 0.5f + 0.5f * v
                        scaleX = sc
                        scaleY = sc
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                M3LoadingIndicator(size = 36.dp, progress = { spin.value })
            }
        }
    }
}
