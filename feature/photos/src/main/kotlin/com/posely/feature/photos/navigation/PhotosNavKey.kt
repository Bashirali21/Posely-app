package com.posely.feature.photos.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

@Serializable
sealed interface PhotosNavKey : NavKey

/** My photos: everything the user saved from the camera. */
@Serializable
data object MyPhotosKey : PhotosNavKey

/** One saved photo, full screen, with share and delete. [uri] is its gallery address. */
@Serializable
data class PhotoViewerKey(val uri: String) : PhotosNavKey

@OptIn(ExperimentalSerializationApi::class)
val photosNavSerializers = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<PhotosNavKey>() }
}
