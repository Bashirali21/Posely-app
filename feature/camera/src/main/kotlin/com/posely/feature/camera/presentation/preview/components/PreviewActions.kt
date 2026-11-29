package com.posely.feature.camera.presentation.preview.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerButtonStyle
import com.posely.designsystem.icon.PoselyIcons

/** Retake (secondary) and Save (the screen's one primary action) side by side. */
@Composable
internal fun PreviewActions(
    isSaving: Boolean,
    enabled: Boolean,
    onRetakeClick: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        StickerButton(
            text = stringResource(R.string.preview_retake),
            onClick = onRetakeClick,
            style = StickerButtonStyle.Surface,
            leadingIcon = PoselyIcons.Flip,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
        StickerButton(
            text = stringResource(R.string.preview_save),
            onClick = onSaveClick,
            style = StickerButtonStyle.Yellow,
            leadingIcon = PoselyIcons.Check,
            enabled = enabled,
            loading = isSaving,
            modifier = Modifier.weight(1f),
        )
    }
}
