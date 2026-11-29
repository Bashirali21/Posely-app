package com.posely.feature.templates.presentation.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect

/** The Templates tab. */
@Composable
fun TemplatesRoute(viewModel: TemplatesViewModel, onOpenTemplate: (templateId: String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            is TemplatesUiEffect.OpenTemplate -> onOpenTemplate(effect.templateId)
        }
    }
    TemplatesScreen(state = state, onAction = viewModel::onAction)
}
