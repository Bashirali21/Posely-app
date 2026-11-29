package com.posely.feature.settings.presentation.settings

import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.data.settings.domain.model.GenderPreference

data class SettingsUiState(
    /** Native name of the chosen language; null while the app follows the phone's language. */
    val languageName: String? = null,
    val genderPreference: GenderPreference = GenderPreference.Everyone,
    val showRateDialog: Boolean = false,
    /** Stars picked in the rate dialog, 0 until the user taps one. */
    val rating: Int = 0,
) : UiState

sealed interface SettingsUiAction : UiAction {
    data object OnBackClick : SettingsUiAction
    data object OnLanguageClick : SettingsUiAction
    data class OnGenderClick(val preference: GenderPreference) : SettingsUiAction
    data object OnMyPhotosClick : SettingsUiAction
    data object OnRateClick : SettingsUiAction
    data class OnRateStarClick(val stars: Int) : SettingsUiAction
    data object OnRateSubmit : SettingsUiAction
    data object OnRateDismiss : SettingsUiAction
    data object OnShareClick : SettingsUiAction
    data object OnPrivacyClick : SettingsUiAction
    data object OnContactClick : SettingsUiAction
}

sealed interface SettingsUiEffect : UiEffect {
    data object Close : SettingsUiEffect
    data object OpenLanguage : SettingsUiEffect
    data object OpenMyPhotos : SettingsUiEffect
    /** The app's Play Store page, for a public review. */
    data object OpenStoreListing : SettingsUiEffect
    /** An email to support; also where low ratings go, as private feedback. */
    data object SendFeedback : SettingsUiEffect
    data object ShareApp : SettingsUiEffect
    data object OpenPrivacyPolicy : SettingsUiEffect
}
