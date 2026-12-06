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
    /** Prompt guidance for the image-to-image model, written for this exact look. `{text}` is replaced by what the user typed. */
    val guidance: String? = null,
    /** Set only for templates that print the user's own text (a birth year, a name). No box is shown otherwise. */
    val textInput: TextInput? = null,
    /** The look this template belongs to; the For you feed shows one template per style. */
    val styleId: String? = null,
    /** "swap" = a new scene built around the user's face; "effect" = the user's own photo with an effect on top. */
    val mode: String? = null,
    /** The look family (black-and-white, red, drawn, cinematic...). The feed avoids two of one family back to back. */
    val groupId: String? = null,
    /** For you only: 1, 2, 3... places the template at exactly that spot at the top of the feed, before the spread order. */
    val pin: Int? = null,
)

/** The one text field of a template that needs text. [kind] is "year" (digits only) or "name" (letters only). */
data class TextInput(
    val kind: String,
    val label: String,
    val hint: String,
    val maxLength: Int,
)

data class TemplateCategory(
    val id: String,
    val title: String,
    val templates: List<Template>,
)

data class TemplateCatalog(
    val categories: List<TemplateCategory> = emptyList(),
    /** The For you tab, best first. Self-contained: it comes from the "for_you" Remote Config JSON alone. */
    val forYou: List<Template> = emptyList(),
) {
    fun forYouTemplates(): List<Template> = forYou

    fun find(templateId: String): Template? =
        categories.asSequence().flatMap { it.templates }.firstOrNull { it.id == templateId }
            ?: forYou.firstOrNull { it.id == templateId }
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
 * Until a [runwareKey] is published, [isReady] is false and generating fails with a "not configured" message.
 * [models] holds every model the app can call; [model] is the one model that is called (no fallback, one request).
 */
data class AiConfig(
    val enabled: Boolean = true,
    val runwareKey: String = "",
    val model: String = DEFAULT_MODEL,
    val fallback: List<String> = emptyList(),
    val models: Map<String, ModelSpec> = BUILT_IN_MODELS,
    val dailyFreeTries: Int = 5,
    val disabledTemplates: Set<String> = emptySet(),
) {
    val isReady: Boolean get() = enabled && runwareKey.isNotBlank() && models.containsKey(model)

    /** One model only: the default. No fallback models and no second request (each extra call costs money). */
    val modelOrder: List<String> get() = listOf(model).filter { models.containsKey(it) }

    companion object {
        const val DEFAULT_MODEL = "flux2-klein-4b"

        /** Known models. Remote Config can add or change entries in its "models" object. */
        val BUILT_IN_MODELS: Map<String, ModelSpec> = mapOf(
            "flux3-klein" to ModelSpec("bfl:flux@3-image-klein", width = 768, height = 1024),
            "flux2-klein-4b" to ModelSpec("runware:400@4", width = 768, height = 1024),
            "nano-banana-2.1" to ModelSpec("google:nano-banana@2.1", resolution = "1K"),
            "seedream-5.5" to ModelSpec("bytedance:seedream@5.5", width = 1024, height = 1280),
        )
    }
}
