package com.posely.data.poses.domain.model

import kotlin.random.Random

/**
 * One random seed per app launch. Lists shuffled with it look fresh every time the
 * app starts, yet stay in the same order while the user browses (no jumping cards).
 * Which poses are free or Pro never depends on it: that follows the catalog order.
 */
object BrowseSession {
    val seed: Long = Random.nextLong()

    /** A random source for one list, e.g. the Home feed or one category. */
    fun randomFor(listKey: String): Random = Random(seed xor listKey.hashCode().toLong())
}
