package com.posely.data.monetization.data

import android.app.Activity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.posely.core.error.NetworkException
import com.posely.data.monetization.domain.model.RewardOutcome
import com.posely.data.monetization.domain.port.CurrentActivityProvider
import com.posely.data.monetization.domain.repository.RewardedAdRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.coroutines.resume

@Single(binds = [RewardedAdRepository::class])
internal class AdMobRewardedAdRepository(
    private val remoteConfig: RemoteConfigSource,
    private val activityProvider: CurrentActivityProvider,
    private val consent: AdsConsentGate,
) : RewardedAdRepository {

    override suspend fun showRewardedAd(): RewardOutcome = withContext(Dispatchers.Main) {
        val config = remoteConfig.config.value
        if (!config.adsEnabled || !consent.canRequestAds()) return@withContext RewardOutcome.Unavailable
        val activity = activityProvider.currentActivity() ?: throw NetworkException.Unknown()
        // No fill or no connection reads as "no ad right now", not as an error.
        val ad = load(activity, config.rewardedAdUnitId) ?: return@withContext RewardOutcome.Unavailable
        show(activity, ad)
    }

    private suspend fun load(activity: Activity, unitId: String): RewardedAd? = suspendCancellableCoroutine { cont ->
        RewardedAd.load(
            activity,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    if (cont.isActive) cont.resume(ad)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (cont.isActive) cont.resume(null)
                }
            },
        )
    }

    private suspend fun show(activity: Activity, ad: RewardedAd): RewardOutcome = suspendCancellableCoroutine { cont ->
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                if (cont.isActive) cont.resume(if (earned) RewardOutcome.Earned else RewardOutcome.DismissedEarly)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                if (cont.isActive) cont.resume(RewardOutcome.Unavailable)
            }
        }
        ad.show(activity) { earned = true }
    }
}
