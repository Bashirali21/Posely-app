package com.posely.feature.photos.presentation.gallery.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.image.PhotoImage
import com.posely.designsystem.theme.Posely

/** One saved photo in the grid: a small sticker that opens the full view. */
@Composable
internal fun PhotoTile(uri: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    StickerCard(
        modifier = modifier.fillMaxWidth(),
        color = Posely.colors.surface,
        cornerRadius = 16.dp,
        shadowOffset = 3.dp,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
        onClickLabel = stringResource(R.string.photos_open),
    ) {
        PhotoImage(
            source = uri,
            contentDescription = null,
            maxSidePx = 480,
            modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f).fillMaxSize(),
        )
    }
}
