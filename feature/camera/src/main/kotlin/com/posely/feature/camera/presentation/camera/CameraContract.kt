package com.posely.feature.camera.presentation.camera

import com.posely.core.error.AppError
import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.feature.camera.presentation.camera.model.GuideUiModel

data class CameraUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val poseName: String = "",
    val guide: GuideUiModel? = null,
    /** True when the pose exists but its outline has not been generated yet. */
    val guideMissing: Boolean = false,
    val examplePhotoPath: String? = null,
    val steps: List<String> = emptyList(),
    /** Private file the next shutter press writes into; renewed after every capture. */
    val nextCapturePath: String? = null,
) : UiState

sealed interface CameraUiAction : UiAction {
    data object OnBackClick : CameraUiAction
    data class OnPhotoCaptured(val path: String) : CameraUiAction
    data object OnPhotoFailed : CameraUiAction
    data object OnRetryClick : CameraUiAction
}

sealed interface CameraUiEffect : UiEffect {
    data object Close : CameraUiEffect
    data class OpenPreview(val path: String) : CameraUiEffect
}
