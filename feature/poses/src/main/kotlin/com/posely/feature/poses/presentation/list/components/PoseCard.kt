package com.posely.feature.poses.presentation.list.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.PoseThumb
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.motion.StickerMotion
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.stickerColorOf
import com.posely.feature.poses.presentation.list.model.PoseCardUiModel

/** Grid card: photo with its guide line, name, save heart and a Pro tag when locked. */
@Composable
internal fun PoseCard(
    card: PoseCardUiModel,
    rotation: Float,
    onClick: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Posely.colors
    val fill = stickerColorOf(card.colorHex, colors.yellow)
    val haptics = LocalHapticFeedback.current
    // Heart pops when a pose gets saved; no animation on first show or on unsave.
    val heartScale = remember { Animatable(1f) }
    var lastSaved by remember { mutableStateOf(card.isSaved) }
    LaunchedEffect(card.isSaved) {
        if (card.isSaved && !lastSaved) {
            heartScale.snapTo(0.5f)
            heartScale.animateTo(1f, StickerMotion.bouncy)
        }
        lastSaved = card.isSaved
    }
    StickerCard(
        modifier = modifier.fillMaxWidth(),
        color = fill,
        rotation = rotation,
        contentPadding = PaddingValues(8.dp),
        onClick = onClick,
        onClickLabel = stringResource(R.string.pose_open, card.name),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box {
                PoseThumb(
                    imagePath = card.imagePath,
                    outline = card.outline,
                    outlineAspect = card.outlineAspect,
                    fill = colors.surface,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().aspectRatio(card.outlineAspect.coerceIn(0.5f, 1f)),
                )
                if (card.isLocked) {
                    StickerTag(
                        text = stringResource(R.string.pose_pro),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(card.name, style = Posely.type.label, color = colors.onSticker, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(if (card.isSaved) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                        onSaveClick()
                    },
                ) {
                    Icon(
                        imageVector = if (card.isSaved) PoselyIcons.HeartFilled else PoselyIcons.Heart,
                        contentDescription = stringResource(if (card.isSaved) R.string.pose_unsave else R.string.pose_save),
                        tint = colors.onSticker,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = heartScale.value
                                scaleY = heartScale.value
                            },
                    )
                }
            }
        }
    }
}
