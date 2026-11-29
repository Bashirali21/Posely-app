package com.posely.feature.home.presentation.home

import com.posely.core.error.AppError
import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.feature.home.presentation.home.model.CategoryUiModel
import com.posely.feature.home.presentation.home.model.FeedFilter
import com.posely.feature.home.presentation.home.model.FeedPoseUiModel

data class HomeUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val categories: List<CategoryUiModel> = emptyList(),
    val filter: FeedFilter = FeedFilter.ForYou,
    val feed: List<FeedPoseUiModel> = emptyList(),
    /** The "put yourself in any scene" card in the feed. Hidden only in the face-free filter. */
    val showTemplatePromo: Boolean = false,
    val isPremium: Boolean = false,
    val isOnline: Boolean = true,
) : UiState

sealed interface HomeUiAction : UiAction {
    data class OnPoseClick(val poseId: String, val variantKey: String) : HomeUiAction
    data class OnCategoryClick(val categoryId: String) : HomeUiAction
    data class OnFilterClick(val filter: FeedFilter) : HomeUiAction
    data object OnTemplatePromoClick : HomeUiAction
    data object OnSavedClick : HomeUiAction
    data object OnProClick : HomeUiAction
    data object OnSettingsClick : HomeUiAction
    data object OnMyPhotosClick : HomeUiAction
    data object OnRetryClick : HomeUiAction
}

sealed interface HomeUiEffect : UiEffect {
    data class OpenCamera(val poseId: String, val variantKey: String) : HomeUiEffect
    data class ShowUnlock(val poseId: String, val variantKey: String) : HomeUiEffect
    data class OpenCategory(val categoryId: String) : HomeUiEffect
    data object OpenTemplates : HomeUiEffect
    data object OpenSaved : HomeUiEffect
    data object OpenPaywall : HomeUiEffect
    data object OpenSettings : HomeUiEffect
    data object OpenMyPhotos : HomeUiEffect
}
