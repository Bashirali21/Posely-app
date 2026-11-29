package com.posely.data.monetization.domain.model

/** Billing period of a subscription plan. */
enum class PlanPeriod { Week, Month, Year, Other }

/** One purchasable subscription offer, as Google Play prices it for this user. */
data class PaywallPlan(
    val productId: String,
    val basePlanId: String,
    val offerToken: String,
    val formattedPrice: String,
    val period: PlanPeriod,
    /** ISO-8601 trial length such as P3D, or null without a free trial. */
    val freeTrialPeriod: String?,
)

/** How a purchase attempt ended. */
enum class PurchaseOutcome { Purchased, Pending, Canceled }

/** How a rewarded ad ended. */
enum class RewardOutcome { Earned, DismissedEarly, Unavailable }
