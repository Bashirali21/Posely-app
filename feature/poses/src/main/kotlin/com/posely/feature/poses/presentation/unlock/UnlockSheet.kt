package com.posely.feature.poses.presentation.unlock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerButtonStyle
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.motion.rememberStickerEntrance
import com.posely.designsystem.motion.stickerEntrance
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.poses.presentation.unlock.model.UnlockNotice

/** "Go Pro or watch an ad" sticker dialog. */
@Composable
fun UnlockSheet(state: UnlockUiState, snackbar: SnackbarHostState, onAction: (UnlockUiAction) -> Unit) {
    val colors = Posely.colors
    val entrance = rememberStickerEntrance(0)
    Box(contentAlignment = Alignment.Center) {
        StickerCard(
            modifier = Modifier.widthIn(max = 380.dp).padding(16.dp).stickerEntrance { entrance.value },
            color = colors.surface,
            rotation = -1f,
            shadowOffset = 6.dp,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StickerTag(text = stringResource(R.string.pose_pro))
                    StickerIconButton(
                        icon = PoselyIcons.Close,
                        contentDescription = stringResource(R.string.action_close),
                        onClick = { onAction(UnlockUiAction.OnCloseClick) },
                        size = 44.dp,
                    )
                }
                Text(stringResource(R.string.unlock_title), style = Posely.type.title, color = colors.ink)
                if (state.poseName.isNotEmpty()) {
                    Text(state.poseName, style = Posely.type.headline, color = colors.inkMuted)
                }
                Text(
                    pluralStringResource(R.plurals.unlock_body, state.unlockHours, state.unlockHours),
                    style = Posely.type.body,
                    color = colors.ink,
                )
                StickerButton(
                    text = stringResource(R.string.unlock_go_pro),
                    onClick = { onAction(UnlockUiAction.OnGoProClick) },
                    style = StickerButtonStyle.Yellow,
                    leadingIcon = PoselyIcons.Crown,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.adsEnabled) {
                    StickerButton(
                        text = stringResource(R.string.unlock_watch_ad),
                        onClick = { onAction(UnlockUiAction.OnWatchAdClick) },
                        style = StickerButtonStyle.Surface,
                        leadingIcon = PoselyIcons.Play,
                        loading = state.isWatchingAd,
                        enabled = state.isOnline,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!state.isOnline) {
                        Text(stringResource(R.string.unlock_offline), style = Posely.type.caption, color = colors.inkMuted)
                    }
                }
                state.notice?.let { notice ->
                    Text(
                        text = stringResource(
                            when (notice) {
                                UnlockNotice.AdUnavailable -> R.string.unlock_ad_unavailable
                                UnlockNotice.NoReward -> R.string.unlock_ad_no_reward
                            },
                        ),
                        style = Posely.type.caption,
                        color = colors.inkMuted,
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Preview
@Composable
private fun UnlockSheetPreview() {
    PoselyTheme {
        UnlockSheet(state = UnlockUiState(poseName = "Hip Pop"), snackbar = remember { SnackbarHostState() }, onAction = {})
    }
}
