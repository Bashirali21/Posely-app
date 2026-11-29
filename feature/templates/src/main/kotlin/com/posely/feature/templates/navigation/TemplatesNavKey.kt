package com.posely.feature.templates.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

@Serializable
sealed interface TemplatesNavKey : NavKey

/** One template: add a photo, create, then save, share or report the result. */
@Serializable
data class TemplateDetailKey(val templateId: String) : TemplatesNavKey

@OptIn(ExperimentalSerializationApi::class)
val templatesNavSerializers = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<TemplatesNavKey>() }
}
