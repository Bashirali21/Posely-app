package com.posely.app.adapter

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.posely.core.analytics.Analytics
import org.koin.core.annotation.Single

/**
 * Sends each event to Firebase Analytics by name only (no parameters bundle).
 * Without google-services.json Firebase is not set up and events are dropped.
 */
@Single(binds = [Analytics::class])
class FirebaseAnalyticsAdapter(private val context: Context) : Analytics {

    private val firebase: FirebaseAnalytics? by lazy {
        if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseAnalytics.getInstance(context)
    }

    override fun log(event: String) {
        firebase?.logEvent(event, null)
    }
}
