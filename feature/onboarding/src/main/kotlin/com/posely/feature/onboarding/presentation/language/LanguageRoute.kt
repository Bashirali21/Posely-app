package com.posely.feature.onboarding.presentation.language

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect

/** Koin-free wrapper: receives the ViewModel from the composition root. */
@Composable
fun LanguageRoute(
    viewModel: LanguageViewModel,
    onOpenIntro: () -> Unit,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            LanguageUiEffect.OpenIntro -> onOpenIntro()
            LanguageUiEffect.Close -> onClose()
        }
    }
    LanguageScreen(state = state, onAction = viewModel::onAction)
}
