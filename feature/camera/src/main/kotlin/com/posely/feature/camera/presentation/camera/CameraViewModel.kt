package com.posely.feature.camera.presentation.camera

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.error.AppError
import com.posely.core.error.AppErrorType
import com.posely.core.mvi.BaseViewModel
import com.posely.data.poses.domain.model.Pose
import com.posely.data.poses.domain.model.PoseOutline
import com.posely.data.photos.domain.repository.PhotoRepository
import com.posely.data.poses.domain.repository.PoseRepository
import com.posely.designsystem.sketch.SketchHint
import com.posely.designsystem.sketch.SketchPathData
import com.posely.feature.camera.presentation.camera.model.CameraParams
import com.posely.feature.camera.presentation.camera.model.GuideUiModel
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class CameraViewModel(
    @InjectedParam private val params: CameraParams,
    private val poses: PoseRepository,
    private val photos: PhotoRepository,
    private val analytics: Analytics,
) : BaseViewModel<CameraUiAction, CameraUiState, CameraUiEffect>(CameraUiState()) {

    init {
        updateState { copy(nextCapturePath = photos.createCaptureFile()) }
        load()
    }

    init {
        analytics.log(AnalyticsEvents.CAMERA_VIEW)
    }

    override fun onAction(action: CameraUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        when (action) {
            CameraUiAction.OnBackClick -> sendEffect(CameraUiEffect.Close)
            is CameraUiAction.OnPhotoCaptured -> {
                // The next shot gets its own file: this one is now on the preview screen.
                updateState { copy(nextCapturePath = photos.createCaptureFile()) }
                sendEffect(CameraUiEffect.OpenPreview(action.path))
            }
            CameraUiAction.OnPhotoFailed -> emitError(AppError(AppErrorType.Storage))
            CameraUiAction.OnRetryClick -> load()
        }
    }

    private fun load() {
        launchGuarded(
            onError = { error -> updateState { copy(isLoading = false, error = error) } },
            onStart = { updateState { copy(isLoading = true, error = null) } },
        ) {
            val pose = poses.getPose(params.poseId)
            if (pose == null) {
                updateState { copy(isLoading = false, guideMissing = true) }
                return@launchGuarded
            }
            val variant = pose.variantOrFirst(params.variantKey)
            val outline = poses.getOutline(variant.outlinePath)
            updateState {
                copy(
                    isLoading = false,
                    poseName = pose.name,
                    steps = pose.steps,
                    examplePhotoPath = variant.imagePath,
                    guide = outline?.toGuide(pose, variant.ghostPath),
                    guideMissing = outline == null,
                )
            }
        }
    }

    /** Places each hint on its anchor; hints without an anchor in this outline are skipped. */
    private fun PoseOutline.toGuide(pose: Pose, ghostPath: String?) = GuideUiModel(
        outline = paths.map { SketchPathData.parse(it) },
        inner = inner.map { SketchPathData.parse(it) },
        aspect = aspect,
        ghostPath = ghostPath,
        hints = pose.hints.mapNotNull { hint ->
            anchors[hint.anchor]?.let { point -> SketchHint(hint.text, point.x, point.y) }
        },
    )
}

/** The analytics event for an action; null when it isn't tracked. */
private fun CameraUiAction.analyticsEvent(): String? = when (this) {
    is CameraUiAction.OnPhotoCaptured -> AnalyticsEvents.CAMERA_SHUTTER_CLICK
    else -> null
}
