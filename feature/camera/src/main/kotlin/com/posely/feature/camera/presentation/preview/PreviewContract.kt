package com.posely.feature.camera.presentation.preview

import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState

data class PreviewUiState(
    val photoPath: String = "",
    val isSaving: Boolean = false,
    /** True for a moment after saving, while the "saved" sticker shows. */
    val isSaved: Boolean = false,
) : UiState

sealed interface PreviewUiAction : UiAction {
    data object OnSaveClick : PreviewUiAction
    data object OnRetakeClick : PreviewUiAction
}

sealed interface PreviewUiEffect : UiEffect {
    /** Back to the live camera, for the next shot. */
    data object Close : PreviewUiEffect

    /** Google Play's in-app review sheet; Play may skip it if the user was asked recently. */
    data object RequestReview : PreviewUiEffect
}
