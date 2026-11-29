package com.posely.feature.camera.presentation.preview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.image.PhotoImage
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.camera.presentation.preview.components.PreviewActions

@Composable
fun PreviewScreen(state: PreviewUiState, snackbar: SnackbarHostState, onAction: (PreviewUiAction) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .safeDrawingPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xFF2A2833)),
            ) {
                PhotoImage(
                    source = state.photoPath,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                SavedSticker(visible = state.isSaved, modifier = Modifier.align(Alignment.Center))
            }
            PreviewActions(
                isSaving = state.isSaving,
                enabled = !state.isSaved,
                onRetakeClick = { onAction(PreviewUiAction.OnRetakeClick) },
                onSaveClick = { onAction(PreviewUiAction.OnSaveClick) },
            )
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }
}

/** "Saved to My photos" pops onto the photo for a moment after saving. */
@Composable
private fun SavedSticker(visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = visible, enter = fadeIn() + scaleIn(initialScale = 0.6f), modifier = modifier) {
        StickerTag(text = stringResource(R.string.preview_saved), color = Posely.colors.yellow, rotation = -4f)
    }
}

@Preview
@Composable
private fun PreviewScreenPreview() {
    PoselyTheme {
        PreviewScreen(state = PreviewUiState(photoPath = "", isSaved = true), snackbar = SnackbarHostState(), onAction = {})
    }
}
