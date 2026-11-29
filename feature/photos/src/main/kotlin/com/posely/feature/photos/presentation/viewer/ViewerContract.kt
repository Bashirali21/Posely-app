package com.posely.feature.photos.presentation.viewer

import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState

data class ViewerUiState(
    val uri: String = "",
    val showDeleteConfirm: Boolean = false,
    val isDeleting: Boolean = false,
) : UiState

sealed interface ViewerUiAction : UiAction {
    data object OnBackClick : ViewerUiAction
    data object OnShareClick : ViewerUiAction
    data object OnDeleteClick : ViewerUiAction
    data object OnDeleteConfirm : ViewerUiAction
    data object OnDeleteDismiss : ViewerUiAction
}

sealed interface ViewerUiEffect : UiEffect {
    data class SharePhoto(val uri: String) : ViewerUiEffect
    data object Close : ViewerUiEffect
}
