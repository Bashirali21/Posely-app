package com.posely.feature.paywall.presentation.paywall

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect
import com.posely.designsystem.R
import com.posely.designsystem.error.HandleAppErrors

@Composable
fun PaywallRoute(viewModel: PaywallViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val nothing = stringResource(R.string.error_not_found)
    val pending = stringResource(R.string.paywall_pending)
    HandleAppErrors(viewModel.errors, snackbar)
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            // The home screen reflects Pro right away, so the paywall simply closes.
            PaywallUiEffect.Purchased -> onClose()
            PaywallUiEffect.NothingToRestore -> snackbar.showSnackbar(nothing)
            PaywallUiEffect.PaymentPending -> snackbar.showSnackbar(pending)
            PaywallUiEffect.Close -> onClose()
        }
    }
    PaywallScreen(state = state, snackbar = snackbar, onAction = viewModel::onAction)
}
