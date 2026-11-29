package com.posely.feature.photos.presentation.gallery

import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState

data class GalleryUiState(
    val isLoading: Boolean = true,
    /** Gallery addresses of the saved photos, newest first. */
    val photos: List<String> = emptyList(),
) : UiState

sealed interface GalleryUiAction : UiAction {
    data class OnPhotoClick(val uri: String) : GalleryUiAction
    data object OnBackClick : GalleryUiAction
}

sealed interface GalleryUiEffect : UiEffect {
    data class OpenPhoto(val uri: String) : GalleryUiEffect
    data object Close : GalleryUiEffect
}
