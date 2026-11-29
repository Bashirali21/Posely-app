package com.posely.feature.camera.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

@Serializable
sealed interface CameraNavKey : NavKey

/** Live camera with the guide for one pose variant. */
@Serializable
data class CameraKey(val poseId: String, val variantKey: String) : CameraNavKey

/**
 * Review of the photo just taken, before it is saved. [path] is the private capture
 * file; [poseId] is the pose it was taken with, for usage analytics.
 */
@Serializable
data class PhotoPreviewKey(val path: String, val poseId: String) : CameraNavKey

@OptIn(ExperimentalSerializationApi::class)
val cameraNavSerializers = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<CameraNavKey>() }
}
