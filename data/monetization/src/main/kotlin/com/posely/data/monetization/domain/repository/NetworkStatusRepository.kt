package com.posely.data.monetization.domain.repository

import kotlinx.coroutines.flow.Flow

/** Whether the device can reach the internet. Ads and billing need it; poses do not. */
interface NetworkStatusRepository {
    /** Emits the current status first, then every change. */
    fun getIsOnlineStream(): Flow<Boolean>
}
