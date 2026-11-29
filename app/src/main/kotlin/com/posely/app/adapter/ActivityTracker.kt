package com.posely.app.adapter

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.posely.data.monetization.domain.port.CurrentActivityProvider
import org.koin.core.annotation.Single
import java.lang.ref.WeakReference

/** Implements the monetisation host port by tracking the resumed activity. */
@Single(binds = [CurrentActivityProvider::class])
class ActivityTracker : CurrentActivityProvider, Application.ActivityLifecycleCallbacks {

    private var resumed: WeakReference<Activity>? = null

    override fun currentActivity(): Activity? = resumed?.get()

    override fun onActivityResumed(activity: Activity) {
        resumed = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) {
        if (resumed?.get() === activity) resumed = null
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
