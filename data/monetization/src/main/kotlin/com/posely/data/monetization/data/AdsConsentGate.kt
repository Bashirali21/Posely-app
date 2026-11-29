package com.posely.data.monetization.data

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import org.koin.core.annotation.Single
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google UMP consent (GDPR and US states) before any ad request, then
 * Mobile Ads initialisation. Call [gather] from the launcher activity.
 */
@Single
class AdsConsentGate(private val context: Context) {

    private val info: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)
    private val adsStarted = AtomicBoolean(false)

    fun canRequestAds(): Boolean = info.canRequestAds()

    fun gather(activity: Activity) {
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { startAdsIfAllowed() }
            },
            { startAdsIfAllowed() },
        )
        // Consent from a previous session allows ads right away.
        startAdsIfAllowed()
    }

    private fun startAdsIfAllowed() {
        if (info.canRequestAds() && adsStarted.compareAndSet(false, true)) {
            Thread { MobileAds.initialize(context) }.start()
        }
    }
}
