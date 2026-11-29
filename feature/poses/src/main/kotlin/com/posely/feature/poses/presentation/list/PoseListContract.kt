package com.posely.feature.poses.presentation.list

import com.posely.core.error.AppError
import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.feature.poses.presentation.list.model.PoseCardUiModel
import com.posely.feature.poses.presentation.list.model.PoseFilter

data class PoseListUiState(
    val isSavedList: Boolean = false,
    val title: String = "",
    val colorHex: String = "#FFD23F",
    val filter: PoseFilter = PoseFilter.All,
    val availableFilters: List<PoseFilter> = listOf(PoseFilter.All),
    val cards: List<PoseCardUiModel> = emptyList(),
    val isLoading: Boolean = true,
    val error: AppError? = null,
) : UiState

sealed interface PoseListUiAction : UiAction {
    data class OnFilterClick(val filter: PoseFilter) : PoseListUiAction
    data class OnPoseClick(val poseId: String) : PoseListUiAction
    data class OnSaveClick(val poseId: String) : PoseListUiAction
    data object OnBackClick : PoseListUiAction
    data object OnRetryClick : PoseListUiAction
}

sealed interface PoseListUiEffect : UiEffect {
    data class OpenCamera(val poseId: String, val variantKey: String) : PoseListUiEffect
    data class ShowUnlock(val poseId: String, val variantKey: String) : PoseListUiEffect
    data object Close : PoseListUiEffect
}
