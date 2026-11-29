package com.posely.feature.poses.presentation.unlock

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.monetization.domain.model.RewardOutcome
import com.posely.data.monetization.domain.repository.EntitlementRepository
import com.posely.data.monetization.domain.repository.NetworkStatusRepository
import com.posely.data.monetization.domain.repository.RewardedAdRepository
import com.posely.data.poses.domain.repository.PoseRepository
import com.posely.feature.poses.presentation.unlock.model.UnlockNotice
import com.posely.feature.poses.presentation.unlock.model.UnlockParams
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class UnlockViewModel(
    @InjectedParam private val params: UnlockParams,
    private val poses: PoseRepository,
    private val entitlements: EntitlementRepository,
    private val ads: RewardedAdRepository,
    private val network: NetworkStatusRepository,
    private val analytics: Analytics,
) : BaseViewModel<UnlockUiAction, UnlockUiState, UnlockUiEffect>(UnlockUiState()) {

    private var unlockedSent = false

    init {
        launchGuarded(onError = ::emitError) {
            val pose = poses.getPose(params.poseId)
            updateState { copy(poseName = pose?.name.orEmpty()) }
            // Also closes the dialog by itself when the user returns from the paywall as Pro.
            entitlements.getAccessStream().collect { access ->
                updateState { copy(unlockHours = access.config.rewardUnlockHours, adsEnabled = access.config.adsEnabled) }
                if (access.isPremium) finishUnlocked()
            }
        }
        launchGuarded(onError = ::emitError) {
            network.getIsOnlineStream().collect { online -> updateState { copy(isOnline = online) } }
        }
    }

    init {
        analytics.log(AnalyticsEvents.UNLOCK_VIEW)
    }

    override fun onAction(action: UnlockUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        when (action) {
            UnlockUiAction.OnGoProClick -> sendEffect(UnlockUiEffect.OpenPaywall)
            UnlockUiAction.OnWatchAdClick -> watchAd()
            UnlockUiAction.OnCloseClick -> sendEffect(UnlockUiEffect.Close)
        }
    }

    private fun watchAd() {
        if (currentState.isWatchingAd || !currentState.isOnline) return
        launchGuarded(
            onError = ::emitError,
            onStart = { updateState { copy(isWatchingAd = true, notice = null) } },
            onComplete = { updateState { copy(isWatchingAd = false) } },
        ) {
            when (ads.showRewardedAd()) {
                RewardOutcome.Earned -> {
                    entitlements.grantRewardUnlock(params.poseId)
                    finishUnlocked()
                }
                RewardOutcome.DismissedEarly -> updateState { copy(notice = UnlockNotice.NoReward) }
                RewardOutcome.Unavailable -> updateState { copy(notice = UnlockNotice.AdUnavailable) }
            }
        }
    }

    private fun finishUnlocked() {
        if (unlockedSent) return
        unlockedSent = true
        sendEffect(UnlockUiEffect.Unlocked(params.poseId, params.variantKey))
    }
}

/** The analytics event for an action; null when it isn't tracked. */
private fun UnlockUiAction.analyticsEvent(): String? = when (this) {
    UnlockUiAction.OnGoProClick -> AnalyticsEvents.UNLOCK_GO_PRO_CLICK
    UnlockUiAction.OnWatchAdClick -> AnalyticsEvents.UNLOCK_WATCH_AD_CLICK
    UnlockUiAction.OnCloseClick -> null
}
