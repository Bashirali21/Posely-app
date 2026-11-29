package com.posely.feature.photos.presentation.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerButtonStyle
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.image.PhotoImage
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.photos.presentation.viewer.components.DeletePhotoDialog

@Composable
fun ViewerScreen(state: ViewerUiState, snackbar: SnackbarHostState, onAction: (ViewerUiAction) -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF121212)).safeDrawingPadding()) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StickerIconButton(
                icon = PoselyIcons.Back,
                contentDescription = stringResource(R.string.action_back),
                onClick = { onAction(ViewerUiAction.OnBackClick) },
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xFF2A2833)),
            ) {
                PhotoImage(
                    source = state.uri,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                StickerButton(
                    text = stringResource(R.string.photos_delete),
                    onClick = { onAction(ViewerUiAction.OnDeleteClick) },
                    style = StickerButtonStyle.Surface,
                    leadingIcon = PoselyIcons.Trash,
                    modifier = Modifier.weight(1f),
                )
                StickerButton(
                    text = stringResource(R.string.photos_share),
                    onClick = { onAction(ViewerUiAction.OnShareClick) },
                    style = StickerButtonStyle.Yellow,
                    leadingIcon = PoselyIcons.Share,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (state.showDeleteConfirm) {
            DeletePhotoDialog(
                isDeleting = state.isDeleting,
                onConfirm = { onAction(ViewerUiAction.OnDeleteConfirm) },
                onDismiss = { onAction(ViewerUiAction.OnDeleteDismiss) },
            )
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }
}

@Preview
@Composable
private fun ViewerScreenPreview() {
    PoselyTheme {
        ViewerScreen(state = ViewerUiState(uri = ""), snackbar = SnackbarHostState(), onAction = {})
    }
}
