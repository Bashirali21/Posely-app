package com.posely.data.monetization.domain.repository

import com.posely.data.monetization.domain.model.AccessState
import com.posely.data.monetization.domain.model.PaywallPlan
import com.posely.data.monetization.domain.model.PurchaseOutcome
import com.posely.data.monetization.domain.model.RewardOutcome
import kotlinx.coroutines.flow.Flow

/** Premium status, remote Pro rules and ad unlocks, combined. */
interface EntitlementRepository {
    fun getAccessStream(): Flow<AccessState>

    /** Unlocks [poseId] for the remote-configured number of hours. */
    suspend fun grantRewardUnlock(poseId: String)
}

/** Google Play subscription for Posely Pro. */
interface BillingRepository {
    /** Offers for the Pro subscription, cheapest period first. */
    suspend fun getPlans(): List<PaywallPlan>

    /** Opens the Play purchase sheet on the current screen. */
    suspend fun purchase(plan: PaywallPlan): PurchaseOutcome

    /** Re-reads purchases from Play; true when Pro is active. */
    suspend fun restore(): Boolean
}

/** Rewarded video ads. */
interface RewardedAdRepository {
    /** Loads and shows one rewarded ad on the current screen. */
    suspend fun showRewardedAd(): RewardOutcome
}
