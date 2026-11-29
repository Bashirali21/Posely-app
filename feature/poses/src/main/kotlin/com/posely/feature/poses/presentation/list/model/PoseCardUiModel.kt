package com.posely.feature.poses.presentation.list.model

import androidx.compose.runtime.Immutable
import com.posely.data.poses.domain.model.PoseType
import com.posely.designsystem.sketch.SketchPathData

/** Grid filters. */
enum class PoseFilter { All, Solo, Couple, Group }

/**
 * UiModel trigger: merges pose, gender variant, lock state, saved flag and
 * the parsed outline into one card.
 */
@Immutable
data class PoseCardUiModel(
    val poseId: String,
    val variantKey: String,
    val name: String,
    val type: PoseType,
    val colorHex: String,
    val imagePath: String,
    val outline: List<SketchPathData>,
    val outlineAspect: Float,
    val isLocked: Boolean,
    val isSaved: Boolean,
)
