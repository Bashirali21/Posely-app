package com.posely.feature.camera.presentation.camera.model

import androidx.compose.runtime.Immutable
import com.posely.designsystem.sketch.SketchHint
import com.posely.designsystem.sketch.SketchPathData

/** Construction values for the camera screen, passed as one injected parameter. */
data class CameraParams(val poseId: String, val variantKey: String)

/**
 * UiModel trigger: parsed outline geometry plus hints placed on their anchors.
 * [ghostPath] is the see-through cut-out of the model drawn under the line.
 */
@Immutable
data class GuideUiModel(
    val outline: List<SketchPathData>,
    val inner: List<SketchPathData>,
    val aspect: Float,
    val hints: List<SketchHint>,
    val ghostPath: String? = null,
)
