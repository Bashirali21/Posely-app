package com.posely.feature.poses.presentation.list.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.stickerColorOf

/** Back button in the pack colour plus the big category title. */
@Composable
internal fun PoseListHeader(title: String, colorHex: String, onBackClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StickerIconButton(
                icon = PoselyIcons.Back,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBackClick,
                fill = stickerColorOf(colorHex, Posely.colors.yellow),
                tint = Posely.colors.onSticker,
            )
        }
        Text(
            text = title,
            style = Posely.type.display,
            color = Posely.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
    }
}
