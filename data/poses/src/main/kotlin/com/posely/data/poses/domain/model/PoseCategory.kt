package com.posely.data.poses.domain.model

import java.time.LocalDate
import java.time.MonthDay

/** A pose category. Seasonal categories surface automatically inside [season]. */
data class PoseCategory(
    val id: String,
    val name: String,
    val colorHex: String,
    val season: Season?,
) {
    fun isInSeason(today: LocalDate): Boolean = season?.contains(MonthDay.from(today)) ?: false
}

/** An inclusive yearly window; may wrap around New Year (Dec 26 to Jan 7). */
data class Season(val start: MonthDay, val end: MonthDay) {
    fun contains(day: MonthDay): Boolean =
        if (!start.isAfter(end)) {
            !day.isBefore(start) && !day.isAfter(end)
        } else {
            !day.isBefore(start) || !day.isAfter(end)
        }
}

/**
 * The pose library: categories in display order and every pose. [isRemote] is true for the
 * full catalog from Remote Config, false for the small offline bundle shipped in the app.
 */
data class PoseCatalog(
    val categories: List<PoseCategory>,
    val poses: List<Pose>,
    val isRemote: Boolean = false,
) {
    fun posesIn(categoryId: String): List<Pose> = poses.filter { it.categoryId == categoryId }
}
