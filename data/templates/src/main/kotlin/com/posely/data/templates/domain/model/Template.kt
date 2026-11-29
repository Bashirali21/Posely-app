package com.posely.data.templates.domain.model

/**
 * One ready-made scene the user can be put into.
 * [imageUrl] is what the app shows (an https address, or a bundled asset path while offline);
 * [sceneUrl] is the https address the AI gets as the scene reference.
 */
data class Template(
    val id: String,
    val categoryId: String,
    val name: String,
    val gender: String,
    val imageUrl: String,
    val sceneUrl: String = imageUrl,
)

data class TemplateCategory(
    val id: String,
    val title: String,
    val templates: List<Template>,
)

data class TemplateCatalog(val categories: List<TemplateCategory> = emptyList()) {
    fun find(templateId: String): Template? =
        categories.asSequence().flatMap { it.templates }.firstOrNull { it.id == templateId }
}

/** How one Runware model is called. Either [width] and [height], or a [resolution] such as "1K". */
data class ModelSpec(
    val air: String,
    val width: Int? = null,
    val height: Int? = null,
    val resolution: String? = null,
)

/**
 * The AI settings from the "ai" section of the Remote Config app plan.
 * Until a [runwareKey] is published, [isReady] is false and the app shows "coming soon".
 * [models] holds every model the app can call; [model] is the default and [fallback] is tried in order.
 */
data class AiConfig(
    val enabled: Boolean = true,
    val runwareKey: String = "",
    val model: String = DEFAULT_MODEL,
    val fallback: List<String> = listOf("seedream-5.5", "nano-banana-2.1"),
    val models: Map<String, ModelSpec> = BUILT_IN_MODELS,
    val dailyFreeTries: Int = 5,
    val disabledTemplates: Set<String> = emptySet(),
) {
    val isReady: Boolean get() = enabled && runwareKey.isNotBlank() && models.containsKey(model)

    /** Models to try, in order: the default, then the fallbacks that exist. */
    val modelOrder: List<String> get() = (listOf(model) + fallback).filter { models.containsKey(it) }.distinct()

    companion object {
        const val DEFAULT_MODEL = "flux3-klein"

        /** Known models. Remote Config can add or change entries in its "models" object. */
        val BUILT_IN_MODELS: Map<String, ModelSpec> = mapOf(
            "flux3-klein" to ModelSpec("bfl:flux@3-image-klein", width = 768, height = 1024),
            "flux2-klein-4b" to ModelSpec("runware:400@4", width = 768, height = 1024),
            "nano-banana-2.1" to ModelSpec("google:nano-banana@2.1", resolution = "1K"),
            "seedream-5.5" to ModelSpec("bytedance:seedream@5.5", width = 1024, height = 1280),
        )
    }
}
