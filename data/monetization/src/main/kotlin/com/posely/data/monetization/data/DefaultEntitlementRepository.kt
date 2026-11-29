package com.posely.data.monetization.data

import com.posely.data.monetization.domain.model.AccessState
import com.posely.data.monetization.domain.repository.EntitlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.koin.core.annotation.Single
import java.util.concurrent.TimeUnit

@Single(binds = [EntitlementRepository::class])
internal class DefaultEntitlementRepository(
    private val remoteConfig: RemoteConfigSource,
    private val billing: PlayBillingRepository,
    private val cache: PremiumCache,
) : EntitlementRepository {

    override fun getAccessStream(): Flow<AccessState> = combine(
        remoteConfig.config,
        billing.isPremium,
        cache.getUnlocksStream(),
    ) { config, premium, unlocks ->
        AccessState(config = config, isPremium = premium || ALL_PRO, rewardUnlocks = unlocks)
    }

    override suspend fun grantRewardUnlock(poseId: String) {
        val now = System.currentTimeMillis()
        val hours = remoteConfig.config.value.rewardUnlockHours.toLong()
        cache.addUnlock(poseId, expiryMillis = now + TimeUnit.HOURS.toMillis(hours), nowMillis = now)
    }
}
