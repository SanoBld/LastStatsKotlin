package com.sanobld.laststats.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.laststats.core.M3Haptic
import com.sanobld.laststats.ui.theme.CookieShape

enum class M3ButtonKind { Filled, Tonal, Outlined, Text }

/**
 * One button style for the whole app: a pill at rest that turns into a soft square when pressed.
 * Filled = main action, Tonal = second action, Outlined and Text = quiet actions.
 * While [loading] the icon becomes a spinner and the button ignores taps.
 */
@Composable
fun M3LabelButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: M3ButtonKind = M3ButtonKind.Filled,
    icon: ImageVector? = null,
    expand: Boolean = false,
    loading: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 56.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val container: Color = when (kind) {
        M3ButtonKind.Filled -> scheme.primary
        M3ButtonKind.Tonal -> scheme.secondaryContainer
        M3ButtonKind.Outlined, M3ButtonKind.Text -> Color.Transparent
    }
    val content: Color = when (kind) {
        M3ButtonKind.Filled -> scheme.onPrimary
        M3ButtonKind.Tonal -> scheme.onSecondaryContainer
        M3ButtonKind.Outlined, M3ButtonKind.Text -> scheme.primary
    }
    val active = enabled && !loading
    M3TonalButton(
        onClick = if (active) onClick else null,
        modifier = modifier
            .then(if (expand) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minWidth = 64.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .then(
                if (kind == M3ButtonKind.Outlined) {
                    Modifier.border(BorderStroke(1.dp, scheme.outline), RoundedCornerShape(height / 2))
                } else {
                    Modifier
                },
            ),
        color = container,
        radius = M3Corners.all(height / 2),
        height = height,
        padding = PaddingValues(horizontal = 24.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = content,
                )
                Spacer(Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label,
                color = content,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A card that turns squarer and shrinks a little when pressed. [onClick] null makes it a plain card. */
@Composable
fun M3PressCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    radius: Dp = 28.dp,
    padding: Dp = 16.dp,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    M3MorphSurface(
        rest = M3Corners.all(radius),
        pressed = M3Corners.all(16.dp),
        color = color,
        pressedScale = 0.97f,
        padding = PaddingValues(padding),
        haptic = M3Haptic.Light,
        contentAlignment = Alignment.TopStart,
        modifier = modifier.fillMaxWidth(),
        onLongClick = onLongClick,
        onClick = onClick,
    ) {
        content()
    }
}

/** A round-lobed "cookie" badge that holds an icon. */
@Composable
fun M3CookieBadge(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    lobes: Int = 8,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(size)
            .background(color, CookieShape(lobes = lobes, amplitude = 0.07f)),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
