package com.posely.feature.home.presentation.home.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.image.PoseImage
import com.posely.designsystem.theme.Posely
import com.posely.feature.home.presentation.home.model.FeedPoseUiModel

/** A feed photo: the pose photo filling a sticker card, its name on a tag, and a Pro tag when locked. */
@Composable
internal fun FeedPoseCard(pose: FeedPoseUiModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Posely.colors
    StickerCard(
        modifier = modifier.fillMaxWidth(),
        color = colors.surface,
        cornerRadius = 20.dp,
        shadowOffset = 4.dp,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
        onClickLabel = stringResource(R.string.pose_open, pose.name),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f / pose.heightRatio)) {
            PoseImage(path = pose.imagePath, contentDescription = null, modifier = Modifier.fillMaxSize())
            StickerTag(
                text = pose.name,
                singleLine = true,
                color = colors.surface,
                rotation = 0f,
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
            )
            if (pose.isLocked) {
                StickerTag(
                    text = stringResource(R.string.pose_pro),
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                )
            }
        }
    }
}
