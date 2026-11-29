package com.posely.data.monetization.domain.port

import android.app.Activity

/**
 * Host port: the resumed Activity, needed to show the Play purchase sheet,
 * rewarded ads and the consent form. Implemented by the composition root.
 */
interface CurrentActivityProvider {
    fun currentActivity(): Activity?
}
