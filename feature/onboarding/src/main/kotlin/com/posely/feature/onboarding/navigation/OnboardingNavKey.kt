package com.posely.feature.onboarding.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

/** Destinations of the onboarding feature. */
@Serializable
sealed interface OnboardingNavKey : NavKey

/** Language picker; [fromSettings] closes back to home instead of continuing to the intro. */
@Serializable
data class LanguageKey(val fromSettings: Boolean = false) : OnboardingNavKey

/** Intro pages ending with the gender preference. */
@Serializable
data object IntroKey : OnboardingNavKey

@OptIn(ExperimentalSerializationApi::class)
val onboardingNavSerializers = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<OnboardingNavKey>() }
}
