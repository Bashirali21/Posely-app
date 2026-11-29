package com.posely.data.photos.domain.repository

import com.posely.data.photos.domain.model.SavedPhoto
import kotlinx.coroutines.flow.Flow

/** Photos taken with Posely: the capture waiting for review, and the ones the user kept. */
interface PhotoRepository {
    /** A fresh private file for the camera to write the next capture into. */
    fun createCaptureFile(): String

    /** Throws away a capture the user didn't keep. */
    suspend fun discardCapture(path: String)

    /** Saves a capture to the phone gallery (Pictures/Posely) and to My Photos, then removes the temp file. */
    suspend fun saveCapture(path: String): SavedPhoto

    /** My Photos, newest first; photos deleted from the phone's gallery drop out. */
    fun getPhotosStream(): Flow<List<SavedPhoto>>

    /** Deletes a saved photo from the gallery and from My Photos. */
    suspend fun deletePhoto(uri: String)
}
