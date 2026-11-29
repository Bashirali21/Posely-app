package com.posely.feature.home.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect

/** Home wrapper. Every outgoing move is a semantic callback the composition root maps. */
@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenCamera: (poseId: String, variantKey: String) -> Unit,
    onShowUnlock: (poseId: String, variantKey: String) -> Unit,
    onOpenCategory: (categoryId: String) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenPaywall: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMyPhotos: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            is HomeUiEffect.OpenCamera -> onOpenCamera(effect.poseId, effect.variantKey)
            is HomeUiEffect.ShowUnlock -> onShowUnlock(effect.poseId, effect.variantKey)
            is HomeUiEffect.OpenCategory -> onOpenCategory(effect.categoryId)
            HomeUiEffect.OpenTemplates -> onOpenTemplates()
            HomeUiEffect.OpenSaved -> onOpenSaved()
            HomeUiEffect.OpenPaywall -> onOpenPaywall()
            HomeUiEffect.OpenSettings -> onOpenSettings()
            HomeUiEffect.OpenMyPhotos -> onOpenMyPhotos()
        }
    }
    HomeScreen(state = state, onAction = viewModel::onAction)
}
