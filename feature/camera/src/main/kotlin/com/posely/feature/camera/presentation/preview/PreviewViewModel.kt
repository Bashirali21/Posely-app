package com.posely.feature.camera.presentation.preview

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.photos.domain.repository.PhotoRepository
import com.posely.data.poses.domain.repository.PoseRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class PreviewViewModel(
    @InjectedParam private val params: PreviewParams,
    private val photos: PhotoRepository,
    private val poses: PoseRepository,
    private val analytics: Analytics,
) : BaseViewModel<PreviewUiAction, PreviewUiState, PreviewUiEffect>(PreviewUiState(photoPath = params.photoPath)) {

    private val photoPath = params.photoPath

    override fun onAction(action: PreviewUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        when (action) {
            PreviewUiAction.OnSaveClick -> save()
            PreviewUiAction.OnRetakeClick -> retake()
        }
    }

    private fun save() {
        if (currentState.isSaving || currentState.isSaved) return
        launchGuarded(
            onError = { error ->
                updateState { copy(isSaving = false) }
                emitError(error)
            },
            onStart = { updateState { copy(isSaving = true) } },
        ) {
            photos.saveCapture(photoPath)
            analytics.log(AnalyticsEvents.PHOTO_SAVED)
            poses.getPose(params.poseId)?.let { analytics.log(AnalyticsEvents.categorySaved(it.categoryId)) }
            updateState { copy(isSaving = false, isSaved = true) }
            // Let the "saved" sticker land before going back to the camera.
            delay(SAVED_STICKER_MS)
            // Ask for a review only once the user has clearly used the feature;
            // Google Play still decides whether the prompt actually shows.
            if (photos.getPhotosStream().first().size in REVIEW_AT_SAVED_COUNTS) {
                analytics.log(AnalyticsEvents.REVIEW_PROMPT_REQUESTED)
                sendEffect(PreviewUiEffect.RequestReview)
            }
            sendEffect(PreviewUiEffect.Close)
        }
    }

    private fun retake() {
        if (currentState.isSaving || currentState.isSaved) return
        launchGuarded(onError = { sendEffect(PreviewUiEffect.Close) }) {
            photos.discardCapture(photoPath)
            sendEffect(PreviewUiEffect.Close)
        }
    }

    private companion object {
        const val SAVED_STICKER_MS = 900L
        val REVIEW_AT_SAVED_COUNTS = setOf(2, 6, 15)
    }
}

/** The analytics event for an action; null when it isn't tracked. */
private fun PreviewUiAction.analyticsEvent(): String? = when (this) {
    PreviewUiAction.OnSaveClick -> AnalyticsEvents.PREVIEW_SAVE_CLICK
    PreviewUiAction.OnRetakeClick -> AnalyticsEvents.PREVIEW_RETAKE_CLICK
}
