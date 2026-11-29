package com.posely.feature.camera.presentation.camera

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect
import com.posely.designsystem.error.HandleAppErrors

@Composable
fun CameraRoute(viewModel: CameraViewModel, onOpenPreview: (path: String) -> Unit, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    HandleAppErrors(viewModel.errors, snackbar)
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            CameraUiEffect.Close -> onClose()
            is CameraUiEffect.OpenPreview -> onOpenPreview(effect.path)
        }
    }
    CameraScreen(state = state, snackbar = snackbar, onAction = viewModel::onAction)
}
