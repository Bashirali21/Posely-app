package com.posely.feature.photos.presentation.viewer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerButtonStyle
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.theme.Posely

/** "Delete this photo?" on a sticker card: deleting also removes it from the phone's gallery. */
@Composable
internal fun DeletePhotoDialog(isDeleting: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = Posely.colors
    Dialog(onDismissRequest = onDismiss) {
        StickerCard(color = colors.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.photos_delete_title), style = Posely.type.headline, color = colors.ink)
                Text(stringResource(R.string.photos_delete_body), style = Posely.type.body, color = colors.inkMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StickerButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = onDismiss,
                        style = StickerButtonStyle.Surface,
                        modifier = Modifier.weight(1f),
                    )
                    StickerButton(
                        text = stringResource(R.string.photos_delete),
                        onClick = onConfirm,
                        style = StickerButtonStyle.Pink,
                        loading = isDeleting,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
