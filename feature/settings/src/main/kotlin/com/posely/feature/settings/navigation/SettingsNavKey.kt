package com.posely.feature.settings.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

@Serializable
sealed interface SettingsNavKey : NavKey

@Serializable
data object SettingsKey : SettingsNavKey

@OptIn(ExperimentalSerializationApi::class)
val settingsNavSerializers = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<SettingsNavKey>() }
}
