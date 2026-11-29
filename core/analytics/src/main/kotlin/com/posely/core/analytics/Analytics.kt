package com.posely.core.analytics

/**
 * Port for product analytics. Features log what happened; the composition root
 * decides where it goes (Firebase Analytics). One plain event name per action,
 * with no extra parameters: the name itself says what happened.
 */
interface Analytics {
    /** [event] is one of [AnalyticsEvents]: lowercase, underscores, at most 40 characters. */
    fun log(event: String)
}
