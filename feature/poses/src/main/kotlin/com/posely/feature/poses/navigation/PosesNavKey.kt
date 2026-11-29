package com.posely.feature.poses.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

@Serializable
sealed interface PosesNavKey : NavKey

/** A category's pose grid; [SAVED_CATEGORY] shows saved and imported poses. */
@Serializable
data class PoseListKey(val categoryId: String) : PosesNavKey

/** The "Go Pro or watch an ad" dialog for a locked pose. */
@Serializable
data class UnlockPoseKey(val poseId: String, val variantKey: String) : PosesNavKey

const val SAVED_CATEGORY = "saved"

@OptIn(ExperimentalSerializationApi::class)
val posesNavSerializers = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<PosesNavKey>() }
}
