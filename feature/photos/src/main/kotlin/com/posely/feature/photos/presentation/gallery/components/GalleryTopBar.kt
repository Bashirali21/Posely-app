package com.posely.feature.photos.presentation.gallery.components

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

@Composable
internal fun GalleryTopBar(onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StickerIconButton(icon = PoselyIcons.Back, contentDescription = stringResource(R.string.action_back), onClick = onBackClick)
        Text(stringResource(R.string.photos_title), style = Posely.type.title, color = Posely.colors.ink)
    }
}
