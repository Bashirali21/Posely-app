package com.posely.feature.home.presentation.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely

/** Wordmark plus settings, my photos, saved poses and Pro (Pro hides once subscribed). */
@Composable
internal fun HomeTopBar(
    isPremium: Boolean,
    onSettingsClick: () -> Unit,
    onMyPhotosClick: () -> Unit,
    onSavedClick: () -> Unit,
    onProClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.app_name), style = Posely.type.title, color = Posely.colors.ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StickerIconButton(
                icon = PoselyIcons.Settings,
                contentDescription = stringResource(R.string.home_settings),
                onClick = onSettingsClick,
                size = 44.dp,
            )
            StickerIconButton(
                icon = PoselyIcons.Gallery,
                contentDescription = stringResource(R.string.home_my_photos),
                onClick = onMyPhotosClick,
                fill = Posely.colors.mint,
                tint = Posely.colors.onSticker,
                size = 44.dp,
            )
            StickerIconButton(
                icon = PoselyIcons.Heart,
                contentDescription = stringResource(R.string.home_saved),
                onClick = onSavedClick,
                fill = Posely.colors.pink,
                tint = Posely.colors.onSticker,
                size = 44.dp,
            )
            if (!isPremium) {
                StickerIconButton(
                    icon = PoselyIcons.Crown,
                    contentDescription = stringResource(R.string.home_pro),
                    onClick = onProClick,
                    fill = Posely.colors.yellow,
                    tint = Posely.colors.onSticker,
                    size = 44.dp,
                )
            }
        }
    }
}
