package com.posely.feature.home.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

@Serializable
sealed interface HomeNavKey : NavKey

@Serializable
data object HomeKey : HomeNavKey

@OptIn(ExperimentalSerializationApi::class)
val homeNavSerializers = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<HomeNavKey>() }
}
