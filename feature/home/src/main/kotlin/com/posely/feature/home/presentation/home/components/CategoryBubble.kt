package com.posely.feature.home.presentation.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.posely.designsystem.image.PoseImage
import com.posely.designsystem.motion.rememberPressScale
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.stickerColorOf
import com.posely.feature.home.presentation.home.model.CategoryUiModel

/** Story-style category bubble: the cover photo inside a ring in the category colour. */
@Composable
internal fun CategoryBubble(category: CategoryUiModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Posely.colors
    val ring = stickerColorOf(category.colorHex, colors.yellow)
    val interaction = remember { MutableInteractionSource() }
    val pressScale by rememberPressScale(interaction)
    Column(
        modifier = modifier
            .width(82.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = category.name,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(ring)
                .border(2.5.dp, colors.outline, CircleShape)
                .padding(5.dp)
                .clip(CircleShape)
                .background(ring),
        ) {
            // No photo yet: the ring colour fills the bubble.
            PoseImage(path = category.coverImagePath, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        Text(
            text = category.name,
            style = Posely.type.caption,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
