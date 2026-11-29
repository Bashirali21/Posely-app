package com.posely.feature.poses.presentation.unlock

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect
import com.posely.designsystem.error.HandleAppErrors

/** Dialog destination content; the dialog window itself comes from the scene strategy. */
@Composable
fun UnlockRoute(
    viewModel: UnlockViewModel,
    onOpenPaywall: () -> Unit,
    onUnlocked: (poseId: String, variantKey: String) -> Unit,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    HandleAppErrors(viewModel.errors, snackbar)
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            UnlockUiEffect.OpenPaywall -> onOpenPaywall()
            is UnlockUiEffect.Unlocked -> onUnlocked(effect.poseId, effect.variantKey)
            UnlockUiEffect.Close -> onClose()
        }
    }
    UnlockSheet(state = state, snackbar = snackbar, onAction = viewModel::onAction)
}
