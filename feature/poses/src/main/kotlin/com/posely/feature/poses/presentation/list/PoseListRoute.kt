package com.posely.feature.poses.presentation.list

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect
import com.posely.designsystem.error.HandleAppErrors

@Composable
fun PoseListRoute(
    viewModel: PoseListViewModel,
    onOpenCamera: (poseId: String, variantKey: String) -> Unit,
    onShowUnlock: (poseId: String, variantKey: String) -> Unit,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    HandleAppErrors(viewModel.errors, snackbar)
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            is PoseListUiEffect.OpenCamera -> onOpenCamera(effect.poseId, effect.variantKey)
            is PoseListUiEffect.ShowUnlock -> onShowUnlock(effect.poseId, effect.variantKey)
            PoseListUiEffect.Close -> onClose()
        }
    }
    PoseListScreen(state = state, snackbar = snackbar, onAction = viewModel::onAction)
}
