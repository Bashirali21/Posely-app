package com.posely.feature.settings.presentation.settings

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.settings.domain.model.GenderPreference
import com.posely.data.settings.domain.repository.SettingsRepository
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class SettingsViewModel(
    private val settings: SettingsRepository,
    private val analytics: Analytics,
) : BaseViewModel<SettingsUiAction, SettingsUiState, SettingsUiEffect>(
    SettingsUiState(languageName = settings.getCurrentLanguage()?.nativeName),
) {

    init {
        launchGuarded(onError = ::emitError) {
            settings.getSettingsStream().collect { s -> updateState { copy(genderPreference = s.genderPreference) } }
        }
    }

    init {
        analytics.log(AnalyticsEvents.SETTINGS_VIEW)
    }

    override fun onAction(action: SettingsUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        when (action) {
            SettingsUiAction.OnBackClick -> sendEffect(SettingsUiEffect.Close)
            SettingsUiAction.OnLanguageClick -> sendEffect(SettingsUiEffect.OpenLanguage)
            is SettingsUiAction.OnGenderClick -> setGender(action.preference)
            SettingsUiAction.OnMyPhotosClick -> sendEffect(SettingsUiEffect.OpenMyPhotos)
            SettingsUiAction.OnRateClick -> updateState { copy(showRateDialog = true, rating = 0) }
            is SettingsUiAction.OnRateStarClick -> updateState { copy(rating = action.stars.coerceIn(1, MAX_STARS)) }
            SettingsUiAction.OnRateSubmit -> submitRating()
            SettingsUiAction.OnRateDismiss -> updateState { copy(showRateDialog = false) }
            SettingsUiAction.OnShareClick -> sendEffect(SettingsUiEffect.ShareApp)
            SettingsUiAction.OnPrivacyClick -> sendEffect(SettingsUiEffect.OpenPrivacyPolicy)
            SettingsUiAction.OnContactClick -> sendEffect(SettingsUiEffect.SendFeedback)
        }
    }

    private fun setGender(preference: GenderPreference) {
        if (preference == currentState.genderPreference) return
        launchGuarded(onError = ::emitError) { settings.setGenderPreference(preference) }
    }

    /** Happy users go to the Play Store; unhappy ones reach us privately first. */
    private fun submitRating() {
        val stars = currentState.rating
        if (stars == 0) return
        updateState { copy(showRateDialog = false) }
        sendEffect(if (stars >= HAPPY_STARS) SettingsUiEffect.OpenStoreListing else SettingsUiEffect.SendFeedback)
    }

    private companion object {
        const val MAX_STARS = 5
        const val HAPPY_STARS = 4
    }
}

/** The analytics event for an action; null when it isn't tracked. */
private fun SettingsUiAction.analyticsEvent(): String? = when (this) {
    SettingsUiAction.OnLanguageClick -> AnalyticsEvents.SETTINGS_LANGUAGE_CLICK
    is SettingsUiAction.OnGenderClick -> AnalyticsEvents.settingsGenderClick(preference.name)
    SettingsUiAction.OnMyPhotosClick -> AnalyticsEvents.SETTINGS_MY_PHOTOS_CLICK
    SettingsUiAction.OnRateClick -> AnalyticsEvents.SETTINGS_RATE_CLICK
    is SettingsUiAction.OnRateStarClick -> AnalyticsEvents.rateStarClick(stars)
    SettingsUiAction.OnRateSubmit -> AnalyticsEvents.RATE_SUBMIT_CLICK
    SettingsUiAction.OnRateDismiss -> AnalyticsEvents.RATE_NOT_NOW_CLICK
    SettingsUiAction.OnShareClick -> AnalyticsEvents.SETTINGS_SHARE_CLICK
    SettingsUiAction.OnPrivacyClick -> AnalyticsEvents.SETTINGS_PRIVACY_CLICK
    SettingsUiAction.OnContactClick -> AnalyticsEvents.SETTINGS_CONTACT_CLICK
    SettingsUiAction.OnBackClick -> null
}
