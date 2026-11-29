package com.posely.feature.home.presentation.home.model

import androidx.compose.runtime.Immutable

/** The feed filters under the category bubbles. */
enum class FeedFilter { ForYou, Women, Men, NoFace }

/**
 * UiModel trigger: one photo card in the Home feed. A pose with a women and a men
 * photo shows up as two cards, so [variantKey] is part of its identity.
 * [heightRatio] (height / width) varies per card for the staggered Pinterest look.
 */
@Immutable
data class FeedPoseUiModel(
    val poseId: String,
    val variantKey: String,
    val name: String,
    val categoryName: String,
    val imagePath: String,
    val heightRatio: Float,
    val isLocked: Boolean,
) {
    val key: String get() = "${poseId}__$variantKey"
}

/** UiModel trigger: a category bubble with its cover photo (null until one is generated). */
@Immutable
data class CategoryUiModel(
    val id: String,
    val name: String,
    val colorHex: String,
    val poseCount: Int,
    val inSeason: Boolean,
    val coverImagePath: String?,
)
