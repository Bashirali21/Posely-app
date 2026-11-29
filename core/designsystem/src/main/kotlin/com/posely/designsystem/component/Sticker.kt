package com.posely.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.posely.designsystem.motion.rememberPressScale
import com.posely.designsystem.theme.Posely

/** Hard offset shadow behind [shape], the signature Sticker Pop depth cue. */
fun Modifier.stickerShadow(shape: Shape, color: Color, offset: Dp = 4.dp): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    translate(left = offset.toPx(), top = offset.toPx()) {
        drawOutline(outline = outline, color = color)
    }
}

/**
 * The base sticker: solid fill, ink border, hard shadow and an optional tilt.
 * Clickable when [onClick] is set; give it [onClickLabel] for screen readers.
 */
@Composable
fun StickerCard(
    modifier: Modifier = Modifier,
    color: Color = Posely.colors.surface,
    rotation: Float = 0f,
    cornerRadius: Dp = 22.dp,
    shadowOffset: Dp = 4.dp,
    borderWidth: Dp = 2.5.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val pressScale by rememberPressScale(interaction)
    val clickModifier = if (onClick != null) {
        // The squish is the press feedback, so no ripple on stickers.
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClickLabel = onClickLabel,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                rotationZ = rotation
                scaleX = pressScale
                scaleY = pressScale
            }
            .stickerShadow(shape, Posely.colors.shadow, shadowOffset)
            .clip(shape)
            .background(color)
            .border(borderWidth, Posely.colors.outline, shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content,
    )
}
