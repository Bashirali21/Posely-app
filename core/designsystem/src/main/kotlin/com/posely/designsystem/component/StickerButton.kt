package com.posely.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.posely.designsystem.motion.rememberPressScale
import com.posely.designsystem.theme.Posely

/** Visual weight of a [StickerButton]. */
enum class StickerButtonStyle { Ink, Yellow, Pink, Surface }

/** Pill button with ink border; Ink is the single primary action on a screen. */
@Composable
fun StickerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: StickerButtonStyle = StickerButtonStyle.Ink,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 52.dp,
) {
    val colors = Posely.colors
    val (baseFill, baseContent) = when (style) {
        StickerButtonStyle.Ink -> colors.ink to colors.background
        StickerButtonStyle.Yellow -> colors.yellow to colors.onSticker
        StickerButtonStyle.Pink -> colors.pink to colors.onSticker
        StickerButtonStyle.Surface -> colors.surface to colors.ink
    }
    // Disabled = solid muted colours, not alpha: an alpha layer clips the offset
    // shadow and lets fill and shadow show through each other.
    fun muted(c: Color) = if (enabled) c else c.copy(alpha = DISABLED_ALPHA).compositeOver(colors.background)
    val fill = muted(baseFill)
    val content = muted(baseContent)
    val outline = muted(colors.outline)
    val shadow = muted(colors.shadow)
    val interaction = remember { MutableInteractionSource() }
    val pressScale by rememberPressScale(interaction)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = height)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .stickerShadow(CircleShape, shadow, 3.dp)
            .clip(CircleShape)
            .background(fill)
            .border(2.5.dp, outline, CircleShape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = content, strokeWidth = 2.5.dp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
                }
                Text(text = text, style = Posely.type.label, color = content)
            }
        }
    }
}

private const val DISABLED_ALPHA = 0.45f

/** Round icon-only sticker button. [contentDescription] is required for screen readers. */
@Composable
fun StickerIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fill: Color = Posely.colors.surface,
    tint: Color = Posely.colors.ink,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressScale by rememberPressScale(interaction)
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(fill)
            .border(2.5.dp, Posely.colors.outline, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = contentDescription,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}
