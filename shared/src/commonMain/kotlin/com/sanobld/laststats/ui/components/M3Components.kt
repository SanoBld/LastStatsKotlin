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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sanobld.laststats.core.M3Haptic
import com.sanobld.laststats.core.rememberHaptics
import com.sanobld.laststats.ui.theme.CookieShape
import com.sanobld.laststats.ui.theme.m3Clickable

enum class M3ButtonKind { Filled, Tonal, Outlined, Text }

/**
 * Pill shaped button with an optional icon and a loading state.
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
    height: Dp = 52.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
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
    Box(
        modifier
            .then(if (expand) Modifier.fillMaxWidth() else Modifier)
            .height(height)
            .defaultMinSize(minWidth = 64.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .m3Clickable(
                onClick = {
                    haptic(M3Haptic.Light)
                    onClick()
                },
                shape = CircleShape,
                enabled = active,
                role = Role.Button,
            )
            .background(container, CircleShape)
            .then(
                if (kind == M3ButtonKind.Outlined) {
                    Modifier.border(BorderStroke(1.dp, scheme.outline), CircleShape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = content,
                )
                Spacer(Modifier.width(10.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = label,
                color = content,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A tappable surface with the app press effect. [onClick] null makes it a plain card. */
@Composable
fun M3PressCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    shape: Shape = RoundedCornerShape(24.dp),
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val haptic = rememberHaptics()
    Box(
        modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.m3Clickable(
                        onClick = {
                            haptic(M3Haptic.Selection)
                            onClick()
                        },
                        shape = shape,
                        role = Role.Button,
                    )
                } else {
                    Modifier.clip(shape)
                },
            )
            .background(color, shape)
            .padding(padding),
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
