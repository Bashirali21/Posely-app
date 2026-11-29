package com.posely.data.monetization.domain.model

/**
 * Remote-controlled monetisation knobs (Firebase Remote Config).
 *
 * Pro rule: when [proPoseIds] is non-empty it is the exact Pro list;
 * otherwise the first [freePerCategory] poses of each category are free
 * and the rest are Pro.
 */
data class MonetizationConfig(
    val proPoseIds: Set<String>,
    val freePerCategory: Int,
    val rewardUnlockHours: Int,
    val adsEnabled: Boolean,
    val subscriptionProductId: String,
    val rewardedAdUnitId: String,
) {
    fun isProPose(poseId: String, indexInCategory: Int): Boolean =
        if (proPoseIds.isNotEmpty()) poseId in proPoseIds else indexInCategory >= freePerCategory
}

/** Everything needed to decide whether a pose is locked right now. */
data class AccessState(
    val config: MonetizationConfig,
    val isPremium: Boolean,
    /** Pose id to the epoch millis when its ad unlock expires. */
    val rewardUnlocks: Map<String, Long>,
) {
    fun isLocked(poseId: String, indexInCategory: Int, nowMillis: Long): Boolean {
        if (isPremium) return false
        if (!config.isProPose(poseId, indexInCategory)) return false
        return (rewardUnlocks[poseId] ?: 0L) <= nowMillis
    }
}
