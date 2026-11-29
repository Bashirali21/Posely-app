package com.posely.data.photos.domain.model

/** A photo the user saved from the camera; [uri] points at it in the phone's gallery. */
data class SavedPhoto(
    val uri: String,
    val takenAtMillis: Long,
)
