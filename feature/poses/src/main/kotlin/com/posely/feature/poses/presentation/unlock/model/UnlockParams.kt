package com.posely.feature.poses.presentation.unlock.model

/** Construction values for the unlock dialog, passed as one injected parameter. */
data class UnlockParams(val poseId: String, val variantKey: String)

/** Inline notice under the buttons after a rewarded-ad attempt. */
enum class UnlockNotice { AdUnavailable, NoReward }
