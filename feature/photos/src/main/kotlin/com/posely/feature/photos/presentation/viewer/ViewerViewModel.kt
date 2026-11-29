package com.posely.feature.photos.presentation.viewer

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.photos.domain.repository.PhotoRepository
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class ViewerViewModel(
    @InjectedParam private val uri: String,
    private val photos: PhotoRepository,
    private val analytics: Analytics,
) : BaseViewModel<ViewerUiAction, ViewerUiState, ViewerUiEffect>(ViewerUiState(uri = uri)) {

    override fun onAction(action: ViewerUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        when (action) {
            ViewerUiAction.OnBackClick -> sendEffect(ViewerUiEffect.Close)
            ViewerUiAction.OnShareClick -> sendEffect(ViewerUiEffect.SharePhoto(uri))
            ViewerUiAction.OnDeleteClick -> updateState { copy(showDeleteConfirm = true) }
            ViewerUiAction.OnDeleteDismiss -> updateState { copy(showDeleteConfirm = false) }
            ViewerUiAction.OnDeleteConfirm -> delete()
        }
    }

    private fun delete() {
        if (currentState.isDeleting) return
        launchGuarded(
            onError = { error ->
                updateState { copy(isDeleting = false, showDeleteConfirm = false) }
                emitError(error)
            },
            onStart = { updateState { copy(isDeleting = true) } },
        ) {
            photos.deletePhoto(uri)
            sendEffect(ViewerUiEffect.Close)
        }
    }
}

/** The analytics event for an action; null when it isn't tracked. */
private fun ViewerUiAction.analyticsEvent(): String? = when (this) {
    ViewerUiAction.OnShareClick -> AnalyticsEvents.PHOTO_SHARE_CLICK
    ViewerUiAction.OnDeleteClick -> AnalyticsEvents.PHOTO_DELETE_CLICK
    ViewerUiAction.OnDeleteConfirm -> AnalyticsEvents.PHOTO_DELETE_CONFIRM_CLICK
    else -> null
}
