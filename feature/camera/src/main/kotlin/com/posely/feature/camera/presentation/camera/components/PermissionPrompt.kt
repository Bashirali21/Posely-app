package com.posely.feature.camera.presentation.camera.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerButtonStyle
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely

/**
 * Shown in the preview area until camera access is granted. After a
 * "don't ask again" denial Android stops showing the dialog, so the button
 * opens the app's system settings instead.
 */
@Composable
internal fun PermissionPrompt(
    permanentlyDenied: Boolean,
    onAllowClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(PoselyIcons.Camera, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
        Text(stringResource(R.string.camera_permission_title), style = Posely.type.title, color = Color.White)
        Text(
            stringResource(if (permanentlyDenied) R.string.camera_permission_denied_body else R.string.camera_permission_body),
            style = Posely.type.body,
            color = Color.White.copy(alpha = 0.85f),
        )
        StickerButton(
            text = stringResource(if (permanentlyDenied) R.string.camera_permission_settings else R.string.camera_permission_allow),
            onClick = if (permanentlyDenied) onOpenSettingsClick else onAllowClick,
            style = StickerButtonStyle.Yellow,
        )
    }
}
