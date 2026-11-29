package com.posely.feature.paywall.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

@Serializable
sealed interface PaywallNavKey : NavKey

@Serializable
data object PaywallKey : PaywallNavKey

@OptIn(ExperimentalSerializationApi::class)
val paywallNavSerializers = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<PaywallNavKey>() }
}
