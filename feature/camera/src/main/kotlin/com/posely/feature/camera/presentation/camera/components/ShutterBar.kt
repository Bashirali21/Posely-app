package com.posely.feature.camera.presentation.camera.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely

/** Mirror toggle, big yellow shutter, camera switch. */
@Composable
internal fun ShutterBar(
    enabled: Boolean,
    canSwitch: Boolean,
    onMirrorClick: () -> Unit,
    onShutterClick: () -> Unit,
    onSwitchClick: () -> Unit,
) {
    val colors = Posely.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StickerIconButton(
            icon = PoselyIcons.Mirror,
            contentDescription = stringResource(R.string.camera_mirror_guide),
            onClick = onMirrorClick,
            fill = colors.pink,
            tint = colors.onSticker,
            size = 52.dp,
        )
        val label = stringResource(R.string.camera_take_photo)
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .border(4.dp, Color.White, CircleShape)
                .clickable(enabled = enabled, onClickLabel = label, role = Role.Button, onClick = onShutterClick)
                .padding(8.dp)
                .clip(CircleShape)
                .background(if (enabled) colors.yellow else colors.yellow.copy(alpha = 0.5f))
                .border(3.dp, colors.onSticker, CircleShape),
            contentAlignment = Alignment.Center,
        ) {}
        if (canSwitch) {
            StickerIconButton(
                icon = PoselyIcons.Flip,
                contentDescription = stringResource(R.string.camera_switch),
                onClick = onSwitchClick,
                fill = colors.mint,
                tint = colors.onSticker,
                size = 52.dp,
            )
        } else {
            // Keeps the shutter centred on single-camera phones.
            Box(Modifier.size(52.dp))
        }
    }
}
