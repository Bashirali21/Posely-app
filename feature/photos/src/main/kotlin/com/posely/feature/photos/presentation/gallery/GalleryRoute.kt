package com.posely.feature.photos.presentation.gallery

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect
import com.posely.designsystem.error.HandleAppErrors

@Composable
fun GalleryRoute(viewModel: GalleryViewModel, onOpenPhoto: (uri: String) -> Unit, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    HandleAppErrors(viewModel.errors, snackbar)
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            is GalleryUiEffect.OpenPhoto -> onOpenPhoto(effect.uri)
            GalleryUiEffect.Close -> onClose()
        }
    }
    GalleryScreen(state = state, snackbar = snackbar, onAction = viewModel::onAction)
}
