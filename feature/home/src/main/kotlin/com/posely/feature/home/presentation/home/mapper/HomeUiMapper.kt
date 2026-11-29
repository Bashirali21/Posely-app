package com.posely.feature.home.presentation.home.mapper

import com.posely.data.monetization.domain.model.AccessState
import com.posely.data.poses.domain.model.BrowseSession
import com.posely.data.poses.domain.model.Pose
import com.posely.data.poses.domain.model.PoseCatalog
import com.posely.data.settings.domain.model.GenderPreference
import com.posely.feature.home.presentation.home.model.CategoryUiModel
import com.posely.feature.home.presentation.home.model.FeedFilter
import com.posely.feature.home.presentation.home.model.FeedPoseUiModel
import java.time.LocalDate
import kotlin.math.abs

private const val NO_FACE_TAG = "no-face"

/** Card shapes the feed cycles through (height / width), so the two columns stagger. */
private val HeightRatios = listOf(1.5f, 1.28f, 1.62f, 1.38f)

/** Variant keys to try first for a gender preference. */
internal fun GenderPreference.variantKeys(): List<String> = when (this) {
    GenderPreference.Women -> listOf("women", "group_f", "couple", "group_mix")
    GenderPreference.Men -> listOf("men", "group_m", "couple", "group_mix")
    GenderPreference.Everyone -> listOf("women", "men", "couple", "group_mix", "group_f", "group_m")
}

/** Which photos a feed filter shows; "For you" and "No face" follow the user's own preference. */
internal fun FeedFilter.variantKeys(preference: GenderPreference): List<String> = when (this) {
    FeedFilter.ForYou, FeedFilter.NoFace -> preference.variantKeys()
    FeedFilter.Women -> GenderPreference.Women.variantKeys()
    FeedFilter.Men -> GenderPreference.Men.variantKeys()
}

/** Whether a pose has a variant this user wants to see. */
internal fun Pose.isVisibleFor(preference: GenderPreference): Boolean =
    preference == GenderPreference.Everyone || variants.any { it.key in preference.variantKeys() }

/** Category bubbles in display order, in-season packs first, each with its first available photo. */
internal fun PoseCatalog.toCategoryUiModels(preference: GenderPreference, today: LocalDate): List<CategoryUiModel> =
    categories
        .map { c ->
            val visible = posesIn(c.id).filter { it.isVisibleFor(preference) }
            CategoryUiModel(
                id = c.id,
                name = c.name,
                colorHex = c.colorHex,
                poseCount = visible.size,
                inSeason = c.isInSeason(today),
                coverImagePath = visible
                    .map { it.preferredVariant(preference.variantKeys()) }
                    .firstOrNull { it.hasPhoto }
                    ?.imagePath,
            )
        }
        .filter { it.poseCount > 0 }
        .sortedByDescending { it.inSeason }

/**
 * The Home feed: every photo the filter allows, one card per photo, mixed across
 * categories (one from each in turn) so the feed never shows a long run of one
 * category. Both the order inside each category and the category rotation are
 * shuffled once per app launch ([BrowseSession]), so every visit looks fresh.
 */
internal fun PoseCatalog.toFeed(
    filter: FeedFilter,
    preference: GenderPreference,
    access: AccessState,
    nowMillis: Long,
): List<FeedPoseUiModel> {
    val keys = filter.variantKeys(preference)
    val queues = categories.map { category ->
        val poses = posesIn(category.id).filter { filter != FeedFilter.NoFace || NO_FACE_TAG in it.tags }
        val cards = keys.flatMap { key ->
            poses.mapNotNull { pose ->
                val variant = pose.variants.firstOrNull { it.key == key && it.hasPhoto } ?: return@mapNotNull null
                val id = "${pose.id}__${variant.key}"
                FeedPoseUiModel(
                    poseId = pose.id,
                    variantKey = variant.key,
                    name = pose.name,
                    categoryName = category.name,
                    imagePath = variant.imagePath,
                    heightRatio = HeightRatios[abs(id.hashCode()) % HeightRatios.size],
                    isLocked = access.isLocked(pose.id, indexInCategory(pose), nowMillis),
                )
            }
        }
        ArrayDeque(cards.shuffled(BrowseSession.randomFor("feed_${category.id}")))
    }.filter { it.isNotEmpty() }.shuffled(BrowseSession.randomFor("feed"))

    val feed = mutableListOf<FeedPoseUiModel>()
    while (queues.any { it.isNotEmpty() }) {
        for (queue in queues) queue.removeFirstOrNull()?.let(feed::add)
    }
    return feed
}

/** Position of [pose] inside its category, used by the remote Pro rule. */
internal fun PoseCatalog.indexInCategory(pose: Pose): Int = posesIn(pose.categoryId).indexOfFirst { it.id == pose.id }
