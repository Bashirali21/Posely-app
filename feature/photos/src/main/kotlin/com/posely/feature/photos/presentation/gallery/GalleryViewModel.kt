package com.posely.feature.photos.presentation.gallery

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.photos.domain.repository.PhotoRepository
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class GalleryViewModel(
    private val photos: PhotoRepository,
    private val analytics: Analytics,
) : BaseViewModel<GalleryUiAction, GalleryUiState, GalleryUiEffect>(GalleryUiState()) {

    init {
        launchGuarded(onError = { error ->
            updateState { copy(isLoading = false) }
            emitError(error)
        }) {
            photos.getPhotosStream().collect { list ->
                updateState { copy(isLoading = false, photos = list.map { it.uri }) }
            }
        }
    }

    init {
        analytics.log(AnalyticsEvents.MY_PHOTOS_VIEW)
    }

    override fun onAction(action: GalleryUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        when (action) {
            is GalleryUiAction.OnPhotoClick -> sendEffect(GalleryUiEffect.OpenPhoto(action.uri))
            GalleryUiAction.OnBackClick -> sendEffect(GalleryUiEffect.Close)
        }
    }
}

/** The analytics event for an action; null when it isn't tracked. */
private fun GalleryUiAction.analyticsEvent(): String? = when (this) {
    is GalleryUiAction.OnPhotoClick -> AnalyticsEvents.MY_PHOTOS_PHOTO_CLICK
    GalleryUiAction.OnBackClick -> null
}
