package com.posely.feature.photos.presentation.gallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely

/** Shown before the first save: an invitation, not an apology. */
@Composable
internal fun EmptyPhotos(modifier: Modifier = Modifier) {
    val colors = Posely.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(PoselyIcons.Gallery, contentDescription = null, tint = colors.ink, modifier = Modifier.size(48.dp))
        Text(stringResource(R.string.photos_empty_title), style = Posely.type.headline, color = colors.ink)
        Text(
            stringResource(R.string.photos_empty_body),
            style = Posely.type.body,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
        )
    }
}
